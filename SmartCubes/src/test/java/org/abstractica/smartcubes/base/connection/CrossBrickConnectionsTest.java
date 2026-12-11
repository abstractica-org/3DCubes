package org.abstractica.smartcubes.base.connection;

import org.abstractica.javacsg.JavaCSG;
import org.abstractica.javacsg.JavaCSGFactory;
import org.abstractica.smartcubes.base.MadePart;
import org.abstractica.smartcubes.base.bricks.CrossBricks;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.stream.IntStream;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * The diagonal braces declare their connection points (phase 7, the brace family). A brace of length L, width w
 * and height h is a w by h bar swept diagonally across L cells: its top and bottom faces are a strip of cells
 * (a, b) with |a − b| ≤ w − 1 for holes and |a − b| ≤ w for grid corners, and its four end faces (front and left
 * at the start, back and right at the end) are each a w by h bar end. The two 45° faces carry no feature.
 * <p>
 * The expected points here are written from that description, not from the brace code: every declared point
 * must be one of them, and every one of them declared. Each point is probed against the shape, the points do
 * not depend on the resolution, they halve at {@code scale} 0.5 and fit there, and the lattice scan (every 4 mm
 * lattice point in the bounding box, facing each of the six ways, every kind) finds exactly them, so a blind
 * inner end of an end-face hole is not taken for an opening. The scan's limit: a feature on a 45° face, or with
 * its point off the lattice, is invisible to it; the brace code cuts none. The scan leaves out the clicker tip:
 * inside a cell, where three crossing holes and the centre sphere leave little wall, the tip's probe (a solid
 * core with room around it) fits at points that are no tip (found by run 10). A brace is a solid block with
 * cut-outs, so nothing can stick out of it; every other kind, protruding ones included, is scanned.
 */
class CrossBrickConnectionsTest
{
	private static final JavaCSG CSG = JavaCSGFactory.createManifold();
	private static final int RES = 32;

	static IntStream catalogueLengths()
	{
		return IntStream.rangeClosed(2, 12);
	}

	/** Small braces that still take every loop of the brace code (more than one cell of width and height). */
	static Stream<Arguments> scannedSizes()
	{
		return Stream.of(Arguments.of(2, 1, 1), Arguments.of(2, 2, 2));
	}

	@ParameterizedTest(name = "CrossBrick{0}x1x1")
	@MethodSource("catalogueLengths")
	@Timeout(120)
	void crossBrick_everyDeclaredPoint_fitsTheShape_andIsWhereTheGridSays(int n)
	{
		MadePart brace = new CrossBricks(CSG, 1.0, RES).crossBrickPart(n, 1, 1);
		assertEquals(new CrossBricks(CSG, 1.0, 128).crossBrickPart(n, 1, 1).points(), brace.points(),
				"the points do not depend on the resolution");
		assertPointsAreTheExpected(brace, n, 1, 1);
		List<String> failures = new Probes(CSG).checkAll(brace);
		assertTrue(failures.isEmpty(), String.join("\n", failures));
	}

	@ParameterizedTest(name = "CrossBrick{0}x{1}x{2}")
	@MethodSource("scannedSizes")
	@Timeout(600)
	void crossBrick_latticeScan_findsExactlyTheDeclaredPoints(int l, int w, int h)
	{
		MadePart brace = new CrossBricks(CSG, 1.0, RES).crossBrickPart(l, w, h);
		assertPointsAreTheExpected(brace, l, w, h);
		List<String> failures = new Probes(CSG).checkAll(brace);
		assertTrue(failures.isEmpty(), String.join("\n", failures));
		assertScanFindsExactlyTheDeclared(brace, new Probes(CSG));
	}

	@ParameterizedTest(name = "CrossBrick{0}x{1}x{2}")
	@MethodSource("halfScaleSizes")
	@Timeout(300)
	void crossBrick_atHalfScale_pointsAreHalved_fit_andAreFoundByTheScan(int l, int w, int h)
	{
		MadePart full = new CrossBricks(CSG, 1.0, RES).crossBrickPart(l, w, h);
		MadePart half = new CrossBricks(CSG, 0.5, RES).crossBrickPart(l, w, h);
		assertEquals(BarConnectionsTest.halved(full.points()), half.points(), "the points scale with the shape");
		Probes probes = new Probes(CSG, 0.5);
		List<String> failures = probes.checkAll(half);
		assertTrue(failures.isEmpty(), String.join("\n", failures));
		if (w == 1)
		{
			assertScanFindsExactlyTheDeclared(half, probes); // the scan of a wider brace takes over a minute
		}
	}

	static Stream<Arguments> halfScaleSizes()
	{
		return Stream.of(Arguments.of(2, 1, 1), Arguments.of(3, 2, 1));
	}

