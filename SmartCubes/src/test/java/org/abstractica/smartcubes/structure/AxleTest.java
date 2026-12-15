package org.abstractica.smartcubes.structure;

import org.abstractica.javacsg.JavaCSG;
import org.abstractica.javacsg.JavaCSGFactory;
import org.abstractica.smartcubes.base.MadePart;
import org.abstractica.smartcubes.base.bricks.BasicBricks;
import org.abstractica.smartcubes.base.connection.ConnectionPoint;
import org.abstractica.smartcubes.base.connection.Direction;
import org.abstractica.smartcubes.base.connection.Kind;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

import java.util.ArrayList;
import java.util.List;
import java.util.OptionalInt;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * The bearing joint's axle (Tog's ruling, 2026-12-13, {@code decisions/2026-12-12-what-holds-the-ends-of-the-axle.md}): it runs
 * through both parts, with a {@code BBPlate} and a thrust bearing on each part's far face, its head on one bearing and its snap
 * lip on the other. Its length comes from the parts. {@link BearingRecipeTest} holds where every point lands and what turns.
 */
class AxleTest
{
	private static final JavaCSG CSG = JavaCSGFactory.createManifold();
	private static final int RES = 32;
	private static final BasicBricks BRICKS = new BasicBricks(CSG, 1, RES);
	private static final MadePart CUBE = BRICKS.bar(1, 1, 1);
	private static final JointRecipes RECIPES = new JointRecipes(CSG, 1, RES);

	/** The printed axles' lengths, head to snap lip, are 8n - 2.8 mm: each fits a stack 13.2 mm shorter. */
	@Test
	void theLengthComesFromTheStack()
	{
		assertEquals(OptionalInt.of(5), JointRecipes.axleLength(24)); // Axle5, 37.2 mm, through one cell (no joint makes this)
		assertEquals(OptionalInt.of(9), JointRecipes.axleLength(56)); // Axle9, 69.2 mm: two one-cell parts and the half cell
		assertEquals(OptionalInt.of(13), JointRecipes.axleLength(88)); // Axle13, 101.2 mm: one cell and three, or two and two
		assertEquals(OptionalInt.empty(), JointRecipes.axleLength(60));
		MadePart axle9 = RECIPES.axle(9);
		assertEquals("Axle9", axle9.name());
		double head = 0, snap = 0;
		for (ConnectionPoint p : axle9.points())
		{
			if (p.kind() == Kind.AXLE_HEAD)
			{
				head = p.z();
			}
			else if (p.kind() == Kind.AXLE_SNAP)
			{
				snap = p.z();
			}
		}
		assertEquals(56 + 2 * (1.4 + 5) + JointRecipes.AXLE_PLAY, snap - head, 1e-9);
	}

	private static Structure twoCubes(Direction d)
	{
		Structure s = new Structure(1);
		s.place("a", CUBE, Vec3i.ZERO, Rotation.IDENTITY);
		s.place("b", CUBE, Vec3i.of(d).times(2), Rotation.IDENTITY);
		s.join("a", "b", Vec3i.ZERO, d, JointKind.ROTATING_BEARING);
		return s;
	}

	/** Two cubes on a bearing joint, along each axis both ways: Axle9, nothing overlaps, nothing is wrong. */
	@ParameterizedTest
	@EnumSource(Direction.class)
	void twoCubesTakeAxle9AndPassTheCheck(Direction d)
	{
		Structure s = twoCubes(d);
		assertEquals(List.of(), s.check(RECIPES));
		JointRecipes.AxleEnds ends = s.axles().get(0).ends();
		Joint j = s.joints().get(0);
		assertEquals(j.faceA().minus(Vec3i.of(d).times(6)), ends.a()); // a's far face, 24 mm behind its near one
		assertEquals(j.faceB().plus(Vec3i.of(d).times(6)), ends.b());
		assertEquals("""
				1 x Axle9
				4 x BBPlate
				2 x BBPlateAxelFree
				2 x Cube1x1x1
				3 x 16 mm thrust ball bearing (bought)
				""", PartsList.of(s, RECIPES).text());
	}

