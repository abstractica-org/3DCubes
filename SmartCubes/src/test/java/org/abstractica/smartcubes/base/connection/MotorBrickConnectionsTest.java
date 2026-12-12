package org.abstractica.smartcubes.base.connection;

import org.abstractica.javacsg.Geometry3D;
import org.abstractica.javacsg.JavaCSG;
import org.abstractica.javacsg.JavaCSGFactory;
import org.abstractica.smartcubes.base.MadePart;
import org.abstractica.smartcubes.base.bricks.BasicBricks;
import org.abstractica.smartcubes.scale1.motorbricks.dc.ttmotor.TTMotorBrick8x1x1Bolts;
import org.abstractica.smartcubes.scale1.motorbricks.servo.mg996r.MG996RBrick;
import org.abstractica.smartcubes.structure.JointKind;
import org.abstractica.smartcubes.structure.JointRecipes;
import org.abstractica.smartcubes.structure.Rotation;
import org.abstractica.smartcubes.structure.Structure;
import org.abstractica.smartcubes.structure.Vec3i;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * The two motor bricks, each printed as several pieces in one file, declare their points as one assembled brick (Tog's
 * ruling, 2026-12-12, {@code decisions/2026-12-11-the-two-motor-bricks-are-each-printed.md}).
 * <p>
 * The expected points are written from the grid, not the code: both bricks sit in the bars' frame, so a hole opens at a
 * cell's centre (12, 28, …) and dimples at the grid's corners (4, 20, …). A full-lattice scan of the assembled brick
 * finds exactly them. What joins bought parts (the motor, the bearing, the bolts) has no point. What the print file
 * holds is pinned by {@code baseline/parts.tsv} and, byte for byte before and after, by {@code ShapeCheck}; here it is
 * checked to be the same pieces as the assembled brick's.
 */
class MotorBrickConnectionsTest
{
	private static final JavaCSG CSG = JavaCSGFactory.createManifold();
	private static final int RES = 32;

	private static MadePart ttBrick(int res)
	{
		return new TTMotorBrick8x1x1Bolts().madePart(CSG, 1, res);
	}

	private static MadePart servoBrick(int res)
	{
		return new MG996RBrick().madePart(CSG, res);
	}

	private static ConnectionPoint p(Kind k, double x, double y, double z, Direction d)
	{
		return new ConnectionPoint(k, x, y, z, d, Turn.FREE);
	}

	/** An 8 by 1 by 1 bar's points on its first and last cell: 5 holes and 20 dimples each. */
	private static List<ConnectionPoint> ttPoints()
	{
		List<ConnectionPoint> points = new ArrayList<>();
		for (double x : new double[]{12, 124})
		{
			boolean first = x == 12;
			double end = first ? 0 : 136;
			Direction out = first ? Direction.X_MINUS : Direction.X_PLUS;
			points.add(p(Kind.HOLE, end, 12, 12, out));
			points.add(p(Kind.HOLE, x, 0, 12, Direction.Y_MINUS));
			points.add(p(Kind.HOLE, x, 24, 12, Direction.Y_PLUS));
			points.add(p(Kind.HOLE, x, 12, 0, Direction.Z_MINUS));
			points.add(p(Kind.HOLE, x, 12, 24, Direction.Z_PLUS));
			for (double u : new double[]{4, 20})
			{
				for (double v : new double[]{4, 20})
				{
					points.add(p(Kind.DIMPLE, end, u, v, out));
					points.add(p(Kind.DIMPLE, x - 12 + u, 0, v, Direction.Y_MINUS));
					points.add(p(Kind.DIMPLE, x - 12 + u, 24, v, Direction.Y_PLUS));
					points.add(p(Kind.DIMPLE, x - 12 + u, v, 0, Direction.Z_MINUS));
					points.add(p(Kind.DIMPLE, x - 12 + u, v, 24, Direction.Z_PLUS));
				}
			}
		}
		return points;
	}

