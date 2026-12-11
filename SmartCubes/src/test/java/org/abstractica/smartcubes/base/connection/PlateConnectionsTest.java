package org.abstractica.smartcubes.base.connection;

import org.abstractica.javacsg.JavaCSG;
import org.abstractica.javacsg.JavaCSGFactory;
import org.abstractica.smartcubes.base.Features;
import org.abstractica.smartcubes.base.MadePart;
import org.abstractica.smartcubes.base.plates.BasePlates;
import org.abstractica.smartcubes.base.plates.PlatesOld;
import org.abstractica.smartcubes.base.plates.SimplePlates;
import org.abstractica.smartcubes.base.plates.Vector2i;
import org.abstractica.smartcubes.base.plates.instances.*;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.function.BiFunction;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * The plates declare their connection points (phase 7, the plate family): a pocket where a clicker's base sits
 * (cross: quarter turns; round: free) and a ball wherever a ball stands out to sit in a bar's dimple. Every
 * plate in use is checked: the catalogue's (PlatesOld), the 14 fixed-size instances (BasePlates), BasePlates'
 * own turn plate and SimplePlates' demo plate. Every declared point fits the shape, the counts follow the
 * plate's make-up, the points do not depend on the resolution, and the lattice scan (every 4 mm lattice point
 * in the bounding box, facing every way, every kind) finds exactly the declared points on a plate of each
 * construction, the corner plates' inner faces included.
 * <p>
 * The same checks run at {@code scale} 0.5: each plate's points must be the scale-1 points halved, and must fit
 * the half-size shape with probes made for that scale. SimplePlates is left out at 0.5: its plate sizes and
 * positions are millimetres, not scaled (only its pocket and balls, from Features, follow the scale), so its
 * points cannot scale with it; that is reported, not changed (no geometry change at scale 1 or otherwise).
 * <p>
 * Not covered: {@code PlatesOld.printPlateOfCorners()}, a print bed of 32 corner plates of which 16 are turned
 * 45° about z, declares no points (a 45° direction is not one of the six); each corner on it is a corner plate
 * checked here.
 */
class PlateConnectionsTest
{
	private static final JavaCSG CSG = JavaCSGFactory.createManifold();
	private static final int RES = 32;

	/** A named way to make a plate at a scale and resolution. */
	record Maker(String name, BiFunction<Double, Integer, MadePart> make, int pockets, int balls)
	{
		MadePart at(double scale, int res)
		{
			return make.apply(scale, res);
		}

		@Override
		public String toString()
		{
			return name;
		}
	}

	private static Maker old(String name, java.util.function.Function<PlatesOld, MadePart> f, int pockets, int balls)
	{
		return new Maker(name, (s, r) -> f.apply(new PlatesOld(CSG, s, r)), pockets, balls);
	}

	/** Every plate generator in use, as made by the catalogue (Generate) or the instances. */
	static List<Maker> plates()
	{
		List<Maker> m = new ArrayList<>();
		m.add(old("TurnPlate", PlatesOld::turnPlatePart, 1, 0));
		m.add(old("SquarePlate", PlatesOld::squarePlatePart, 4, 16));
		m.add(old("SinglePlate = simplePlate(1,1,false)", p -> p.simplePlatePart(1, 1, false, null), 1, 4));
		m.add(old("simplePlate(3,2,true, one removed)", p -> p.simplePlatePart(3, 2, true, Set.of(new Vector2i(1, 0))), 5, 12));
		m.add(old("LongPlate2", p -> p.longPlatePart(2, false), 2, 8));
		m.add(old("LongPlate2_el", p -> p.longPlatePart(2, true), 2, 8));
		m.add(old("LongPlate3_el", p -> p.longPlatePart(3, true), 3, 12));
		m.add(old("LongPlate4_el", p -> p.longPlatePart(4, true), 4, 16));
		m.add(old("SideCornerPlate2x2 = sidePlate(0,1,0,1)", p -> p.sidePlatePart(0, 1, 0, 1), 3, 12));
		m.add(old("sidePlate(1,1,1,1)", p -> p.sidePlatePart(1, 1, 1, 1), 5, 20));
		m.add(old("InsideCornerPlate1x1", p -> p.insideCornerPart(1, 1), 2, 8));
		m.add(old("insideCorner(2,1)", p -> p.insideCornerPart(2, 1), 3, 12));
		m.add(old("OutsideCornerPlate2x2", p -> p.outsideCornerPart(2, 2), 4, 16));
		m.add(new Maker("BasePlates.turnPlate", (s, r) -> new BasePlates(CSG, s, r).turnPlatePart(), 1, 0));
		int[][] sizes = {{1, 1}, {2, 1}, {3, 1}, {4, 1}, {5, 1}, {6, 1}, {7, 1}, {8, 1}, {9, 1}, {10, 1}, {2, 2}, {3, 2}, {3, 3}};
		List<Object> instances = List.of(new Plate1x1(), new Plate2x1(), new Plate3x1(), new Plate4x1(), new Plate5x1(),
				new Plate6x1(), new Plate7x1(), new Plate8x1(), new Plate9x1(), new Plate10x1(), new Plate2x2(),
				new Plate3x2(), new Plate3x3());
		for (int i = 0; i < sizes.length; i++)
		{
			int x = sizes[i][0], y = sizes[i][1];
			Object o = instances.get(i);
			m.add(new Maker(o.getClass().getSimpleName(), (s, r) -> instance(o, s, r), x * y, (x + 1) * (y + 1)));
		}
		m.add(new Maker("Plate3x3_4Holes", (s, r) -> new Plate3x3_4Holes().madePart(CSG, s, r), 4, 16));
		return m;
	}

