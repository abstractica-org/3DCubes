package org.abstractica.smartcubes.structure;

import org.abstractica.javacsg.JavaCSG;
import org.abstractica.javacsg.JavaCSGFactory;
import org.abstractica.smartcubes.base.MadePart;
import org.abstractica.smartcubes.base.bricks.BasicBricks;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * The placed solids {@link JointRecipes#placedSolid} keeps for the next check: a bar's holds megabytes outside Java's
 * heap, so a long session of moving parts about must not keep every place they have been (run 34's review measured it).
 */
class KeptSolidsTest
{
	private static final JavaCSG CSG = JavaCSGFactory.createManifold();

	@Test
	void theSolidsKeptStayNearTheStructuresSize()
	{
		JointRecipes recipes = new JointRecipes(CSG, 1, 32);
		MadePart cube = new BasicBricks(CSG, 1, 32).bar(1, 1, 1);
		for (int at = 0; at < 150; at++)
		{
			Structure s = new Structure(1);
			s.place("still", cube, Vec3i.ZERO, Rotation.IDENTITY);
			s.place("moved", cube, new Vec3i(at, 0, 0), Rotation.IDENTITY);
			List<String> found = s.overlaps(recipes, Set.of("moved"));
			assertEquals(at < 2, !found.isEmpty(), "24 mm cubes " + at + " cells of 16 mm apart: " + found);
			assertTrue(recipes.solidsKeptNow() <= 2 + 64, recipes.solidsKeptNow() + " kept");
		}
		assertEquals(66, recipes.solidsKeptNow(), "but the last ones are");
	}

	/** A structure larger than the spare room is kept whole, so its next check makes nothing again. */
	@Test
	void aWholeStructuresSolidsAreKept()
	{
		JointRecipes recipes = new JointRecipes(CSG, 1, 32);
		MadePart cube = new BasicBricks(CSG, 1, 32).bar(1, 1, 1);
		Structure s = new Structure(1);
		for (int i = 0; i < 100; i++)
		{
			s.place("cube " + i, cube, new Vec3i(2 * i, 0, 0), Rotation.IDENTITY);
		}
		s.overlaps(recipes, Set.of());
		PlacedPart first = s.parts(recipes).get(0);
		JointRecipes.PlacedSolid kept = recipes.placedSolid(first, s.quarter());
		s.overlaps(recipes, Set.of());
		assertSame(kept, recipes.placedSolid(first, s.quarter()));
		assertEquals(100, recipes.solidsKeptNow());
	}
}
