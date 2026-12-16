package org.abstractica.smartcubes.structure;

import org.abstractica.javacsg.JavaCSG;
import org.abstractica.javacsg.JavaCSGFactory;
import org.abstractica.smartcubes.base.MadePart;
import org.abstractica.smartcubes.base.bricks.BasicBricks;
import org.abstractica.smartcubes.base.connection.Direction;
import org.abstractica.smartcubes.baseline.ShapeCheck;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Nothing in a structure may take up the same space (PLAN.md, phase 8). That the recipes' own parts do not is in
 * {@link JointRecipesTest} and {@link BearingRecipeTest}, whose checks include this one, at every turn.
 */
class OverlapTest
{
	private static final JavaCSG CSG = JavaCSGFactory.createManifold();
	private static final BasicBricks BRICKS = new BasicBricks(CSG, 1.0, 32);
	private static final MadePart LONG = BRICKS.bar(3, 1, 1), CUBE = BRICKS.bar(1, 1, 1);
	private static final JointRecipes RECIPES = new JointRecipes(CSG, 1.0, 32);

	/** Bars are 24 mm on a 16 mm grid: two bars in neighbouring cells share 8 mm. */
	@Test
	void barsInNeighbouringCellsOverlap_barsTwoCellsApartDoNot()
	{
		for (Direction d : Direction.values())
		{
			Structure near = new Structure(1.0);
			near.place("one", CUBE, Vec3i.ZERO, Rotation.IDENTITY);
			near.place("two", CUBE, Vec3i.of(d), Rotation.IDENTITY);
			List<String> found = near.check(RECIPES);
			assertEquals(1, found.size(), d + ": " + found);
			assertTrue(found.get(0).startsWith("one and two overlap by "), found.get(0));
			Structure apart = new Structure(1.0);
			apart.place("one", CUBE, Vec3i.ZERO, Rotation.IDENTITY);
			apart.place("two", CUBE, Vec3i.of(d).times(2), Rotation.IDENTITY);
			assertEquals(List.of(), apart.check(RECIPES), d.toString());
		}
	}

	/** A bar pushed into the half cell where a joint's plates are: the bar and the joint's parts are named. */
	@Test
	void aPartInAJointsPlaceIsReported()
	{
		Structure s = new Structure(1.0);
		s.place("lower", LONG, Vec3i.ZERO, Rotation.IDENTITY);
		s.place("upper", CUBE, new Vec3i(0, 0, 2), Rotation.IDENTITY);
		s.join("lower", "upper", Vec3i.ZERO, Direction.Z_PLUS, JointKind.FIXED);
		assertEquals(List.of(), s.check(RECIPES));
		s.place("intruder", CUBE, new Vec3i(-1, 0, 1), Rotation.IDENTITY);
		List<String> found = s.check(RECIPES);
		for (String other : new String[] {"lower", "upper"})
		{
			assertTrue(found.stream().anyMatch(f -> f.startsWith(other + " and intruder overlap")), found.toString());
		}
		for (String plate : new String[] {"square plate on lower", "square plate on upper"})
		{
			assertTrue(found.stream().anyMatch(f -> f.startsWith("intruder and joint 0: " + plate + " overlap")), found.toString());
		}
	}

	/**
	 * The editor's quick check after one click ({@code check(recipes, changed)}): the same lines as the full check, except
	 * that only overlaps with a changed part are measured.
	 */
	@Test
	void theQuickCheckMeasuresOnlyOverlapsWithAChangedPart()
	{
		Structure s = new Structure(1.0);
		s.place("one", CUBE, Vec3i.ZERO, Rotation.IDENTITY);
		s.place("two", CUBE, new Vec3i(1, 0, 0), Rotation.IDENTITY);    // overlaps one
		s.place("three", CUBE, new Vec3i(0, 5, 0), Rotation.IDENTITY);
		s.place("four", CUBE, new Vec3i(1, 5, 0), Rotation.IDENTITY);   // overlaps three
		List<String> all = s.check(RECIPES);
		assertEquals(2, all.size(), all.toString());
		assertEquals(all, s.check(RECIPES, null));
		List<String> ofTwo = s.check(RECIPES, java.util.Set.of("two"));
		assertEquals(1, ofTwo.size(), ofTwo.toString());
		assertTrue(ofTwo.get(0).startsWith("one and two overlap by "), ofTwo.get(0));
		assertEquals(List.of(), s.check(RECIPES, java.util.Set.of()));
		// a joint's problem is reported whatever changed
		s.join("one", "three", Vec3i.ZERO, Direction.X_MINUS, JointKind.FIXED);
		assertEquals(s.jointProblems(), s.check(RECIPES, java.util.Set.of()));
		assertTrue(!s.jointProblems().isEmpty());
	}

	/** A part's solid is turned as its points are: a lopsided box at each of the 24 turns, against its turned corners. */
	@Test
	void solidsTurnAsPointsDo()
	{
		MadePart box = new MadePart("box", CSG.translate3D(2, 3, 5).transform(CSG.box3D(2, 4, 6, false)), List.of(), CSG.identity3D());
		for (Rotation r : Rotation.all())
		{
			PlacedPart p = new PlacedPart("box", box, r, new Vec3i(1, -2, 3), 0.7);
			double[] c = r.apply(2, 3, 8.7); // the box's middle, lifted
			double[] size = r.apply(2, 4, 6);
			var want = CSG.translate3D(c[0] + 4, c[1] - 8, c[2] + 12 - Math.abs(size[2]) / 2)
					.transform(CSG.box3D(Math.abs(size[0]), Math.abs(size[1]), Math.abs(size[2]), false));
			assertEquals(0, ShapeCheck.symmetricDifference(CSG, want, p.solid(CSG, 4)), 1e-6, r.toString());
		}
	}
}