	/** A 1 by 5 by 3 bar's points on every face but the one at x = 24, where the arms stand: 31 holes, 64 dimples. */
	private static List<ConnectionPoint> servoPoints()
	{
		List<ConnectionPoint> points = new ArrayList<>();
		for (int k = 0; k < 3; k++)
		{
			for (int j = 0; j < 5; j++)
			{
				points.add(p(Kind.HOLE, 0, 12 + 16 * j, 12 + 16 * k, Direction.X_MINUS));
			}
			points.add(p(Kind.HOLE, 12, 0, 12 + 16 * k, Direction.Y_MINUS));
			points.add(p(Kind.HOLE, 12, 88, 12 + 16 * k, Direction.Y_PLUS));
		}
		for (int j = 0; j < 5; j++)
		{
			points.add(p(Kind.HOLE, 12, 12 + 16 * j, 0, Direction.Z_MINUS));
			points.add(p(Kind.HOLE, 12, 12 + 16 * j, 56, Direction.Z_PLUS));
		}
		for (int k = 0; k <= 3; k++)
		{
			for (int j = 0; j <= 5; j++)
			{
				points.add(p(Kind.DIMPLE, 0, 4 + 16 * j, 4 + 16 * k, Direction.X_MINUS));
			}
		}
		for (double x : new double[]{4, 20})
		{
			for (int k = 0; k <= 3; k++)
			{
				points.add(p(Kind.DIMPLE, x, 0, 4 + 16 * k, Direction.Y_MINUS));
				points.add(p(Kind.DIMPLE, x, 88, 4 + 16 * k, Direction.Y_PLUS));
			}
			for (int j = 0; j <= 5; j++)
			{
				points.add(p(Kind.DIMPLE, x, 4 + 16 * j, 0, Direction.Z_MINUS));
				points.add(p(Kind.DIMPLE, x, 4 + 16 * j, 56, Direction.Z_PLUS));
			}
		}
		return points;
	}

	@Test
	@Timeout(120)
	void ttMotorBrick_declaresExactlyItsDrawnPoints_andEachFits()
	{
		assertEquals(50, ttPoints().size());
		assertDrawnPointsFit(ttBrick(RES), ttBrick(128), ttPoints(), "TTMotorBrick");
	}

	@Test
	@Timeout(120)
	void servoBrick_declaresExactlyItsDrawnPoints_andEachFits()
	{
		assertEquals(95, servoPoints().size());
		assertDrawnPointsFit(servoBrick(RES), servoBrick(128), servoPoints(), "ServoBrick");
	}

	@Test
	@Timeout(600)
	void ttMotorBrick_latticeScan_findsExactlyTheDeclaredPoints()
	{
		assertScanFindsExactly(ttBrick(RES));
	}

	@Test
	@Timeout(600)
	void servoBrick_latticeScan_findsExactlyTheDeclaredPoints()
	{
		assertScanFindsExactly(servoBrick(RES));
	}

	/**
	 * The assembled brick is the size its cells say, and its pieces are the print file's: the same volume, so no piece
	 * is missing and none lies inside another. The print file holds them apart.
	 */
	@Test
	@Timeout(120)
	void assembledBrick_isThePrintFilesPieces_putTogether()
	{
		assertBox(ttBrick(RES).shape(), 136, 24, 24);
		assertBox(servoBrick(RES).shape(), 88, 88, 56);
		for (MadePart brick : List.of(ttBrick(RES), servoBrick(RES)))
		{
			double volume = Probes.volume(brick.shape());
			assertTrue(volume > 1000, brick.name() + " is empty");
			assertEquals(Probes.volume(brick.printShape()), volume, 1e-3, brick.name() + ": assembled and printed volume");
		}
	}

