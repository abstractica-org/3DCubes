package org.abstractica.smartcubes.baseline;

import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;

/**
 * Plain-Java measurement of an STL file (binary or ASCII), independent of any
 * CSG backend: triangle count, volume (divergence theorem), surface area,
 * bounding box, and whether the mesh is closed.
 * <p>
 * Closed means: after welding vertices with identical float coordinates, every
 * edge is used exactly once in each direction (no holes, no non-manifold
 * edges, consistent orientation). Adapted from csgworkshop's
 * {@code tools/backend-compare/java/backendcompare/Measure.java}.
 * <p>
 * Usage: {@code Measure file.stl ...} prints one line per file.
 */
public final class Measure
{
	public record Stats(long triangles, double volume, double area, double[] min, double[] max, boolean closed)
	{
		public String bboxString()
		{
			return String.format(Locale.ROOT, "%.4f,%.4f,%.4f,%.4f,%.4f,%.4f",
					min[0], min[1], min[2], max[0], max[1], max[2]);
		}

		@Override
		public String toString()
		{
			return String.format(Locale.ROOT, "triangles=%d volume=%.4f area=%.4f bbox=%s closed=%b",
					triangles, volume, area, bboxString(), closed);
		}
	}

	private record VKey(int x, int y, int z)
	{
	}

	private Measure()
	{
	}

	public static void main(String[] args) throws IOException
	{
		for (String a : args)
		{
			System.out.println(a + "\t" + measure(Path.of(a)));
		}
	}

	/** Reads the triangles of a binary or ASCII STL as 9 floats each. */
	public static float[] readTriangles(Path p) throws IOException
	{
		byte[] b = Files.readAllBytes(p);
		if (b.length >= 84)
		{
			long n = ByteBuffer.wrap(b, 80, 4).order(ByteOrder.LITTLE_ENDIAN).getInt() & 0xffffffffL;
			if (84 + 50 * n == b.length)
			{
				ByteBuffer bb = ByteBuffer.wrap(b).order(ByteOrder.LITTLE_ENDIAN);
				float[] t = new float[(int) n * 9];
				for (int i = 0; i < n; i++)
				{
					int o = 84 + 50 * i + 12; // skip the normal
					for (int k = 0; k < 9; k++)
					{
						t[9 * i + k] = bb.getFloat(o + 4 * k);
					}
				}
				return t;
			}
		}
		// ASCII: collect every "vertex x y z" line, three per facet.
		String s = new String(b, StandardCharsets.US_ASCII);
		float[] t = new float[1024];
		int k = 0;
		for (String line : s.split("\n"))
		{
			line = line.strip();
			if (line.startsWith("vertex"))
			{
				String[] q = line.split("\\s+");
				if (k + 3 > t.length)
				{
					t = java.util.Arrays.copyOf(t, t.length * 2);
				}
				t[k++] = Float.parseFloat(q[1]);
				t[k++] = Float.parseFloat(q[2]);
				t[k++] = Float.parseFloat(q[3]);
			}
		}
		if (k % 9 != 0)
		{
			throw new IOException("ASCII STL with a vertex count not divisible by 3: " + p);
		}
		return java.util.Arrays.copyOf(t, k);
	}

	public static Stats measure(Path p) throws IOException
	{
		return measure(readTriangles(p));
	}

	public static Stats measure(float[] t)
	{
		int nt = t.length / 9;
		double vol = 0, area = 0;
		double[] min = {Double.POSITIVE_INFINITY, Double.POSITIVE_INFINITY, Double.POSITIVE_INFINITY};
		double[] max = {Double.NEGATIVE_INFINITY, Double.NEGATIVE_INFINITY, Double.NEGATIVE_INFINITY};
		Map<VKey, Integer> ids = new HashMap<>();
		Map<Long, int[]> edges = new HashMap<>(); // undirected edge -> {count a->b with a<b, count b->a}
		boolean closed = nt > 0;
		int[] tri = new int[3];
		for (int i = 0; i < nt; i++)
		{
			int o = 9 * i;
			double ax = t[o], ay = t[o + 1], az = t[o + 2];
			double bx = t[o + 3], by = t[o + 4], bz = t[o + 5];
			double cx = t[o + 6], cy = t[o + 7], cz = t[o + 8];
			vol += (ax * (by * cz - bz * cy) - ay * (bx * cz - bz * cx) + az * (bx * cy - by * cx)) / 6.0;
			double ux = bx - ax, uy = by - ay, uz = bz - az, wx = cx - ax, wy = cy - ay, wz = cz - az;
			double nx = uy * wz - uz * wy, ny = uz * wx - ux * wz, nz = ux * wy - uy * wx;
			area += Math.sqrt(nx * nx + ny * ny + nz * nz) / 2.0;
			for (int c = 0; c < 3; c++)
			{
				for (int d = 0; d < 3; d++)
				{
					double v = t[o + 3 * c + d];
					if (v < min[d]) min[d] = v;
					if (v > max[d]) max[d] = v;
				}
				VKey key = new VKey(Float.floatToIntBits(t[o + 3 * c]), Float.floatToIntBits(t[o + 3 * c + 1]),
						Float.floatToIntBits(t[o + 3 * c + 2]));
				Integer id = ids.get(key);
				if (id == null)
				{
					id = ids.size();
					ids.put(key, id);
				}
				tri[c] = id;
			}
			if (tri[0] == tri[1] || tri[1] == tri[2] || tri[2] == tri[0])
			{
				continue; // degenerate triangle: adds no edge
			}
			edge(edges, tri[0], tri[1]);
			edge(edges, tri[1], tri[2]);
			edge(edges, tri[2], tri[0]);
		}
		for (int[] e : edges.values())
		{
			if (e[0] != 1 || e[1] != 1)
			{
				closed = false;
				break;
			}
		}
		return new Stats(nt, vol, area, min, max, closed);
	}

	private static void edge(Map<Long, int[]> edges, int a, int b)
	{
		long key = a < b ? ((long) a << 32) | b : ((long) b << 32) | a;
		int[] e = edges.computeIfAbsent(key, k -> new int[2]);
		e[a < b ? 0 : 1]++;
	}
}