	/**
	 * The far bearing and the axle's head reach 8.2 mm past a's far face, 0.2 mm more than the half cell, and nothing else may
	 * sit there (Tog's ruling). A part right behind it on the same axis would take the head into its hole's 11 mm mouth,
	 * sharing no volume: reported, and no axle. One a cell to the side has solid there: the overlap check finds it.
	 */
	@Test
	void theHeadReachesPastTheHalfCell()
	{
		Structure behind = twoCubes(Direction.Z_PLUS);
		behind.place("below", CUBE, new Vec3i(0, 0, -2), Rotation.IDENTITY);
		assertEquals(List.of("joint 0: the axle leaves its part at (3, 3, 0) quarter cells facing Z_MINUS, and its end reaches into below's hole"
				+ " across the half cell"), behind.check(RECIPES));
		assertEquals(List.of(), behind.axles());
		Structure s = twoCubes(Direction.Z_PLUS);
		s.place("below", CUBE, new Vec3i(1, 0, -2), Rotation.IDENTITY);
		List<String> problems = s.check(RECIPES);
		assertTrue(problems.stream().anyMatch(p -> p.startsWith("below and axle 0: axle overlap")), problems.toString());
	}

	/** Where another joint takes a part's far face, the axle's bearing plate cannot lie there. */
	@Test
	void aFarFaceAnotherJointTakesIsReported()
	{
		Structure s = new Structure(1);
		s.place("first", CUBE, Vec3i.ZERO, Rotation.IDENTITY);
		s.place("a", CUBE, new Vec3i(0, 0, 2), Rotation.IDENTITY);
		s.place("b", CUBE, new Vec3i(0, 0, 4), Rotation.IDENTITY);
		s.join("first", "a", Vec3i.ZERO, Direction.Z_PLUS, JointKind.FIXED);
		s.join("a", "b", new Vec3i(0, 0, 2), Direction.Z_PLUS, JointKind.ROTATING_BEARING);
		assertEquals(List.of("joint 1: the axle leaves its part at (3, 3, 8) quarter cells facing Z_MINUS, where joint 0 lies,"
				+ " so its bearing plate cannot"), s.jointProblems());
		assertEquals(List.of(), s.axles()); // and the parts list does not ask for an axle that cannot go on
		assertTrue(PartsList.of(s, RECIPES).text().endsWith("Not in the list: the axle of each bearing joint that cannot have one (1)\n"));
	}

	/** A part whose hole does not go through along the joint's axis leaves the axle nowhere to go: reported, and missing from the parts list. */
	@Test
	void aBlindHoleLeavesNoWayThrough()
	{
		List<ConnectionPoint> points = CUBE.points().stream()
				.filter(p -> !(p.kind() == Kind.HOLE && p.direction() == Direction.Z_MINUS)).toList();
		MadePart blind = new MadePart("Blind", CUBE.shape(), points, CUBE.printTurn());
		Structure s = new Structure(1);
		s.place("a", blind, Vec3i.ZERO, Rotation.IDENTITY);
		s.place("b", CUBE, new Vec3i(0, 0, 2), Rotation.IDENTITY);
		s.join("a", "b", Vec3i.ZERO, Direction.Z_PLUS, JointKind.ROTATING_BEARING);
		assertEquals(List.of("joint 0: the axle finds no hole opening on the joint's axis on the far side of a"), s.jointProblems());
		assertEquals(List.of(), s.axles());
		assertTrue(PartsList.of(s, RECIPES).text().endsWith("Not in the list: the axle of each bearing joint that cannot have one (1)\n"));
	}

