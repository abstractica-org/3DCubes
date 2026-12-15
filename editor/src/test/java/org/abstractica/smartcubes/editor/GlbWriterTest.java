package org.abstractica.smartcubes.editor;

import org.abstractica.javacsg.JavaCSG;
import org.abstractica.javacsg.JavaCSGFactory;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

/** The GLB writer ({@link GlbWriter}) and the meshes it is given ({@link TriangleMesh}). */
class GlbWriterTest
{
	/** A unit cube: 8 corners, 12 triangles. */
	private static final float[] CUBE_POSITIONS = {
			0, 0, 0, 1, 0, 0, 1, 1, 0, 0, 1, 0,
			0, 0, 1, 1, 0, 1, 1, 1, 1, 0, 1, 1};
	private static final int[] CUBE_INDICES = {
			0, 2, 1, 0, 3, 2, // bottom
			4, 5, 6, 4, 6, 7, // top
			0, 1, 5, 0, 5, 4, // front
			1, 2, 6, 1, 6, 5, // right
			2, 3, 7, 2, 7, 6, // back
			3, 0, 4, 3, 4, 7}; // left

	@Test
	void aCubeIsAValidGlbWithItsCountsAndBounds() throws Exception
	{
		byte[] glb = GlbWriter.write(CUBE_POSITIONS, CUBE_INDICES);
		GlbFiles f = GlbFiles.read(glb);
		assertEquals("2.0", f.json().get("asset").get("version").asText());
		assertEquals(8, f.accessor(0).get("count").asInt());
		assertEquals("VEC3", f.accessor(0).get("type").asText());
		assertEquals(5126, f.accessor(0).get("componentType").asInt(), "float positions");
		assertEquals(36, f.accessor(1).get("count").asInt());
		assertEquals(5125, f.accessor(1).get("componentType").asInt(), "unsigned int indices");
		for (int k = 0; k < 3; k++)
		{
			assertEquals(0.0, f.accessor(0).get("min").get(k).asDouble());
			assertEquals(1.0, f.accessor(0).get("max").get(k).asDouble());
		}
		assertEquals(8 * 12 + 36 * 4, f.json().get("buffers").get(0).get("byteLength").asInt());
		assertArrayEquals(CUBE_POSITIONS, f.positions());
		assertArrayEquals(CUBE_INDICES, f.indices());
	}

	/** Whatever the lengths, both chunks come out padded to 4 bytes: try JSON and data of every length mod 4. */
	@Test
	void chunksAreAlignedWhateverTheLengths() throws Exception
	{
		for (int n = 1; n <= 12; n++)
		{
			float[] p = new float[3 * n];
			for (int i = 0; i < p.length; i++)
			{
				p[i] = i * 1.25f - n; // varying digits, so varying JSON lengths
			}
			int[] ix = new int[3 * n];
			for (int i = 0; i < ix.length; i++)
			{
				ix[i] = i % n;
			}
			GlbFiles f = GlbFiles.read(GlbWriter.write(p, ix));
			assertArrayEquals(p, f.positions());
			assertArrayEquals(ix, f.indices());
		}
	}

	@Test
	void anIndexOutsideTheVerticesIsRefused()
	{
		assertThrows(IllegalArgumentException.class, () -> GlbWriter.write(new float[] {0, 0, 0}, new int[] {0, 0, 1}));
	}

	/** JavaCSG's box comes through the STL round trip as 8 shared corners and 12 triangles, at its size in mm. */
	@Test
	void aJavaCsgBoxBecomesEightCornersAndTwelveTriangles() throws Exception
	{
		JavaCSG csg = JavaCSGFactory.createManifold();
		TriangleMesh m = TriangleMesh.of(csg, csg.box3D(10, 20, 30, false));
		assertEquals(8, m.vertexCount());
		assertEquals(12, m.triangleCount());
		GlbFiles f = GlbFiles.read(m.glb());
		assertEquals(-5.0, f.accessor(0).get("min").get(0).asDouble(), 1e-6);
		assertEquals(10.0, f.accessor(0).get("max").get(1).asDouble(), 1e-6);
		assertEquals(0.0, f.accessor(0).get("min").get(2).asDouble(), 1e-6);
		assertEquals(30.0, f.accessor(0).get("max").get(2).asDouble(), 1e-6);
	}
}