	/** The blind inner end of an end-face hole is rejected as an opening, while the outer end fits. */
	@Test
	@Timeout(120)
	void crossBrick_blindInnerEndOfAnEndFaceHole_isNoOpening()
	{
		MadePart brace = new CrossBricks(CSG, 1.0, RES).crossBrickPart(3, 2, 1);
		Probes probes = new Probes(CSG);
		// the right face is at x = 32 + 40; its hole at y = 32 + 28 runs in to x = 32
		assertNull(probes.check(brace.shape(), new ConnectionPoint(Kind.HOLE, 72, 60, 12, Direction.X_PLUS, Turn.FREE)));
		assertNotNull(probes.check(brace.shape(), new ConnectionPoint(Kind.HOLE, 32, 60, 12, Direction.X_MINUS, Turn.FREE)));
	}

	/** The points the grid description gives, at scale 1. */
	static Set<ConnectionPoint> expected(int l, int w, int h)
	{
		Set<ConnectionPoint> e = new HashSet<>();
		double top = 16 * h + 8;
		double side = 16 * w + 8;           // a bar's width across
		double end = 16 * (l - 1);          // how far the far end is moved along x and y
		int cells = l + w - 1;              // cells along each axis of the top face's bounding square
		for (int a = 0; a < cells; a++)
		{
			for (int b = 0; b < cells; b++)
			{
				if (Math.abs(a - b) <= w - 1)
				{
					e.add(new ConnectionPoint(Kind.HOLE, 12 + 16 * a, 12 + 16 * b, 0, Direction.Z_MINUS, Turn.FREE));
					e.add(new ConnectionPoint(Kind.HOLE, 12 + 16 * a, 12 + 16 * b, top, Direction.Z_PLUS, Turn.FREE));
				}
			}
		}
		for (int a = 0; a <= cells; a++)
		{
			for (int b = 0; b <= cells; b++)
			{
				if (Math.abs(a - b) <= w)
				{
					e.add(new ConnectionPoint(Kind.DIMPLE, 4 + 16 * a, 4 + 16 * b, 0, Direction.Z_MINUS, Turn.FREE));
					e.add(new ConnectionPoint(Kind.DIMPLE, 4 + 16 * a, 4 + 16 * b, top, Direction.Z_PLUS, Turn.FREE));
				}
			}
		}
		for (int i = 0; i <= h; i++)
		{
			for (int j = 0; j <= w; j++)
			{
				double u = 16 * j, z = 16 * i;
				boolean cell = i < h && j < w;
				for (Kind k : cell ? List.of(Kind.HOLE, Kind.DIMPLE) : List.of(Kind.DIMPLE))
				{
					double o = k == Kind.HOLE ? 12 : 4;
					e.add(new ConnectionPoint(k, o + u, 0, o + z, Direction.Y_MINUS, Turn.FREE));
					e.add(new ConnectionPoint(k, 0, o + u, o + z, Direction.X_MINUS, Turn.FREE));
					e.add(new ConnectionPoint(k, end + o + u, end + side, o + z, Direction.Y_PLUS, Turn.FREE));
					e.add(new ConnectionPoint(k, end + side, end + o + u, o + z, Direction.X_PLUS, Turn.FREE));
				}
			}
		}
		return e;
	}

	private static void assertPointsAreTheExpected(MadePart brace, int l, int w, int h)
	{
		assertEquals(brace.points().size(), new HashSet<>(brace.points()).size(), brace.name() + ": no point twice");
		for (ConnectionPoint p : brace.points())
		{
			assertTrue(p.onLattice(Probes.LATTICE), brace.name() + ": off the 4 mm lattice: " + p);
		}
		Set<ConnectionPoint> exp = expected(l, w, h);
		Set<ConnectionPoint> got = new HashSet<>(brace.points());
		Set<ConnectionPoint> extra = new HashSet<>(got);
		extra.removeAll(exp);
		Set<ConnectionPoint> missing = new HashSet<>(exp);
		missing.removeAll(got);
		assertTrue(extra.isEmpty() && missing.isEmpty(),
				brace.name() + ": declared but not expected: " + extra + "\nexpected but not declared: " + missing);
	}

	private static void assertScanFindsExactlyTheDeclared(MadePart part, Probes probes)
	{
		List<Kind> kinds = new ArrayList<>(List.of(Kind.values()));
		kinds.remove(Kind.CLICKER_TIP);
		Set<ConnectionPoint> found = probes.scanLattice(part, kinds);
		Set<ConnectionPoint> declared = new HashSet<>(part.points());
		Set<ConnectionPoint> undeclared = new HashSet<>(found);
		undeclared.removeAll(declared);
		Set<ConnectionPoint> notFound = new HashSet<>(declared);
		notFound.removeAll(found);
		assertTrue(undeclared.isEmpty() && notFound.isEmpty(),
				part.name() + ": found but not declared: " + undeclared + "\ndeclared but not found: " + notFound);
	}
}
