package org.abstractica.smartcubes.base.connection;

import org.abstractica.javacsg.JavaCSG;
import org.abstractica.javacsg.JavaCSGFactory;
import org.abstractica.smartcubes.base.MadePart;
import org.abstractica.smartcubes.base.bricks.BasicBricks;
import org.junit.jupiter.api.Timeout;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.stream.IntStream;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * The bars declare their connection points (phase 7, first step): every point fits the shape, the lattice
 * scan finds no hole or dimple left undeclared, and the counts follow the bar's size. The probes run on
 * shapes made at a coarse resolution (32 segments to a circle; the probes keep at least 0.2 mm clear of every
 * surface), after checking that the points are the same as at the printed resolution (128): they do not
 * depend on it. The catalogue's bars (1 to 12 by 1 by 1) are all probed; the scan, which probes every 4 mm
 * lattice point of every face, runs on smaller bars that still take every loop of the bar code (more than
 * one cell along each axis).
 */
class BarConnectionsTest
{
	private static final JavaCSG CSG = JavaCSGFactory.createManifold();
	private static final Probes PROBES = new Probes(CSG);

	static IntStream catalogueLengths()
	{
		return IntStream.rangeClosed(1, 12);
	}

	static Stream<Arguments> scannedSizes()
	{
		return Stream.of(Arguments.of(1, 1, 1), Arguments.of(3, 1, 1), Arguments.of(2, 2, 1), Arguments.of(1, 2, 3));
	}

	@ParameterizedTest(name = "Cube{0}x1x1")
	@MethodSource("catalogueLengths")
	@Timeout(120)
	void bar_everyDeclaredPoint_fitsTheShape(int n)
	{
		MadePart bar = new BasicBricks(CSG, 1.0, 32).bar(n, 1, 1);
		assertEquals(new BasicBricks(CSG, 1.0, 128).bar(n, 1, 1).points(), bar.points(),
				"the points do not depend on the resolution");
		List<String> failures = PROBES.checkAll(bar);
		assertTrue(failures.isEmpty(), String.join("\n", failures));
	}

	@ParameterizedTest(name = "Cube{0}x1x1")
	@MethodSource("catalogueLengths")
	void bar_points_areOnTheLatticeAndCountedBySize(int n)
	{
		assertPointsFollowSize(new BasicBricks(CSG, 1.0, 128).bar(n, 1, 1), n, 1, 1);
	}

	@ParameterizedTest(name = "Cube{0}x{1}x{2}")
	@MethodSource("scannedSizes")
	@Timeout(300)
	void bar_latticeScan_findsExactlyTheDeclaredHolesAndDimples(int x, int y, int z)
	{
		MadePart bar = new BasicBricks(CSG, 1.0, 32).bar(x, y, z);
		assertPointsFollowSize(bar, x, y, z);
		Set<ConnectionPoint> found = PROBES.scan(bar, List.of(Kind.HOLE, Kind.DIMPLE));
		Set<ConnectionPoint> declared = new HashSet<>(bar.points());
		Set<ConnectionPoint> undeclared = new HashSet<>(found);
		undeclared.removeAll(declared);
		Set<ConnectionPoint> notFound = new HashSet<>(declared);
		notFound.removeAll(found);
		assertTrue(undeclared.isEmpty() && notFound.isEmpty(),
				"found but not declared: " + undeclared + "\ndeclared but not found: " + notFound);
	}

	/**
	 * At {@code scale} 0.5 (PLAN.md, phase 7: any dimension that ignores the grid size must show up): the points are
	 * the scale-1 points halved, they fit the half-size shape with probes made for that scale, and the scan on the
	 * 2 mm lattice finds exactly them.
	 */
	@ParameterizedTest(name = "Cube{0}x{1}x{2}")
	@MethodSource("halfScaleSizes")
	@Timeout(120)
	void bar_atHalfScale_pointsAreHalved_fit_andAreFoundByTheScan(int x, int y, int z)
	{
		MadePart full = new BasicBricks(CSG, 1.0, 32).bar(x, y, z);
		MadePart half = new BasicBricks(CSG, 0.5, 32).bar(x, y, z);
		assertEquals(halved(full.points()), half.points(), "the points scale with the shape");
		Probes probes = new Probes(CSG, 0.5);
		List<String> failures = probes.checkAll(half);
		assertTrue(failures.isEmpty(), String.join("\n", failures));
		assertEquals(new HashSet<>(half.points()), probes.scan(half, List.of(Kind.HOLE, Kind.DIMPLE)));
	}

	static Stream<Arguments> halfScaleSizes()
	{
		return Stream.of(Arguments.of(2, 1, 1), Arguments.of(1, 2, 3));
	}

	static List<ConnectionPoint> halved(List<ConnectionPoint> points)
	{
		List<ConnectionPoint> h = new java.util.ArrayList<>();
		for (ConnectionPoint p : points)
		{
			h.add(new ConnectionPoint(p.kind(), p.x() / 2, p.y() / 2, p.z() / 2, p.direction(), p.turn()));
		}
		return h;
	}

	/** Holes: two openings per cell row along each axis; dimples: (a+1)(b+1) on each face of a by b cells. */
	private static void assertPointsFollowSize(MadePart bar, int x, int y, int z)
	{
		long holes = bar.points().stream().filter(p -> p.kind() == Kind.HOLE).count();
		long dimples = bar.points().stream().filter(p -> p.kind() == Kind.DIMPLE).count();
		assertEquals(2L * (y * z + x * z + x * y), holes, bar.name() + " holes");
		assertEquals(2L * ((x + 1) * (z + 1) + (y + 1) * (z + 1) + (x + 1) * (y + 1)), dimples, bar.name() + " dimples");
		assertEquals(holes + dimples, bar.points().size(), bar.name() + ": only holes and dimples");
		assertEquals(bar.points().size(), new HashSet<>(bar.points()).size(), bar.name() + ": no point twice");
		for (ConnectionPoint p : bar.points())
		{
			assertTrue(p.onLattice(Probes.LATTICE), bar.name() + ": off the 4 mm lattice: " + p);
		}
	}
}
