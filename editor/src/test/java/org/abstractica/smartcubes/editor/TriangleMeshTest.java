package org.abstractica.smartcubes.editor;

import org.junit.jupiter.api.Test;

import java.nio.ByteBuffer;
import java.nio.ByteOrder;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

/** Reading a binary STL into shared vertices: a corner met by several triangles is one vertex. */
class TriangleMeshTest
{
	/** A binary STL of the given triangles, each three corners of x, y, z (normals left zero). */
	private static byte[] stl(float[][] triangles)
	{
		ByteBuffer b = ByteBuffer.allocate(84 + 50 * triangles.length).order(ByteOrder.LITTLE_ENDIAN);
		b.putInt(80, triangles.length);
		for (int t = 0; t < triangles.length; t++)
		{
			for (int i = 0; i < 9; i++)
			{
				b.putFloat(84 + 50 * t + 12 + 4 * i, triangles[t][i]);
			}
		}
		return b.array();
	}

	@Test
	void minusZeroAndZeroAreOneVertex()
	{
		// two triangles sharing the corner at the origin and the corner (0, 1, 0); the second writes the origin's x as -0.0
		TriangleMesh m = TriangleMesh.fromBinaryStl(stl(new float[][]{
				{0f, 0f, 0f, 1f, 0f, 0f, 0f, 1f, 0f},
				{-0.0f, 0f, 0f, 0f, 1f, 0f, 1f, 1f, 0f}}));
		assertEquals(2, m.triangleCount());
		assertEquals(4, m.vertexCount(), "the origin written as -0.0 is the same vertex as 0.0");
		assertArrayEquals(new int[]{0, 1, 2, 0, 2, 3}, m.indices());
		for (float f : m.positions())
		{
			assertEquals(0, Float.compare(f, f + 0.0f), "no -0.0 left in the positions");
		}
	}

	@Test
	void aFileOfTheWrongLengthIsNotABinaryStl()
	{
		byte[] one = stl(new float[][]{{0f, 0f, 0f, 1f, 0f, 0f, 0f, 1f, 0f}});
		assertThrows(IllegalArgumentException.class, () -> TriangleMesh.fromBinaryStl(java.util.Arrays.copyOf(one, one.length - 1)));
	}
}