	private static MadePart instance(Object o, double s, int r)
	{
		return switch (o)
		{
			case Plate1x1 p -> p.madePart(CSG, s, r);
			case Plate2x1 p -> p.madePart(CSG, s, r);
			case Plate3x1 p -> p.madePart(CSG, s, r);
			case Plate4x1 p -> p.madePart(CSG, s, r);
			case Plate5x1 p -> p.madePart(CSG, s, r);
			case Plate6x1 p -> p.madePart(CSG, s, r);
			case Plate7x1 p -> p.madePart(CSG, s, r);
			case Plate8x1 p -> p.madePart(CSG, s, r);
			case Plate9x1 p -> p.madePart(CSG, s, r);
			case Plate10x1 p -> p.madePart(CSG, s, r);
			case Plate2x2 p -> p.madePart(CSG, s, r);
			case Plate3x2 p -> p.madePart(CSG, s, r);
			case Plate3x3 p -> p.madePart(CSG, s, r);
			default -> throw new IllegalArgumentException(o.toString());
		};
	}

	/** One plate of each construction (and both pocket shapes, and both corner plates), for the lattice scan. */
	static Stream<Arguments> scanned()
	{
		Set<String> names = Set.of("TurnPlate", "SquarePlate", "simplePlate(3,2,true, one removed)", "LongPlate2_el",
				"SideCornerPlate2x2 = sidePlate(0,1,0,1)", "InsideCornerPlate1x1", "OutsideCornerPlate2x2", "Plate2x1",
				"Plate3x3_4Holes");
		return plates().stream().filter(m -> names.contains(m.name())).map(Arguments::of);
	}

	static Stream<Arguments> allPlates()
	{
		return plates().stream().map(Arguments::of);
	}

	@ParameterizedTest(name = "{0}")
	@MethodSource("allPlates")
	@Timeout(120)
	void plate_everyDeclaredPoint_fitsTheShape_andIsCountedByMakeUp(Maker maker)
	{
		MadePart plate = maker.at(1.0, RES);
		assertEquals(maker.at(1.0, 128).points(), plate.points(), "the points do not depend on the resolution");
		assertCounts(maker, plate);
		List<String> failures = new Probes(CSG).checkAll(plate);
		assertTrue(failures.isEmpty(), String.join("\n", failures));
	}

	@ParameterizedTest(name = "{0}")
	@MethodSource("allPlates")
	@Timeout(120)
	void plate_atHalfScale_pointsAreHalved_andFitTheHalfSizeShape(Maker maker)
	{
		MadePart full = maker.at(1.0, RES);
		MadePart half = maker.at(0.5, RES);
		List<ConnectionPoint> halved = new ArrayList<>();
		for (ConnectionPoint p : full.points())
		{
			halved.add(new ConnectionPoint(p.kind(), p.x() / 2, p.y() / 2, p.z() / 2, p.direction(), p.turn()));
		}
		assertEquals(halved, half.points(), "the points scale with the shape");
		List<String> failures = new Probes(CSG, 0.5).checkAll(half);
		assertTrue(failures.isEmpty(), String.join("\n", failures));
	}

	@ParameterizedTest(name = "{0}")
	@MethodSource("scanned")
	@Timeout(300)
	void plate_latticeScan_findsExactlyTheDeclaredPoints(Maker maker)
	{
		assertScanFindsExactlyTheDeclared(maker.at(1.0, RES), new Probes(CSG));
	}

