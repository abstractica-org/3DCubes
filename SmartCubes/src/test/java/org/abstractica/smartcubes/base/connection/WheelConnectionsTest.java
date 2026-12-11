package org.abstractica.smartcubes.base.connection;

import org.abstractica.javacsg.JavaCSG;
import org.abstractica.javacsg.JavaCSGFactory;
import org.abstractica.smartcubes.base.MadePart;
import org.abstractica.smartcubes.base.bricks.BasicBricks;
import org.abstractica.smartcubes.base.plates.PlatesOld;
import org.abstractica.smartcubes.wheels.Wheels;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * The wheel and the tyre declare their connection points (phase 7, the last family): {@code Wheel} and {@code Tire},
 * as {@code Generate} makes them ({@code Wheels(csg, 128)}, {@code (24, 200, 8, 4, 8)}).
 * <p>
 * The expected points are written from the drawing, not the code. The wheel's hub is a one-cell brick along z: a clicker
 * hole from z = 0 to 24 (a {@link Kind#HOLE} at each end) and four dimples in each end face at (±8, ±8). The tyre sits on
 * the rim: the wheel's {@link Kind#RIM} and the tyre's {@link Kind#TYRE} are on the axis at the mid-plane (z = 12), one
 * facing each way along it, both free (round; the stretched tyre's friction holds it in practice).
 * <p>
 * The wheel is 200 mm across, so the scans run near the axis only, where the points are: the hub's kinds within 16 mm of
 * the axis, the rim's and tyre's (whose probes are checked on the whole part) within 8 mm, at every 4 mm height from 0
 * to 24. A hole or dimple farther out (in a spoke or the rim) would not be seen; the parts have none.
 */
class WheelConnectionsTest
{
	/** The wheel family's kinds; {@code BearingConnectionsTest} checks every kind is in one list. */
	static final List<Kind> WHEEL_KINDS = List.of(Kind.RIM, Kind.TYRE);

	private static final JavaCSG CSG = JavaCSGFactory.createManifold();
	private static final int RES = 32;
	private static final double[] HEIGHTS = {0, 4, 8, 12, 16, 20, 24};

	private static ConnectionPoint p(Kind k, double x, double y, double z, Direction d)
	{
		return new ConnectionPoint(k, x, y, z, d, Turn.FREE);
	}

	private static MadePart wheel(int res)
	{
		return new Wheels(CSG, res).wheelPart(24, 200, 8, 4, 8);
	}

	private static MadePart tire(int res)
	{
		return new Wheels(CSG, res).tirePart(24, 200, 8, 4, 8);
	}

	/** The hub's two hole openings and eight dimples, and the rim's two points. */
	private static List<ConnectionPoint> wheelPoints()
	{
		List<ConnectionPoint> points = new ArrayList<>(List.of(
				p(Kind.HOLE, 0, 0, 0, Direction.Z_MINUS), p(Kind.HOLE, 0, 0, 24, Direction.Z_PLUS),
				p(Kind.RIM, 0, 0, 12, Direction.Z_PLUS), p(Kind.RIM, 0, 0, 12, Direction.Z_MINUS)));
		for (double x : new double[]{-8, 8})
		{
			for (double y : new double[]{-8, 8})
			{
				points.add(p(Kind.DIMPLE, x, y, 0, Direction.Z_MINUS));
				points.add(p(Kind.DIMPLE, x, y, 24, Direction.Z_PLUS));
			}
		}
		return points;
	}

	private static List<ConnectionPoint> tirePoints()
	{
		return List.of(p(Kind.TYRE, 0, 0, 12, Direction.Z_PLUS), p(Kind.TYRE, 0, 0, 12, Direction.Z_MINUS));
	}

	@Test
	@Timeout(120)
	void wheel_declaresExactlyItsDrawnPoints_andEachFits()
	{
		assertDrawnPointsFit(wheel(RES), wheel(128), wheelPoints(), "Wheel");
	}

	@Test
	@Timeout(120)
	void tire_declaresExactlyItsDrawnPoints_andEachFits()
	{
		assertDrawnPointsFit(tire(RES), tire(128), tirePoints(), "Tire");
	}

	private static void assertDrawnPointsFit(MadePart part, MadePart fine, List<ConnectionPoint> expected, String name)
	{
		assertEquals(name, part.name());
		assertEquals(new HashSet<>(expected), new HashSet<>(part.points()), name + ": the declared points");
		assertEquals(part.points().size(), new HashSet<>(part.points()).size(), name + ": no point twice");
		assertEquals(fine.points(), part.points(), "the points do not depend on the resolution");
		List<String> failures = new Probes(CSG).checkAll(part);
		assertTrue(failures.isEmpty(), String.join("\n", failures));
	}

	@Test
	@Timeout(300)
	void wheel_scanNearItsAxis_findsExactlyTheDeclaredPoints()
	{
		MadePart wheel = wheel(RES);
		Probes probes = new Probes(CSG);
		Set<ConnectionPoint> found = new HashSet<>(probes.scanPlanesNearAxis(wheel, List.of(Kind.HOLE, Kind.DIMPLE), 16, HEIGHTS));
		found.addAll(probes.scanPlanesNearAxis(wheel, WHEEL_KINDS, 8, HEIGHTS));
		assertScanFindsExactly(wheel.points(), found, "Wheel");
	}

	@Test
	@Timeout(300)
	void tire_scanNearItsAxis_findsExactlyTheDeclaredPoints()
	{
		MadePart tire = tire(RES);
		Probes probes = new Probes(CSG);
		Set<ConnectionPoint> found = new HashSet<>(probes.scanPlanesNearAxis(tire, List.of(Kind.HOLE, Kind.DIMPLE), 16, HEIGHTS));
		found.addAll(probes.scanPlanesNearAxis(tire, WHEEL_KINDS, 8, HEIGHTS));
		assertScanFindsExactly(tire.points(), found, "Tire");
	}

	@Test
	@Timeout(300)
	void wheelKinds_findNothingOnABarOrAPlate()
	{
		Probes probes = new Probes(CSG);
		assertScanFindsExactly(List.of(), probes.scanLattice(new BasicBricks(CSG, 1.0, RES).bar(1, 1, 1), WHEEL_KINDS), "bar 1x1x1");
		assertScanFindsExactly(List.of(), probes.scanLattice(new PlatesOld(CSG, 1.0, RES).squarePlatePart(), WHEEL_KINDS), "SquarePlate");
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
