package org.abstractica.smartcubes.base.connection;

import org.abstractica.javacsg.JavaCSG;
import org.abstractica.javacsg.JavaCSGFactory;
import org.abstractica.smartcubes.base.MadePart;
import org.abstractica.smartcubes.base.bricks.BasicBricks;
import org.abstractica.smartcubes.base.bricks.CrossBricks;
import org.abstractica.smartcubes.base.plates.PlatesOld;
import org.abstractica.smartcubes.scale1.ballbearings.BBAxlesAndPlates;
import org.abstractica.smartcubes.scale1.ballbearings.BBAxlesAndPlatesOld;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.function.IntFunction;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * The bearing joint's parts declare their connection points (phase 7, the bearing family; the joint is in PLAN.md,
 * recipes): the two bearing plates ({@code BBPlate}, {@code BBSimplePlate}), the free and the two lock inserts, and
 * {@code BBDummy}, the printed stand-in for the bought thrust bearing, the thin spacer ({@code BBSpacer}), the
 * axle lock (its barbs) and the axles (their head and snap ends; the older axles, 1 and 6 to 11, are made by {@code BBAxlesAndPlatesOld} too, their
 * points written by hand beside it). The old lock insert, the dummy and the spacer are made by {@code BBAxlesAndPlatesOld}, which is kept as it is; their points are written by hand beside it.
 * <p>
 * The expected points here are written from the parts' drawings, not from the code: every declared point must be on
 * the list and the list complete. Every declared point fits its probe, and a scan finds exactly the declared points.
 * These parts are fixed millimetres (the bearing and the axle are bought sizes), so their faces and seats are off the
 * 4 mm lattice in z (z = 2.2, 3.6, 4.4): the scan runs at the lattice in x and y and at each part's own feature planes
 * in z ({@link Probes#scanPlanes}), every kind, facing every way. A feature at another height would not be seen.
 * They are not checked at {@code scale} 0.5: they take no scale.
 * <p>
 * The ten bearing, axle and lock kinds' probes are also run over a bar, a square plate, an inside corner plate and a brace, where they
 * must find nothing (the other families' scans look only for their own kinds, {@link Probes#CORE_KINDS}).
 */
class BearingConnectionsTest
{
	private static final JavaCSG CSG = JavaCSGFactory.createManifold();
	private static final int RES = 32;
	private static final List<Kind> BEARING_KINDS = List.of(Kind.BEARING_SEAT, Kind.BEARING, Kind.INSERT_POCKET,
			Kind.INSERT_KEY, Kind.INSERT_BOSS, Kind.AXLE_HOLE, Kind.AXLE_HEAD, Kind.AXLE_SNAP, Kind.RING, Kind.AXLE_LOCK);

	@Test
	void kinds_areTheCoreSevenTheBearingTenTheWheelTwoAndTheMotorTwo()
	{
		List<Kind> all = new ArrayList<>(Probes.CORE_KINDS);
		all.addAll(BEARING_KINDS);
		all.addAll(WheelConnectionsTest.WHEEL_KINDS);
		all.addAll(MotorAndBambuConnectionsTest.MOTOR_KINDS);
		assertEquals(List.of(Kind.values()), all, "a new kind must join one list, so some scan looks for it");
	}

	/** A bearing part made at a resolution, the points it must declare, and the heights its features are at. */
	record Case(String name, IntFunction<MadePart> make, List<ConnectionPoint> expected, double[] planes, Set<Kind> notScanned)
	{
		Case(String name, IntFunction<MadePart> make, List<ConnectionPoint> expected, double[] planes)
		{
			this(name, make, expected, planes, Set.of());
		}

		@Override
		public String toString()
		{
			return name;
		}
	}

	private static ConnectionPoint p(Kind k, double x, double y, double z, Direction d, Turn t)
	{
		return new ConnectionPoint(k, x, y, z, d, t);
	}

	/** The four balls of a bearing plate, on its top face (z = 3.6) at the corners of a 16 mm square around the axis. */
	private static List<ConnectionPoint> plateBalls()
	{
		List<ConnectionPoint> balls = new ArrayList<>();
		for (double x : new double[]{-8, 8})
		{
			for (double y : new double[]{-8, 8})
			{
				balls.add(p(Kind.BALL, x, y, 3.6, Direction.Z_PLUS, Turn.FREE));
			}
		}
		return balls;
	}

	/** An insert: key and boss at the plate-face plane (z = 1.4), axle-hole openings at z = 0 and 4.4. */
	private static List<ConnectionPoint> insert(Turn axle)
	{
		return List.of(p(Kind.INSERT_KEY, 0, 0, 1.4, Direction.Z_MINUS, Turn.QUARTER),
				p(Kind.INSERT_BOSS, 0, 0, 1.4, Direction.Z_PLUS, Turn.FREE),
				p(Kind.AXLE_HOLE, 0, 0, 0, Direction.Z_MINUS, axle),
				p(Kind.AXLE_HOLE, 0, 0, 4.4, Direction.Z_PLUS, axle));
	}

	static List<Case> cases()
	{
		ConnectionPoint seat = p(Kind.BEARING_SEAT, 0, 0, 2.2, Direction.Z_MINUS, Turn.FREE);
		List<ConnectionPoint> bbPlate = new ArrayList<>(List.of(seat, p(Kind.INSERT_POCKET, 0, 0, 3.6, Direction.Z_PLUS, Turn.QUARTER)));
		bbPlate.addAll(plateBalls());
		List<ConnectionPoint> simple = new ArrayList<>(List.of(seat));
		simple.addAll(plateBalls());
		double[] platePlanes = {0, 2.2, 3.6};
		double[] insertPlanes = {0, 1.4, 4.4};
		return List.of(
				new Case("BBPlate", r -> new BBAxlesAndPlates(CSG, r).bbPlatePart(), bbPlate, platePlanes),
				new Case("BBSimplePlate", r -> new BBAxlesAndPlates(CSG, r).bbSimplePlatePart(), simple, platePlanes),
				new Case("BBPlateAxelFree", r -> new BBAxlesAndPlates(CSG, r).bbPlateAxleFreePart(), insert(Turn.FREE), insertPlanes),
				new Case("SlittedBBPlateAxelLock", r -> new BBAxlesAndPlates(CSG, r).bbPlateAxleLockPart(), insert(Turn.FIXED), insertPlanes),
				new Case("BBPlateAxelLock (old)", r -> new BBAxlesAndPlatesOld(CSG, r).bbPlate2AxleLockPart(), insert(Turn.HALF), insertPlanes),
				new Case("BBDummy (old)", r -> new BBAxlesAndPlatesOld(CSG, r).bbDummyPart(), List.of(
						p(Kind.BEARING, 0, 0, 0, Direction.Z_MINUS, Turn.FREE),
						p(Kind.BEARING, 0, 0, 5, Direction.Z_PLUS, Turn.FREE),
						p(Kind.AXLE_HOLE, 0, 0, 0, Direction.Z_MINUS, Turn.FREE),
						p(Kind.AXLE_HOLE, 0, 0, 5, Direction.Z_PLUS, Turn.FREE)), new double[]{0, 5}),
				// the thin spacer: a 1.4 mm washer whose hole grips the axle's flats
				new Case("BBSpacer (old)", r -> new BBAxlesAndPlatesOld(CSG, r).bbThinSpacerPart(), List.of(
						p(Kind.AXLE_HOLE, 0, 0, 0, Direction.Z_MINUS, Turn.HALF),
						p(Kind.AXLE_HOLE, 0, 0, 1.4, Direction.Z_PLUS, Turn.HALF)), new double[]{0, 1.4}),
				// the axles, standing along +z: the head's top at 1.8, the top lip's shoulder at z = l + 2, where l is the
				// profile's length (the newer axle: l = 8n - 3; the older one, which counted differently: l = 8n + 13)
				axle("Axle1 (old shape)", r -> new BBAxlesAndPlates(CSG, r).axlePart(1, false), Kind.AXLE_HEAD, 23, Turn.HALF),
				axle("Axle5", r -> new BBAxlesAndPlates(CSG, r).axlePart(5, false), Kind.AXLE_HEAD, 39, Turn.FIXED),
				axle("Axle9", r -> new BBAxlesAndPlates(CSG, r).axlePart(9, false), Kind.AXLE_HEAD, 71, Turn.FIXED),
				axle("Axle13", r -> new BBAxlesAndPlates(CSG, r).axlePart(13, false), Kind.AXLE_HEAD, 103, Turn.FIXED),
				axle("SlittedAxle9", r -> new BBAxlesAndPlates(CSG, r).axlePart(9, true), Kind.AXLE_SNAP, 71, Turn.FIXED),
				axle("Axle6 (old)", r -> new BBAxlesAndPlatesOld(CSG, r).axlePart(6), Kind.AXLE_HEAD, 63, Turn.HALF),
				axle("Axle7 (old)", r -> new BBAxlesAndPlatesOld(CSG, r).axlePart(7), Kind.AXLE_HEAD, 71, Turn.HALF),
				axle("Axle8 (old)", r -> new BBAxlesAndPlatesOld(CSG, r).axlePart(8), Kind.AXLE_HEAD, 79, Turn.HALF),
				axle("Axle11 (old)", r -> new BBAxlesAndPlatesOld(CSG, r).axlePart(11), Kind.AXLE_HEAD, 103, Turn.HALF),
				// the axle lock, standing along +z, head down: its barbs' shoulder at z = 7, facing the head (Tog's ruling)
				new Case("AxleLock", r -> new BBAxlesAndPlates(CSG, r).axleLockPart(), List.of(
						p(Kind.AXLE_LOCK, 0, 0, 7, Direction.Z_MINUS, Turn.HALF)), new double[]{7}),
				// the bearing housing: the block, its four rings and the support plate
				new Case("BBExtension (old)", r -> new BBAxlesAndPlatesOld(CSG, r).bbExtensionPart(), housing(), new double[]{0, 1.4, 4, 16}),
				ring("BBExtensionRingA", r -> new BBAxlesAndPlates(CSG, r).bbExtensionRingAPart(), 1.4),
				ring("BBExtensionRingB", r -> new BBAxlesAndPlates(CSG, r).bbExtensionRingBPart(), 3),
				ring("BBExtensionRingC", r -> new BBAxlesAndPlates(CSG, r).bbExtensionRingCPart(), 8),
				ring("BBExtensionRingD", r -> new BBAxlesAndPlates(CSG, r).bbExtensionRingDPart(), 9.6),
				new Case("BBSingleSupportPlate (old)", r -> new BBAxlesAndPlatesOld(CSG, r).bbExtensionSingleSupportPlatePart(),
						supportPlate(), new double[]{0, 4}));
	}

	/**
	 * The housing block (24 by 24 by 16 mm): the seat on its bore's floor (z = 1.4, facing up the bore), four dimples
	 * in its bottom face and four balls on its top face at the corners of a 16 mm square around the axis, and two
	 * dimples in each side face, 4 mm up, 8 mm either side of the middle.
	 */
	private static List<ConnectionPoint> housing()
	{
		List<ConnectionPoint> points = new ArrayList<>(List.of(p(Kind.BEARING_SEAT, 0, 0, 1.4, Direction.Z_PLUS, Turn.FREE)));
		for (double a : new double[]{-8, 8})
		{
			for (double b : new double[]{-8, 8})
			{
				points.add(p(Kind.DIMPLE, a, b, 0, Direction.Z_MINUS, Turn.FREE));
				points.add(p(Kind.BALL, a, b, 16, Direction.Z_PLUS, Turn.FREE));
			}
			points.add(p(Kind.DIMPLE, a, 12, 4, Direction.Y_PLUS, Turn.FREE));
			points.add(p(Kind.DIMPLE, a, -12, 4, Direction.Y_MINUS, Turn.FREE));
			points.add(p(Kind.DIMPLE, 12, a, 4, Direction.X_PLUS, Turn.FREE));
			points.add(p(Kind.DIMPLE, -12, a, 4, Direction.X_MINUS, Turn.FREE));
		}
		return points;
	}

	/**
	 * A housing ring standing on z = 0: a ring face at each end. Its scan leaves out the clicker hole's kind: the
	 * ring's plain 11 mm hole is a clicker hole's width, and in the two tall rings (8 and 9.6 mm) deep enough for its
	 * probe, which does not look for the hole's click ridge; but the ring sits inside the housing's bore, where only
	 * the axle reaches its hole.
	 */
	private static Case ring(String name, IntFunction<MadePart> make, double height)
	{
		return new Case(name, make, List.of(p(Kind.RING, 0, 0, 0, Direction.Z_MINUS, Turn.FREE),
				p(Kind.RING, 0, 0, height, Direction.Z_PLUS, Turn.FREE)), new double[]{0, height}, Set.of(Kind.HOLE));
	}

	/** The support plate (40 by 24 by 4 mm, from the origin): a cross pocket opening down at (12, 12), six balls on top. */
	private static List<ConnectionPoint> supportPlate()
	{
		List<ConnectionPoint> points = new ArrayList<>(List.of(p(Kind.CROSS_POCKET, 12, 12, 0, Direction.Z_MINUS, Turn.QUARTER)));
		for (double x : new double[]{4, 20, 36})
		{
			for (double y : new double[]{4, 20})
			{
				points.add(p(Kind.BALL, x, y, 4, Direction.Z_PLUS, Turn.FREE));
			}
		}
		return points;
	}

	/** An axle: its bottom end (a head, or a double-slit axle's snap end) at z = 1.8 facing +z, its snap end at {@code top} facing -z. */
	private static Case axle(String name, IntFunction<MadePart> make, Kind bottom, double top, Turn turn)
	{
		return new Case(name, make, List.of(p(bottom, 0, 0, 1.8, Direction.Z_PLUS, turn),
				p(Kind.AXLE_SNAP, 0, 0, top, Direction.Z_MINUS, turn)), new double[]{1.8, top});
	}

	@ParameterizedTest(name = "{0}")
	@MethodSource("cases")
	@Timeout(120)
	void part_declaresExactlyItsDrawnPoints_andEachFits(Case c)
	{
		MadePart part = c.make().apply(RES);
		assertEquals(new HashSet<>(c.expected()), new HashSet<>(part.points()), c + ": the declared points");
		assertEquals(part.points().size(), new HashSet<>(part.points()).size(), c + ": no point twice");
		assertEquals(c.make().apply(128).points(), part.points(), "the points do not depend on the resolution");
		List<String> failures = new Probes(CSG).checkAll(part);
		assertTrue(failures.isEmpty(), String.join("\n", failures));
	}

	@ParameterizedTest(name = "{0}")
	@MethodSource("cases")
	@Timeout(300)
	void part_scanAtItsPlanes_findsExactlyTheDeclaredPoints(Case c)
	{
		MadePart part = c.make().apply(RES);
		List<Kind> kinds = new ArrayList<>(List.of(Kind.values()));
		kinds.removeAll(c.notScanned());
		assertScanFindsExactly(part.points(), new Probes(CSG).scanPlanes(part, kinds, c.planes()), part.name());
	}

	@Test
	@Timeout(300)
	void bearingKinds_findNothingOnABarAPlateACornerPlateOrABrace()
	{
		Probes probes = new Probes(CSG);
		assertScanFindsExactly(List.of(), probes.scanLattice(new BasicBricks(CSG, 1.0, RES).bar(1, 1, 1), BEARING_KINDS), "bar 1x1x1");
		assertScanFindsExactly(List.of(), probes.scanLattice(new PlatesOld(CSG, 1.0, RES).squarePlatePart(), BEARING_KINDS), "SquarePlate");
		assertScanFindsExactly(List.of(), probes.scanLattice(new PlatesOld(CSG, 1.0, RES).insideCornerPart(1, 1), BEARING_KINDS), "InsideCornerPlate1x1");
		assertScanFindsExactly(List.of(), probes.scanLattice(new CrossBricks(CSG, 1.0, RES).crossBrickPart(2, 1, 1), BEARING_KINDS), "CrossBrick2x1x1");
	}

	private static void assertScanFindsExactly(List<ConnectionPoint> declared, Set<ConnectionPoint> found, String name)
	{
		Set<ConnectionPoint> undeclared = new HashSet<>(found);
		undeclared.removeAll(declared);
		Set<ConnectionPoint> notFound = new HashSet<>(declared);
		notFound.removeAll(found);
		assertTrue(undeclared.isEmpty() && notFound.isEmpty(),
				name + ": found but not declared: " + undeclared + "\ndeclared but not found: " + notFound);
	}
}