	@Test
	@Timeout(300)
	void plate_latticeScanAtHalfScale_findsExactlyTheDeclaredPoints()
	{
		for (Maker m : plates())
		{
			if (m.name().equals("SquarePlate") || m.name().equals("InsideCornerPlate1x1") || m.name().equals("TurnPlate"))
			{
				assertScanFindsExactlyTheDeclared(m.at(0.5, RES), new Probes(CSG, 0.5));
			}
		}
	}

	@Test
	void turnPlate_hasOneRoundPocket_andNoBalls()
	{
		assertEquals(List.of(new ConnectionPoint(Kind.ROUND_POCKET, 0, 0, 4, Direction.Z_PLUS, Turn.FREE)),
				new PlatesOld(CSG, 1.0, 128).turnPlatePart().points());
	}

	@Test
	void squarePlate_crossPocketsBelow_ballsAbove()
	{
		MadePart p = new PlatesOld(CSG, 1.0, 128).squarePlatePart();
		for (ConnectionPoint c : p.points())
		{
			if (c.kind() == Kind.CROSS_POCKET)
			{
				assertEquals(new ConnectionPoint(Kind.CROSS_POCKET, c.x(), c.y(), 0, Direction.Z_MINUS, Turn.QUARTER), c);
				assertTrue(Set.of(12.0, 44.0).contains(c.x()) && Set.of(12.0, 44.0).contains(c.y()), c.toString());
			}
			else
			{
				assertEquals(new ConnectionPoint(Kind.BALL, c.x(), c.y(), 4, Direction.Z_PLUS, Turn.FREE), c);
			}
		}
	}

	@Test
	@Timeout(120)
	void simplePlatesDemo_declaresItsPocketsAndBalls_andTheyFit()
	{
		Set<Vector2i> filled = new LinkedHashSet<>();
		for (int x = 0; x < 5; x++)
		{
			filled.add(new Vector2i(x, 0));
		}
		for (int y = 1; y < 3; y++)
		{
			filled.add(new Vector2i(2, y));
		}
		Set<Vector2i> holes = new LinkedHashSet<>(List.of(new Vector2i(0, 0), new Vector2i(2, 0), new Vector2i(4, 0), new Vector2i(2, 2)));
		MadePart plate = new SimplePlates(CSG, new Features(CSG, 1, RES)).plate(filled, holes);
		long pockets = plate.points().stream().filter(p -> p.kind() == Kind.CROSS_POCKET).count();
		long balls = plate.points().stream().filter(p -> p.kind() == Kind.BALL).count();
		assertEquals(4, pockets);
		assertEquals(16, balls, "a ball at each of the 16 distinct corners of the 7 filled cells");
		List<String> failures = new Probes(CSG).checkAll(plate);
		assertTrue(failures.isEmpty(), String.join("\n", failures));
		assertScanFindsExactlyTheDeclared(plate, new Probes(CSG));
	}

	private static void assertCounts(Maker maker, MadePart plate)
	{
		long pockets = plate.points().stream().filter(p -> p.kind() == Kind.CROSS_POCKET || p.kind() == Kind.ROUND_POCKET).count();
		long balls = plate.points().stream().filter(p -> p.kind() == Kind.BALL).count();
		assertEquals(maker.pockets(), pockets, maker + " pockets");
		assertEquals(maker.balls(), balls, maker + " balls");
		assertEquals(pockets + balls, plate.points().size(), maker + ": only pockets and balls");
		assertEquals(plate.points().size(), new HashSet<>(plate.points()).size(), maker + ": no point twice");
		for (ConnectionPoint p : plate.points())
		{
			assertTrue(p.onLattice(Probes.LATTICE), maker + ": off the 4 mm lattice: " + p);
			assertEquals(p.kind() == Kind.CROSS_POCKET ? Turn.QUARTER : Turn.FREE, p.turn(), maker + ": turn of " + p);
		}
	}

	private static void assertScanFindsExactlyTheDeclared(MadePart plate, Probes probes)
	{
		Set<ConnectionPoint> found = probes.scanLattice(plate, List.of(Kind.values()));
		Set<ConnectionPoint> declared = new HashSet<>(plate.points());
		Set<ConnectionPoint> undeclared = new HashSet<>(found);
		undeclared.removeAll(declared);
		Set<ConnectionPoint> notFound = new HashSet<>(declared);
		notFound.removeAll(found);
		assertTrue(undeclared.isEmpty() && notFound.isEmpty(),
				plate.name() + ": found but not declared: " + undeclared + "\ndeclared but not found: " + notFound);
	}
}
