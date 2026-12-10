package org.abstractica.smartcubes.baseline;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** The measuring stick, checked on a box whose numbers are known by hand. */
class MeasureTest
{
	/** A 10 × 20 × 30 mm box from (1, 2, 3), 12 triangles, outward-facing. */
	static float[] box()
	{
		float x0 = 1, y0 = 2, z0 = 3, x1 = 11, y1 = 22, z1 = 33;
		float[][] v = {
				{x0, y0, z0}, {x1, y0, z0}, {x1, y1, z0}, {x0, y1, z0},
				{x0, y0, z1}, {x1, y0, z1}, {x1, y1, z1}, {x0, y1, z1}};
		int[][] f = {
				{0, 2, 1}, {0, 3, 2}, // bottom (z0), facing -z
				{4, 5, 6}, {4, 6, 7}, // top (z1), facing +z
				{0, 1, 5}, {0, 5, 4}, // y0, facing -y
				{3, 7, 6}, {3, 6, 2}, // y1, facing +y
				{0, 4, 7}, {0, 7, 3}, // x0, facing -x
				{1, 2, 6}, {1, 6, 5}}; // x1, facing +x
		float[] t = new float[f.length * 9];
		for (int i = 0; i < f.length; i++)
		{
			for (int c = 0; c < 3; c++)
			{
				System.arraycopy(v[f[i][c]], 0, t, 9 * i + 3 * c, 3);
			}
		}
		return t;
	}

	@Test
	void measure_box_givesHandNumbers()
	{
		Measure.Stats s = Measure.measure(box());
		assertEquals(12, s.triangles());
		assertEquals(6000.0, s.volume(), 1e-9);
		assertEquals(2 * (10 * 20 + 10 * 30 + 20 * 30), s.area(), 1e-9);
		assertArrayEquals(new double[]{1, 2, 3}, s.min());
		assertArrayEquals(new double[]{11, 22, 33}, s.max());
		assertTrue(s.closed());
	}

	@Test
	void measure_missingTriangle_isNotClosed()
	{
		float[] t = Arrays.copyOf(box(), 11 * 9);
		assertFalse(Measure.measure(t).closed());
	}

	@Test
	void readTriangles_binaryAndAscii_giveTheSameBox(@TempDir Path dir) throws Exception
	{
		float[] t = box();
		int n = t.length / 9;
		ByteBuffer bb = ByteBuffer.allocate(84 + 50 * n).order(ByteOrder.LITTLE_ENDIAN);
		bb.position(80);
		bb.putInt(n);
		StringBuilder ascii = new StringBuilder("solid box\n");
		for (int i = 0; i < n; i++)
		{
			bb.putFloat(0).putFloat(0).putFloat(0);
			ascii.append(" facet normal 0 0 0\n  outer loop\n");
			for (int k = 0; k < 3; k++)
			{
				bb.putFloat(t[9 * i + 3 * k]).putFloat(t[9 * i + 3 * k + 1]).putFloat(t[9 * i + 3 * k + 2]);
				ascii.append("   vertex ").append(t[9 * i + 3 * k]).append(' ').append(t[9 * i + 3 * k + 1]).append(' ')
						.append(t[9 * i + 3 * k + 2]).append('\n');
			}
			bb.putShort((short) 0);
			ascii.append("  endloop\n endfacet\n");
		}
		ascii.append("endsolid box\n");
		Path bin = dir.resolve("box-binary.stl");
		Path asc = dir.resolve("box-ascii.stl");
		Files.write(bin, bb.array());
		Files.writeString(asc, ascii, StandardCharsets.US_ASCII);
		assertArrayEquals(t, Measure.readTriangles(bin));
		assertArrayEquals(t, Measure.readTriangles(asc));
	}

	@Test
	void judge_atAndPastEachTolerance()
	{
		Measure.Stats base = Measure.measure(box());
		assertTrue(Baseline.judge(base, base).agrees());
		assertTrue(Baseline.judge(base, scaledVolume(base, 1.004)).agrees());
		assertFalse(Baseline.judge(base, scaledVolume(base, 1.006)).agrees());
		assertTrue(Baseline.judge(base, scaledArea(base, 0.991)).agrees());
		assertFalse(Baseline.judge(base, scaledArea(base, 0.989)).agrees());
		assertTrue(Baseline.judge(base, shiftedMax(base, 0.009)).agrees());
		assertFalse(Baseline.judge(base, shiftedMax(base, 0.011)).agrees());
	}

	private static Measure.Stats scaledVolume(Measure.Stats s, double f)
	{
		return new Measure.Stats(s.triangles(), s.volume() * f, s.area(), s.min(), s.max(), s.closed());
	}

	private static Measure.Stats scaledArea(Measure.Stats s, double f)
	{
		return new Measure.Stats(s.triangles(), s.volume(), s.area() * f, s.min(), s.max(), s.closed());
	}

	private static Measure.Stats shiftedMax(Measure.Stats s, double d)
	{
		double[] max = s.max().clone();
		max[2] += d;
		return new Measure.Stats(s.triangles(), s.volume(), s.area(), s.min(), max, s.closed());
	}
}
