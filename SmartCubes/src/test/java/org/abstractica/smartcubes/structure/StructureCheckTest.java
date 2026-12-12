package org.abstractica.smartcubes.structure;

import org.abstractica.javacsg.JavaCSG;
import org.abstractica.javacsg.JavaCSGFactory;
import org.abstractica.smartcubes.base.MadePart;
import org.abstractica.smartcubes.base.bricks.BasicBricks;
import org.abstractica.smartcubes.base.connection.Direction;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * The structure check of phase 8 (PLAN.md: "a rotating joint that another join holds still ... is reported"): a
 * rotating joint whose two parts the other joins put in one rigid body. Each case has a control without the
 * holding join, where nothing is reported.
 */
class StructureCheckTest
{
	private static final JavaCSG CSG = JavaCSGFactory.createManifold();
	private static final BasicBricks BRICKS = new BasicBricks(CSG, 1.0, 32);
	private static final MadePart LONG = BRICKS.bar(3, 1, 1), CUBE = BRICKS.bar(1, 1, 1);
	private static final JointRecipes RECIPES = new JointRecipes(CSG, 1.0, 32);

	/** Two bars along x, one above the other (cells z = 0 and 2), a plain rotating joint at x cell 0. */
	private static Structure twoLongBars()
	{
		Structure s = new Structure(1.0);
		s.place("lower", LONG, Vec3i.ZERO, Rotation.IDENTITY);
		s.place("upper", LONG, new Vec3i(0, 0, 2), Rotation.IDENTITY);
		s.join("lower", "upper", Vec3i.ZERO, Direction.Z_PLUS, JointKind.ROTATING_PLAIN);
		return s;
	}

	@Test
	void aRotatingJointAloneTurns()
	{
		assertEquals(List.of(), twoLongBars().check(RECIPES));
	}

	@Test
	void aRotatingJointHeldByAFixedOneElsewhereIsReported()
	{
		Structure s = twoLongBars();
		s.join("lower", "upper", new Vec3i(2, 0, 0), Direction.Z_PLUS, JointKind.FIXED);
		List<String> problems = s.check(RECIPES);
		assertEquals(1, problems.size(), problems.toString());
		assertTrue(problems.get(0).startsWith("joint 0 (ROTATING_PLAIN, lower to upper) cannot turn"), problems.get(0));
	}

	/** Two rotating joints between the same two bars, on two parallel axes: neither can turn. */
	@Test
	void twoRotatingJointsOnDifferentAxesHoldEachOther()
	{
		Structure s = twoLongBars();
		s.join("lower", "upper", new Vec3i(2, 0, 0), Direction.Z_PLUS, JointKind.ROTATING_PLAIN);
		List<String> problems = s.check(RECIPES);
		assertEquals(2, problems.size(), problems.toString());
		assertTrue(problems.get(0).startsWith("joint 0 "), problems.get(0));
		assertTrue(problems.get(1).startsWith("joint 1 "), problems.get(1));
	}

	/**
	 * A third part holds it: a long bar along x (cells 0..2, z = 0), a cube above its cell 0 (z = 2) on a rotating
	 * joint, and a cube above its cell 2 fixed to it and, along x, fixed to the first cube.
	 */
	@Test
	void aRotatingJointHeldThroughAThirdPartIsReported()
	{
		Structure s = new Structure(1.0);
		s.place("long", LONG, Vec3i.ZERO, Rotation.IDENTITY);
		s.place("turning cube", CUBE, new Vec3i(0, 0, 2), Rotation.IDENTITY);
		s.place("third cube", CUBE, new Vec3i(2, 0, 2), Rotation.IDENTITY);
		s.join("long", "turning cube", Vec3i.ZERO, Direction.Z_PLUS, JointKind.ROTATING_PLAIN);
		s.join("long", "third cube", new Vec3i(2, 0, 0), Direction.Z_PLUS, JointKind.FIXED);
		assertEquals(List.of(), s.check(RECIPES), "without the third join the cube turns");
		s.join("turning cube", "third cube", new Vec3i(0, 0, 2), Direction.X_PLUS, JointKind.FIXED);
		List<String> problems = s.check(RECIPES);
		assertEquals(1, problems.size(), problems.toString());
		assertTrue(problems.get(0).startsWith("joint 0 (ROTATING_PLAIN, long to turning cube) cannot turn"), problems.get(0));
	}