	/** Along a bar, the axle runs its whole length: a bar three cells long along the axis and a cube take Axle13. */
	@Test
	void aLongBarAlongTheAxisTakesALongerAxle()
	{
		Structure s = new Structure(1);
		s.place("a", BRICKS.bar(1, 1, 3), new Vec3i(0, 0, -2), Rotation.IDENTITY);
		s.place("b", CUBE, new Vec3i(0, 0, 2), Rotation.IDENTITY);
		s.join("a", "b", Vec3i.ZERO, Direction.Z_PLUS, JointKind.ROTATING_BEARING);
		assertEquals(List.of(), s.check(RECIPES));
		assertTrue(PartsList.of(s, RECIPES).text().startsWith("1 x Axle13\n"), PartsList.of(s, RECIPES).text());
	}

	/** Of two openings facing away on the axis, the axle leaves by the nearer: past it the hole no longer runs on. */
	@Test
	void theAxleLeavesByTheNearestOpening()
	{
		MadePart bar = BRICKS.bar(1, 1, 3);
		List<ConnectionPoint> points = new ArrayList<>(bar.points());
		points.add(new ConnectionPoint(Kind.HOLE, 12, 12, 24, Direction.Z_MINUS, null)); // as made: 24 mm up, a cell and a half from its top
		Structure s = new Structure(1);
		s.place("a", new MadePart("Opened", bar.shape(), points, bar.printTurn()), new Vec3i(0, 0, -2), Rotation.IDENTITY);
		s.place("b", CUBE, new Vec3i(0, 0, 2), Rotation.IDENTITY);
		s.join("a", "b", Vec3i.ZERO, Direction.Z_PLUS, JointKind.ROTATING_BEARING);
		assertEquals(new Vec3i(3, 3, -2), s.axles().get(0).ends().a()); // z = -32 + 24 mm
	}

	/** Bearing joints in a line on one axis share one axle, through every part: three cubes take Axle13, the far parts on the outer two. */
	@Test
	void bearingJointsInALineShareOneAxle()
	{
		Structure s = twoCubes(Direction.Z_PLUS);
		s.place("c", CUBE, new Vec3i(0, 0, 4), Rotation.IDENTITY);
		s.join("c", "b", new Vec3i(0, 0, 4), Direction.Z_MINUS, JointKind.ROTATING_BEARING); // the other way round: still one line
		assertEquals(List.of(), s.check(RECIPES));
		assertEquals(1, s.axles().size());
		Structure.Axle axle = s.axles().get(0);
		assertEquals(List.of(0, 1), axle.joints());
		assertEquals("a", axle.partA());
		assertEquals("c", axle.partB());
		assertEquals("""
				1 x Axle13
				6 x BBPlate
				4 x BBPlateAxelFree
				3 x Cube1x1x1
				4 x 16 mm thrust ball bearing (bought)
				""", PartsList.of(s, RECIPES).text());
	}

	/**
	 * A part two cells thick on a cube (72 mm) takes the newer axle 11, 85.2 mm; the printed Axle11 is the older code's,
	 * 101.2 mm. The parts list names it apart, so that nobody takes the printed one.
	 */
	@Test
	void anAxleThatSharesAnOlderPrintedName_isNamedApart()
	{
		Structure s = new Structure(1);
		s.place("a", BRICKS.bar(1, 1, 2), new Vec3i(0, 0, -1), Rotation.IDENTITY);
		s.place("b", CUBE, new Vec3i(0, 0, 2), Rotation.IDENTITY);
		s.join("a", "b", Vec3i.ZERO, Direction.Z_PLUS, JointKind.ROTATING_BEARING);
		assertEquals(List.of(), s.check(RECIPES));
		assertTrue(PartsList.of(s, RECIPES).text().startsWith("1 x Axle11-newer\n"), PartsList.of(s, RECIPES).text());
		assertEquals("Axle9", RECIPES.axle(9).name());
		assertEquals("Axle13", RECIPES.axle(13).name());
	}
}
