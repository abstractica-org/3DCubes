package org.abstractica.smartcubes.editor;

import org.abstractica.javacsg.Geometry3D;
import org.abstractica.javacsg.JavaCSG;
import org.abstractica.javacsg.JavaCSGFactory;
import org.abstractica.smartcubes.base.connection.Direction;
import org.abstractica.smartcubes.structure.JointRecipes;
import org.abstractica.smartcubes.structure.PlacedPart;
import org.abstractica.smartcubes.structure.Rotation;
import org.abstractica.smartcubes.structure.Structure;
import org.abstractica.smartcubes.structure.StructureFile;
import org.abstractica.smartcubes.structure.Vec3i;
import org.junit.jupiter.api.Test;

import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * The matrix the page places a mesh with ({@link PartMatrix}) puts it where {@link PlacedPart#solid} puts the part: the
 * part's own mesh moved by the matrix has the same corners as JavaCSG's mesh of the placed solid.
 */
class PartMatrixTest
{
	private static final JavaCSG CSG = JavaCSGFactory.createManifold();
	private static final Structure STAND = load();
	private static final JointRecipes RECIPES = new JointRecipes(CSG, STAND.scale(), EditorStructure.ANGULAR_RESOLUTION);

	private static Structure load()
	{
		try
		{
			return StructureFile.load(Path.of(EditorServer.DEFAULT_STRUCTURE.toString()), CSG, EditorStructure.ANGULAR_RESOLUTION);
		}
		catch (Exception e)
		{
			throw new IllegalStateException(e);
		}
	}

	/** One part of each kind of the stand for every rotation it has: all its turned bars, clickers and plates. */
	@Test
	void theMatrixPlacesEachTurnedPartOfTheStandAsSolidDoes()
	{
		Set<String> seen = new HashSet<>();
		int compared = 0;
		for (PlacedPart p : STAND.parts(RECIPES))
		{
			if (!p.rotation().equals(Rotation.IDENTITY) && seen.add(p.part().name() + " " + p.rotation()))
			{
				assertSamePlace(p);
				compared++;
			}
		}
		assertTrue(compared >= 10, "compared " + compared + " turned parts");
	}

	/** The stand has no lifted part (only bearing joints lift), so a lifted, turned and moved clicker is made here. */
	@Test
	void theMatrixLiftsBeforeItTurns()
	{
		PlacedPart clicker = STAND.parts(RECIPES).stream().filter(p -> p.part().name().equals("BaseClicker")).findFirst().orElseThrow();
		for (Direction d : Direction.values())
		{
			assertSamePlace(new PlacedPart("lifted", clicker.part(), Rotation.zTo(d), new Vec3i(3, -2, 5), 3.6));
		}
	}

	/** The corners of the part's mesh moved by the matrix are the corners of the placed solid's mesh (to 0.001 mm). */
	private static void assertSamePlace(PlacedPart p)
	{
		double[] m = PartMatrix.of(p, STAND.quarter());
		TriangleMesh own = TriangleMesh.of(CSG, p.part().shape());
		Geometry3D solid = p.solid(CSG, STAND.quarter());
		TriangleMesh placed = TriangleMesh.of(CSG, solid);
		String what = p.name() + " (" + p.part().name() + ", " + p.rotation() + ", lift " + p.lift() + ")";
		assertEquals(placed.vertexCount(), own.vertexCount(), what);
		Map<String, List<double[]>> moved = new HashMap<>();
		for (int i = 0; i < own.vertexCount(); i++)
		{
			float[] v = own.positions();
			double[] w = PartMatrix.apply(m, v[3 * i], v[3 * i + 1], v[3 * i + 2]);
			moved.computeIfAbsent(cell(w, 0, 0, 0), k -> new ArrayList<>()).add(w);
		}
		for (int i = 0; i < placed.vertexCount(); i++)
		{
			float[] v = placed.positions();
			double[] e = {v[3 * i], v[3 * i + 1], v[3 * i + 2]};
			assertTrue(hasNear(moved, e), what + ": no moved corner near the placed solid's corner " + Arrays.toString(e));
		}
		double[] lo = {Double.MAX_VALUE, Double.MAX_VALUE, Double.MAX_VALUE}, hi = {-Double.MAX_VALUE, -Double.MAX_VALUE, -Double.MAX_VALUE};
		for (int i = 0; i < own.vertexCount(); i++)
		{
			float[] v = own.positions();
			double[] w = PartMatrix.apply(m, v[3 * i], v[3 * i + 1], v[3 * i + 2]);
			for (int k = 0; k < 3; k++)
			{
				lo[k] = Math.min(lo[k], w[k]);
				hi[k] = Math.max(hi[k], w[k]);
			}
		}
		double[] min = {solid.getMin().x(), solid.getMin().y(), solid.getMin().z()};
		double[] max = {solid.getMax().x(), solid.getMax().y(), solid.getMax().z()};
		assertArrayEquals(min, lo, 1e-3, "JavaCSG's own bounding box of " + p.name());
		assertArrayEquals(max, hi, 1e-3, "JavaCSG's own bounding box of " + p.name());
	}

	private static final double NEAR = 0.001; // mm; the meshes are floats, which at 300 mm keep about 0.00003 mm

	/** Whether some moved corner is within {@link #NEAR} of {@code e} in each coordinate. */
	private static boolean hasNear(Map<String, List<double[]>> moved, double[] e)
	{
		for (int dx = -1; dx <= 1; dx++)
		{
			for (int dy = -1; dy <= 1; dy++)
			{
				for (int dz = -1; dz <= 1; dz++)
				{
					for (double[] w : moved.getOrDefault(cell(e, dx, dy, dz), List.of()))
					{
						if (Math.abs(w[0] - e[0]) <= NEAR && Math.abs(w[1] - e[1]) <= NEAR && Math.abs(w[2] - e[2]) <= NEAR)
						{
							return true;
						}
					}
				}
			}
		}
		return false;
	}

	/** The cell of side {@link #NEAR} that {@code v} is in, moved by (dx, dy, dz) cells. */
	private static String cell(double[] v, int dx, int dy, int dz)
	{
		return (Math.floor(v[0] / NEAR) + dx) + "," + (Math.floor(v[1] / NEAR) + dy) + "," + (Math.floor(v[2] / NEAR) + dz);
	}
}
