package org.abstractica.smartcubes.editor;

import org.abstractica.javacsg.Geometry3D;
import org.abstractica.javacsg.JavaCSG;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.Map;

/**
 * A part's surface as triangles: positions (x, y, z per vertex, mm) and indices (three per triangle), each vertex
 * once. JavaCSG's public interface gives a solid's triangles only as a file, so {@link #of} writes a binary STL to a
 * temporary file and reads it back; corners at the same position become one vertex.
 */
public record TriangleMesh(float[] positions, int[] indices)
{
	/** The triangles of {@code g}, as JavaCSG's STL writer makes them. */
	public static TriangleMesh of(JavaCSG csg, Geometry3D g)
	{
		try
		{
			Path file = Files.createTempFile("smartcubes-editor-", ".stl");
			try
			{
				csg.saveSTL(file.toString(), g);
				return fromBinaryStl(Files.readAllBytes(file));
			}
			finally
			{
				Files.deleteIfExists(file);
			}
		}
		catch (IOException e)
		{
			throw new UncheckedIOException(e);
		}
	}

	/** The triangles of a binary STL file: 80 header bytes, a count, then 50 bytes a triangle (normal, three corners, 2 spare). */
	public static TriangleMesh fromBinaryStl(byte[] stl)
	{
		ByteBuffer b = ByteBuffer.wrap(stl).order(ByteOrder.LITTLE_ENDIAN);
		int triangles = b.getInt(80);
		if (stl.length != 84 + 50L * triangles)
		{
			throw new IllegalArgumentException("Not a binary STL: " + stl.length + " bytes for " + triangles + " triangles");
		}
		Map<Corner, Integer> seen = new HashMap<>();
		float[] positions = new float[9 * triangles];
		int[] indices = new int[3 * triangles];
		int vertices = 0;
		for (int t = 0; t < triangles; t++)
		{
			int at = 84 + 50 * t + 12; // skip the facet normal
			for (int c = 0; c < 3; c++)
			{
				// + 0.0f turns -0.0 into 0.0, so one corner is one vertex (a record compares floats bit by bit)
				float x = b.getFloat(at + 12 * c) + 0.0f, y = b.getFloat(at + 12 * c + 4) + 0.0f, z = b.getFloat(at + 12 * c + 8) + 0.0f;
				Integer index = seen.get(new Corner(x, y, z));
				if (index == null)
				{
					index = vertices++;
					seen.put(new Corner(x, y, z), index);
					positions[3 * index] = x;
					positions[3 * index + 1] = y;
					positions[3 * index + 2] = z;
				}
				indices[3 * t + c] = index;
			}
		}
		return new TriangleMesh(java.util.Arrays.copyOf(positions, 3 * vertices), indices);
	}

	public int vertexCount()
	{
		return positions.length / 3;
	}

	public int triangleCount()
	{
		return indices.length / 3;
	}

	/** This mesh as a GLB file ({@link GlbWriter}). */
	public byte[] glb()
	{
		return GlbWriter.write(positions, indices);
	}

	private record Corner(float x, float y, float z)
	{
	}
}