	/** Each lid sits where its bolts need it: the four bolt holes run straight through the assembled brick, top to bottom. */
	@Test
	@Timeout(120)
	void boltHoles_runThroughTheAssembledBrick()
	{
		assertBoltHolesClear(ttBrick(RES), 24, new double[]{28, 108}, new double[]{6, 18});
		assertBoltHolesClear(servoBrick(RES), 56, new double[]{29, 83}, new double[]{4, 20, 68, 84});
	}

	private static void assertBoltHolesClear(MadePart brick, double height, double[] xs, double[] ys)
	{
		Geometry3D bolt = CSG.cylinder3D(3, height, RES, false); // an M3 bolt in its 3.4 mm hole
		for (double x : xs)
		{
			for (double y : ys)
			{
				Geometry3D blocked = CSG.intersection3D(brick.shape(), CSG.translate3D(x, y, 0).transform(bolt));
				assertEquals(0, Probes.volume(blocked), Probes.EMPTY_MM3, brick.name() + ": the bolt at " + x + ", " + y);
			}
		}
	}

	/** Placed as one part in a structure's cells (phase 8), each brick takes a bar on a fixed joint. */
	@Test
	@Timeout(120)
	void motorBricks_joinABar_inAStructure()
	{
		MadePart bar = new BasicBricks(CSG, 1, RES).bar(2, 1, 1);
		Structure s = new Structure(1);
		s.place("tt", ttBrick(RES), Vec3i.ZERO, Rotation.IDENTITY);
		s.place("servo", servoBrick(RES), new Vec3i(0, 10, 0), Rotation.IDENTITY);
		s.place("bar on tt", bar, new Vec3i(9, 0, 0), Rotation.IDENTITY);
		s.place("bar on servo", bar, new Vec3i(0, 12, 4), Rotation.IDENTITY);
		s.join("tt", "bar on tt", new Vec3i(7, 0, 0), Direction.X_PLUS, JointKind.FIXED);
		s.join("servo", "bar on servo", new Vec3i(0, 12, 2), Direction.Z_PLUS, JointKind.FIXED);
		assertEquals(List.of(), s.check(new JointRecipes(CSG, 1, RES)));
	}

	private static void assertBox(Geometry3D g, double x, double y, double z)
	{
		double[] got = {g.getMin().x(), g.getMin().y(), g.getMin().z(), g.getMax().x(), g.getMax().y(), g.getMax().z()};
		double[] want = {0, 0, 0, x, y, z};
		for (int i = 0; i < 6; i++)
		{
			assertEquals(want[i], got[i], 1e-4);
		}
	}

	private static void assertDrawnPointsFit(MadePart part, MadePart fine, List<ConnectionPoint> expected, String name)
	{
		assertEquals(name, part.name());
		assertEquals(new HashSet<>(expected), new HashSet<>(part.points()), name + ": the declared points");
		assertEquals(expected.size(), part.points().size(), name + ": no point twice");
		assertEquals(fine.points(), part.points(), "the points do not depend on the resolution");
		List<String> failures = new Probes(CSG).checkAll(part);
		assertTrue(failures.isEmpty(), String.join("\n", failures));
	}

	/** The core kinds but the clicker tip, as for the braces: its probe fits inside a cell where no tip is. */
	private static void assertScanFindsExactly(MadePart part)
	{
		List<Kind> kinds = new ArrayList<>(Probes.CORE_KINDS);
		kinds.remove(Kind.CLICKER_TIP);
		kinds.addAll(MotorAndBambuConnectionsTest.MOTOR_KINDS);
		Set<ConnectionPoint> found = new Probes(CSG).scanLattice(part, kinds);
		Set<ConnectionPoint> undeclared = new HashSet<>(found);
		undeclared.removeAll(part.points());
		Set<ConnectionPoint> notFound = new HashSet<>(part.points());
		notFound.removeAll(found);
		assertTrue(undeclared.isEmpty() && notFound.isEmpty(),
				part.name() + ": found but not declared: " + undeclared + "\ndeclared but not found: " + notFound);
	}
}