	@Test
	void aJointWithoutItsHolesIsReported()
	{
		Structure s = new Structure(1.0);
		s.place("lower", LONG, Vec3i.ZERO, Rotation.IDENTITY);
		s.place("upper", LONG, new Vec3i(0, 0, 3), Rotation.IDENTITY); // a whole cell too far
		s.join("lower", "upper", Vec3i.ZERO, Direction.Z_PLUS, JointKind.FIXED);
		List<String> problems = s.check(RECIPES);
		assertEquals(1, problems.size(), problems.toString());
		assertTrue(problems.get(0).startsWith("joint 0: upper has no hole opening"), problems.get(0));
	}

	/** The bearing is bought at one size: on another grid the check says so instead of failing. */
	@Test
	void aBearingJointOnAnotherGridIsReported()
	{
		MadePart small = new BasicBricks(CSG, 0.5, 32).bar(3, 1, 1);
		Structure s = new Structure(0.5);
		s.place("lower", small, Vec3i.ZERO, Rotation.IDENTITY);
		s.place("upper", small, new Vec3i(0, 0, 2), Rotation.IDENTITY);
		s.join("lower", "upper", Vec3i.ZERO, Direction.Z_PLUS, JointKind.ROTATING_BEARING);
		assertEquals(List.of("joint 0: the bearing joint is made for the 16 mm grid only, not for 8.0 mm"),
				s.check(new JointRecipes(CSG, 0.5, 32)));
	}

	private static Structure twoLongBarsOnABearing()
	{
		Structure s = new Structure(1.0);
		s.place("lower", LONG, Vec3i.ZERO, Rotation.IDENTITY);
		s.place("upper", LONG, new Vec3i(0, 0, 2), Rotation.IDENTITY);
		s.join("lower", "upper", Vec3i.ZERO, Direction.Z_PLUS, JointKind.ROTATING_BEARING);
		return s;
	}

	@Test
	void aBearingJointHeldByAFixedOneElsewhereIsReported()
	{
		Structure s = twoLongBarsOnABearing();
		assertEquals(List.of(), s.check(RECIPES), "alone it turns");
		s.join("lower", "upper", new Vec3i(2, 0, 0), Direction.Z_PLUS, JointKind.FIXED);
		List<String> problems = s.check(RECIPES);
		assertEquals(1, problems.size(), problems.toString());
		assertTrue(problems.get(0).startsWith("joint 0 (ROTATING_BEARING, lower to upper) cannot turn"), problems.get(0));
	}

	/** The bars touch only through their bearings, so no two contacts between the same two bodies lie on both axes. */
	@Test
	void aBearingJointAndASecondRotatingOneOnAnotherAxisHoldEachOther()
	{
		for (JointKind second : new JointKind[] {JointKind.ROTATING_BEARING, JointKind.ROTATING_PLAIN})
		{
			Structure s = twoLongBarsOnABearing();
			s.join("lower", "upper", new Vec3i(2, 0, 0), Direction.Z_PLUS, second);
			List<String> problems = s.check(RECIPES);
			assertEquals(2, problems.size(), second + ": " + problems);
			assertTrue(problems.get(0).startsWith("joint 0 "), problems.get(0));
			assertTrue(problems.get(1).startsWith("joint 1 "), problems.get(1));
		}
	}

	/** Three bars turning on one another about one axis, one above the other: every joint turns. */
	@Test
	void bearingJointsOnOneAxisAllTurn()
	{
		Structure s = twoLongBarsOnABearing();
		s.place("top", LONG, new Vec3i(0, 0, 4), Rotation.IDENTITY);
		s.join("upper", "top", new Vec3i(0, 0, 2), Direction.Z_PLUS, JointKind.ROTATING_BEARING);
		assertEquals(List.of(), s.check(RECIPES));
	}

	/** A joint names its own parts "joint 0: double clicker" and so on: a placed part may not take such a name. */
	@Test
	void aPartMayNotTakeAJointPartsName()
	{
		Structure s = new Structure(1.0);
		assertThrows(IllegalArgumentException.class, () -> s.place("joint 0: double clicker", LONG, Vec3i.ZERO, Rotation.IDENTITY));
		s.place("joint cover", LONG, Vec3i.ZERO, Rotation.IDENTITY);
	}
}
