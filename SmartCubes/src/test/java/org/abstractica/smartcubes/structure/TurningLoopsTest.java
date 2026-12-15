package org.abstractica.smartcubes.structure;

import org.abstractica.javacsg.JavaCSG;
import org.abstractica.javacsg.JavaCSGFactory;
import org.abstractica.smartcubes.base.bricks.BasicBricks;
import org.abstractica.smartcubes.base.connection.Direction;
import org.abstractica.smartcubes.structure.JointRule.Axis;
import org.abstractica.smartcubes.structure.TurningLoops.Hinge;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Loops of turning joints: which lock and which move (PLAN.md, phase 8). The first half gives {@link TurningLoops} bare
 * axes of mechanisms whose answer is known from geometry; the second builds loops from real parts and asks
 * {@link Structure#check}.
 */
class TurningLoopsTest
{
	private static final int X = 0, Y = 1, Z = 2;

	/** One closed loop: hinge i joins body i to body i + 1, the last back to body 0. Whether each hinge turns. */
	private static List<Boolean> ring(Axis... axes)
	{
		int n = axes.length;
		List<Hinge> hinges = new ArrayList<>();
		for (int i = 0; i < n; i++)
		{
			hinges.add(new Hinge(axes[i], Set.of(i, (i + 1) % n)));
		}
		TurningLoops loops = new TurningLoops(hinges);
		List<Boolean> turns = new ArrayList<>();
		for (int i = 0; i < n; i++)
		{
			turns.add(loops.canTurn(i, (i + 1) % n));
		}
		return turns;
	}

	private static List<Boolean> all(int n, boolean turns)
	{
		return java.util.Collections.nCopies(n, turns);
	}

	private static Axis z(double x, double y)
	{
		return new Axis(Z, x, y);
	}

	@Test
	void aTriangleLocks()
	{
		assertEquals(all(3, false), ring(z(0, 0), z(32, 0), z(0, 48)));
	}

	/** To first order the middle hinge can move sideways; really it cannot. */
	@Test
	void threeHingesInALineLock()
	{
		assertEquals(all(3, false), ring(z(0, 0), z(32, 0), z(64, 0)));
	}

	/** Crank (0,0)–(2,0) and coupler (2,0)–(6,0) in line: the rocker stands still to first order, yet it swings back. */
	@Test
	void aCrankAtItsDeadPointTurns()
	{
		assertEquals(all(4, true), ring(z(0, 0), z(2, 0), z(6, 0), z(6, 3)));
	}

	/** The longer the rocker against the crank, the less it moves near the dead point: still it turns (by about 11 degrees here). */
	@Test
	void aShortCrankAtItsDeadPointTurnsALongRocker()
	{
		assertEquals(all(4, true), ring(z(0, 0), z(1, 0), z(5, 0), z(5, 10)));
		assertEquals(all(4, true), ring(z(0, 0), z(2, 0), z(10, 0), z(10, 26)));
	}

	/**
	 * Every four-sided loop through four different points of a 3 by 3 grid, and a line of 5. A four-bar loop moves, every
	 * joint of it, unless it is stretched out straight: its longest side as long as the other three together.
	 */
	@Test
	void everyFourBarOnASmallGridMovesUnlessStretchedStraight()
	{
		List<int[]> grid = new ArrayList<>(), line = new ArrayList<>();
		for (int i = 0; i < 9; i++)
		{
			grid.add(new int[] {i % 3, i / 3});
		}
		for (int i = 0; i < 5; i++)
		{
			line.add(new int[] {i, 0});
		}
		int locked = fourBars(grid) + fourBars(line);
		assertTrue(locked > 0, "no stretched loop among them");
	}

	private static int fourBars(List<int[]> points)
	{
		int locked = 0;
		for (int[] a : points)
		{
			for (int[] b : points)
			{
				for (int[] c : points)
				{
					for (int[] d : points)
					{
						if (a == b || a == c || a == d || b == c || b == d || c == d)
						{
							continue;
						}
						double[] side = {apart(a, b), apart(b, c), apart(c, d), apart(d, a)};
						double longest = 0, sum = 0;
						for (double s : side)
						{
							longest = Math.max(longest, s);
							sum += s;
						}
						boolean moves = 2 * longest < sum - 1e-9;
						assertEquals(all(4, moves), ring(z(a[0], a[1]), z(b[0], b[1]), z(c[0], c[1]), z(d[0], d[1])),
								() -> java.util.Arrays.deepToString(new int[][] {a, b, c, d}));
						locked += moves ? 0 : 1;
					}
				}
			}
		}
		return locked;
	}

	private static double apart(int[] a, int[] b)
	{
		return Math.hypot(a[0] - b[0], a[1] - b[1]);
	}

	/** Three axes crossing in one point, along x, y and z: a ball-like corner, and rigid. */
	@Test
	void threeAxesThroughOnePointLock()
	{
		assertEquals(all(3, false), ring(new Axis(X, 0, 0), new Axis(Y, 0, 0), new Axis(Z, 0, 0)));
	}

	/** Sarrus' linkage: three parallel hinges, then three parallel ones across them; six hinges in space that move. */
	@Test
	void sarrusLinkageTurns()
	{
		// axis along x: (y, z); along y: (z, x)
		assertEquals(all(6, true), ring(new Axis(X, 0, 0), new Axis(X, 3, 2), new Axis(X, 0, 4),
				new Axis(Y, 4, 0), new Axis(Y, 2, 3), new Axis(Y, 0, 0)));
	}

	/** A loop in space of four hinges, two along z and two along x, locks. */
	@Test
	void twoPairsOfCrossedHingesLock()
	{
		assertEquals(all(4, false), ring(z(0, 0), z(3, 1), new Axis(X, 5, 2), new Axis(X, 1, 6)));
	}

	/** A moving four-bar with a locked triangle on one of its sides, and a loose arm: only the triangle is locked. */
	@Test
	void aLockedLoopDoesNotLockItsNeighbours()
	{
		TurningLoops loops = new TurningLoops(List.of(new Hinge(z(0, 0), Set.of(0, 1)), new Hinge(z(0, 2), Set.of(1, 2)),
				new Hinge(z(4, 2), Set.of(2, 3)), new Hinge(z(4, 0), Set.of(3, 0)),
				new Hinge(z(1, -1), Set.of(0, 4)), new Hinge(z(2, -3), Set.of(4, 5)), new Hinge(z(3, -1), Set.of(5, 0)),
				new Hinge(new Axis(X, 7, 7), Set.of(2, 6))));
		for (int[] turning : new int[][] {{0, 1}, {1, 2}, {2, 3}, {3, 0}, {2, 6}})
		{
			assertTrue(loops.canTurn(turning[0], turning[1]), turning[0] + " " + turning[1]);
		}
		for (int[] still : new int[][] {{0, 4}, {4, 5}, {5, 0}})
		{
			assertTrue(!loops.canTurn(still[0], still[1]), still[0] + " " + still[1]);
		}
	}

	/**
	 * Two dead points in a row, all bars short: crank 1 drives a rocker that drives a second rocker, each from its dead point.
	 * The crank must turn far for the second rocker to move at all: at 0.35 rad of the crank it has turned 0.0011.
	 */
	@Test
	void twoDeadPointsInARowTurn()
	{
		TurningLoops loops = new TurningLoops(List.of(new Hinge(z(0, 0), Set.of(0, 1)), new Hinge(z(1, 0), Set.of(1, 2)),
				new Hinge(z(3, 0), Set.of(2, 3)), new Hinge(z(3, 3), Set.of(3, 0)), new Hinge(z(3, 0), Set.of(3, 4)),
				new Hinge(z(3, -2), Set.of(4, 5)), new Hinge(z(6, -2), Set.of(5, 0))));
		for (int[] pair : new int[][] {{0, 1}, {1, 2}, {2, 3}, {3, 0}, {3, 4}, {4, 5}, {5, 0}})
		{
			assertTrue(loops.canTurn(pair[0], pair[1]), pair[0] + " " + pair[1]);
		}
	}

	/**
	 * Two dead points in a row, at random sizes up to 8 cells. Crank and coupler lie in one line, folded back or not; the rocker,
	 * square to them, drives a second coupler in line with it and a second rocker square to that. All of them move: each dead point
	 * gives way to one side. With a link and a ground pin in one line with the rocker added, the rocker is held, and so is all the rest.
	 */
	@Test
	void twoDeadPointsInARow_atManySizes_turn_andLockWhenTheRockerIsHeld()
	{
		java.util.Random random = new java.util.Random(5);
		int max = 8, tried = 0;
		while (tried < 400)
		{
			int crank = 1 + random.nextInt(max), coupler = 1 + random.nextInt(max), rocker = 2 + random.nextInt(max - 1);
			int pin = 1 + random.nextInt(rocker), coupler2 = 1 + random.nextInt(max), rocker2 = 1 + random.nextInt(max);
			int held = 1 + random.nextInt(rocker), link = 1 + random.nextInt(max), way = random.nextBoolean() ? 1 : -1;
			int x = way * crank + coupler, pivot = -rocker, end = pivot + pin - coupler2;
			if (x == 0 || end == pivot || x + rocker2 == 0)
			{
				continue; // two ground pins in one place
			}
			tried++;
			List<Hinge> hinges = new ArrayList<>(List.of(new Hinge(z(0, 0), Set.of(0, 1)), new Hinge(z(way * crank, 0), Set.of(1, 2)),
					new Hinge(z(x, 0), Set.of(2, 3)), new Hinge(z(x, pivot), Set.of(3, 0)), new Hinge(z(x, pivot + pin), Set.of(3, 4)),
					new Hinge(z(x, end), Set.of(4, 5)), new Hinge(z(x + rocker2, end), Set.of(5, 0))));
			if (pin == rocker) // both couplers on one pin
			{
				hinges.remove(4);
				hinges.set(2, new Hinge(z(x, 0), Set.of(2, 3, 4)));
			}
			int[][] pairs = {{0, 1}, {1, 2}, {2, 3}, {3, 0}, {3, 4}, {4, 5}, {5, 0}};
			String which = "crank " + way * crank + ", coupler " + coupler + ", rocker " + rocker + ", pin " + pin + ", coupler " + coupler2
					+ ", rocker " + rocker2;
			TurningLoops free = new TurningLoops(hinges);
			for (int[] pair : pairs)
			{
				assertTrue(free.canTurn(pair[0], pair[1]), pair[0] + " " + pair[1] + ": " + which);
			}
			if (tried % 4 == 0)
			{
				hinges.add(new Hinge(z(x, pivot + held), Set.of(3, 6)));
				hinges.add(new Hinge(z(x, pivot + held + link), Set.of(6, 0)));
				TurningLoops locked = new TurningLoops(hinges);
				for (int[] pair : pairs)
				{
					assertTrue(!locked.canTurn(pair[0], pair[1]), pair[0] + " " + pair[1] + " held at " + held + " by " + link + ": " + which);
				}
			}
		}
	}

	/**
	 * Two locked loops that lean on each other. The rocker (body 3) is held by a link and a post in one line with it; so crank and
	 * coupler, in one line too, are held as well. The crank may seem to turn: it needs the rocker to give only very little.
	 */
	@Test
	void aCrankAtItsDeadPointLocksWhenItsRockerIsLocked()
	{
		for (int crank = 1; crank <= 3; crank++)
		{
			for (int coupler = 2; coupler <= 7; coupler++)
			{
				for (int rocker : new int[] {2, 5, 8})
				{
					for (int link : new int[] {1, 4})
					{
						int x = crank + coupler;
						TurningLoops loops = new TurningLoops(List.of(new Hinge(z(0, 0), Set.of(0, 1)), new Hinge(z(crank, 0), Set.of(1, 2)),
								new Hinge(z(x, 0), Set.of(2, 3)), new Hinge(z(x, rocker), Set.of(3, 0)),
								new Hinge(z(x, rocker + link), Set.of(3, 4)), new Hinge(z(x, rocker + 2 * link), Set.of(4, 0))));
						for (int[] pair : new int[][] {{0, 1}, {1, 2}, {2, 3}, {3, 0}, {3, 4}, {4, 0}})
						{
							assertTrue(!loops.canTurn(pair[0], pair[1]),
									pair[0] + " " + pair[1] + " with crank " + crank + ", coupler " + coupler + ", rocker " + rocker + ", link " + link);
						}
					}
				}
			}
		}
	}

	/** A third crank beside a parallelogram's two: as long as they are it moves, else the whole locks. */
	@Test
	void aThirdCrankLocksAParallelogramUnlessItIsParallel()
	{
		for (int length : new int[] {2, 3})
		{
			TurningLoops loops = new TurningLoops(List.of(new Hinge(z(0, 0), Set.of(0, 1)), new Hinge(z(0, 2), Set.of(1, 2)),
					new Hinge(z(4, 0), Set.of(0, 3)), new Hinge(z(4, 2), Set.of(3, 2)),
					new Hinge(z(2, 0), Set.of(0, 4)), new Hinge(z(2, length), Set.of(4, 2))));
			for (int crank : new int[] {1, 3, 4})
			{
				assertEquals(length == 2, loops.canTurn(0, crank), "crank " + crank + ", length " + length);
				assertEquals(length == 2, loops.canTurn(2, crank), "crank " + crank + ", length " + length);
			}
		}
	}

	/** Lazy tongs: crossed bars, each pair hinged in the middle and to the next pair at the ends. It folds; a bar across two ends locks it. */
	@Test
	void lazyTongsTurn_andLockWithABarAcross()
	{
		int pairs = 6;
		List<Hinge> tongs = new ArrayList<>();
		for (int i = 0; i < pairs; i++)
		{
			tongs.add(new Hinge(z(2 * i + 1, 1), Set.of(2 * i, 2 * i + 1)));
			if (i > 0)
			{
				tongs.add(new Hinge(z(2 * i, 2), Set.of(2 * i - 2, 2 * i + 1)));
				tongs.add(new Hinge(z(2 * i, 0), Set.of(2 * i - 1, 2 * i)));
			}
		}
		TurningLoops free = new TurningLoops(tongs);
		tongs.add(new Hinge(z(0, 0), Set.of(0, 99)));
		tongs.add(new Hinge(z(0, 2), Set.of(1, 99)));
		TurningLoops barred = new TurningLoops(tongs);
		for (int i = 0; i < pairs; i++)
		{
			assertTrue(free.canTurn(2 * i, 2 * i + 1), "pair " + i);
			assertTrue(!barred.canTurn(2 * i, 2 * i + 1), "pair " + i + " with a bar across");
		}
	}

	/** A long rail on many cranks, all lying flat in one line: the cranks can still swing out together. */
	@Test
	void aRailOnManyCranksLyingFlatTurns()
	{
		List<Hinge> hinges = new ArrayList<>();
		int cranks = 6;
		for (int i = 0; i < cranks; i++)
		{
			hinges.add(new Hinge(z(5 * i, 0), Set.of(0, 2 + i)));
			hinges.add(new Hinge(z(5 * i + 2, 0), Set.of(1, 2 + i)));
		}
		TurningLoops loops = new TurningLoops(hinges);
		for (int i = 0; i < cranks; i++)
		{
			assertTrue(loops.canTurn(0, 2 + i) && loops.canTurn(1, 2 + i), "crank " + i);
		}
	}

	/** In space a single loop of hinges in no special places needs seven to move: six lock. */
	@Test
	void aLoopInSpaceMovesWithSevenHingesAndLocksWithSix()
	{
		Axis[] six = {new Axis(X, 0, 1), new Axis(Y, 3, 7), new Axis(Z, 5, 2), new Axis(X, 9, 4), new Axis(Y, 6, 11), new Axis(Z, 13, 8)};
		assertEquals(all(6, false), ring(six));
		Axis[] seven = java.util.Arrays.copyOf(six, 7);
		seven[6] = new Axis(X, 12, 15);
		assertEquals(all(7, true), ring(seven));
	}

	// --- real parts -------------------------------------------------------------------------------------------------

	private static final JavaCSG CSG = JavaCSGFactory.createManifold();
	private static final JointRecipes RECIPES = new JointRecipes(CSG, 1.0, 32);

	private static void place(Structure s, String name, int x, int y, int z, Vec3i cell)
	{
		s.place(name, new BasicBricks(CSG, s.scale(), 32).bar(x, y, z), cell, Rotation.IDENTITY);
	}

	private static void turning(Structure s, String a, String b, int x, int y, int z, JointKind kind)
	{
		s.join(a, b, new Vec3i(x, y, z), Direction.Z_PLUS, kind);
	}

	/** Two rails along x and two cranks along y between them: a frame that folds. */
	@Test
	void aFourSidedFrameTurns_onPlainJointsAndOnBearings()
	{
		for (JointKind kind : new JointKind[] {JointKind.ROTATING_PLAIN, JointKind.ROTATING_BEARING})
		{
			Structure s = new Structure(1.0);
			place(s, "rail", 5, 1, 1, Vec3i.ZERO);
			place(s, "left", 1, 3, 1, new Vec3i(0, 0, 2));
			place(s, "right", 1, 3, 1, new Vec3i(4, 0, 2));
			place(s, "top", 5, 1, 1, new Vec3i(0, 2, 4));
			turning(s, "rail", "left", 0, 0, 0, kind);
			turning(s, "rail", "right", 4, 0, 0, kind);
			turning(s, "left", "top", 0, 2, 2, kind);
			turning(s, "right", "top", 4, 2, 2, kind);
			assertEquals(List.of(), s.check(RECIPES), kind.toString());
		}
	}

	/** The rail carries a post (fixed), so that arm and lid reach back to it: three axes, in a triangle or in one line. */
	private static Structure threeAxes(double scale, boolean inLine, JointKind kind)
	{
		if (kind == JointKind.ROTATING_BEARING)
		{
			return threeAxesOnBearings(inLine);
		}
		Structure s = new Structure(scale);
		place(s, "rail", 5, 1, 1, Vec3i.ZERO);
		place(s, "post", 1, 1, 1, new Vec3i(4, 0, 2));
		s.join("rail", "post", new Vec3i(4, 0, 0), Direction.Z_PLUS, JointKind.FIXED);
		place(s, "arm", inLine ? 3 : 1, inLine ? 1 : 3, 1, new Vec3i(0, 0, 2));
		place(s, "lid", 5, inLine ? 1 : 3, 1, new Vec3i(0, 0, 4));
		turning(s, "rail", "arm", 0, 0, 0, kind);
		turning(s, "arm", "lid", inLine ? 2 : 0, inLine ? 0 : 2, 2, kind);
		return s;
	}

	/**
	 * {@link #threeAxes} on bearing joints. A bearing joint's axle reaches past each part's far face, where nothing else may
	 * sit (Tog's ruling on the axle, 2026-12-13), and in the stack above a part on the next joint's axis turns about another
	 * one. So here nothing lies on an axis beyond its joint: the rail is a short bar under the arm only, fixed to a ground bar
	 * beside the row, which holds the post from the side; the lid lies over the arm's second axis and the post only. The
	 * three axes: (0, 0), (2, 0), (4, 0) in a line; (0, 0), (0, 2), (4, 2) in a triangle.
	 */
	private static Structure threeAxesOnBearings(boolean inLine)
	{
		JointKind kind = JointKind.ROTATING_BEARING;
		Structure s = new Structure(1.0);
		place(s, "rail", 1, 3, 1, new Vec3i(0, -2, 0));
		place(s, "ground", 5, 1, 1, new Vec3i(0, -2, 2));
		s.join("rail", "ground", new Vec3i(0, -2, 0), Direction.Z_PLUS, JointKind.FIXED);
		place(s, "post", 1, inLine ? 1 : 3, 1, new Vec3i(4, 0, 2));
		s.join("ground", "post", new Vec3i(4, -2, 2), Direction.Y_PLUS, JointKind.FIXED);
		place(s, "arm", inLine ? 3 : 1, inLine ? 1 : 3, 1, new Vec3i(0, 0, 2));
		place(s, "lid", inLine ? 3 : 5, 1, 1, inLine ? new Vec3i(2, 0, 4) : new Vec3i(0, 2, 4));
		turning(s, "rail", "arm", 0, 0, 0, kind);
		turning(s, "arm", "lid", inLine ? 2 : 0, inLine ? 0 : 2, 2, kind);
		return s;
	}

	@Test
	void threeTurningJointsLock_inATriangleAndInALine()
	{
		for (boolean inLine : new boolean[] {false, true})
		{
			for (JointKind kind : new JointKind[] {JointKind.ROTATING_PLAIN, JointKind.ROTATING_BEARING})
			{
				String which = (inLine ? "in a line, " : "in a triangle, ") + kind;
				Structure s = threeAxes(1.0, inLine, kind);
				assertEquals(List.of(), s.check(RECIPES), which + ": open, it turns");
				boolean bearing = kind == JointKind.ROTATING_BEARING;
				turning(s, "post", "lid", 4, bearing && !inLine ? 2 : 0, 2, kind);
				int first = bearing ? 2 : 1; // the bearing layout has two fixed joints before the turning ones
				assertEquals(List.of("joint " + first + " (" + kind + ", rail to arm) cannot turn: it is in a loop of turning joints that locks",
						"joint " + (first + 1) + " (" + kind + ", arm to lid) cannot turn: it is in a loop of turning joints that locks",
						"joint " + (first + 2) + " (" + kind + ", post to lid) cannot turn: it is in a loop of turning joints that locks"),
						s.check(RECIPES), which);
			}
		}
	}

	/** {@link #twoDeadPointsInARowTurn} in real bars. */
	@Test
	void twoDeadPointsInARowTurn_inRealBars()
	{
		Structure s = new Structure(1.0);
		place(s, "base", 7, 6, 1, Vec3i.ZERO);
		place(s, "post", 1, 1, 1, new Vec3i(6, 0, 2));
		place(s, "crank", 2, 1, 1, new Vec3i(0, 2, 2));
		place(s, "coupler", 3, 1, 1, new Vec3i(1, 2, 4));
		place(s, "rocker", 1, 4, 1, new Vec3i(3, 2, 2));
		place(s, "coupler 2", 1, 3, 1, new Vec3i(3, 0, 6));
		place(s, "rocker 2", 4, 1, 1, new Vec3i(3, 0, 4));
		s.join("base", "post", new Vec3i(6, 0, 0), Direction.Z_PLUS, JointKind.FIXED);
		turning(s, "base", "crank", 0, 2, 0, JointKind.ROTATING_PLAIN);
		turning(s, "crank", "coupler", 1, 2, 2, JointKind.ROTATING_PLAIN);
		turning(s, "rocker", "coupler", 3, 2, 2, JointKind.ROTATING_PLAIN);
		turning(s, "base", "rocker", 3, 5, 0, JointKind.ROTATING_PLAIN);
		turning(s, "coupler", "coupler 2", 3, 2, 4, JointKind.ROTATING_PLAIN);
		turning(s, "rocker 2", "coupler 2", 3, 0, 4, JointKind.ROTATING_PLAIN);
		turning(s, "post", "rocker 2", 6, 0, 2, JointKind.ROTATING_PLAIN);
		assertEquals(7, s.joints().stream().filter(Joint::rotating).count());
		assertEquals(List.of(), s.check(RECIPES));
	}

	/** The second coupler on a pin of its own, near the rocker's pivot: found by a reviewer, with every other joint turning 0.8 rad. */
	@Test
	void twoDeadPointsInARowWithAPinNearThePivotTurn_inRealBars()
	{
		Structure s = new Structure(1.0);
		place(s, "base", 7, 10, 1, Vec3i.ZERO);
		place(s, "crank", 2, 1, 1, new Vec3i(0, 9, 2));
		place(s, "coupler", 6, 1, 1, new Vec3i(0, 9, 4));
		place(s, "rocker", 1, 6, 1, new Vec3i(5, 4, 2));
		place(s, "coupler 2", 1, 6, 1, new Vec3i(5, 0, 4));
		place(s, "rocker 2", 2, 1, 1, new Vec3i(5, 0, 2));
		turning(s, "base", "crank", 1, 9, 0, JointKind.ROTATING_PLAIN);
		turning(s, "crank", "coupler", 0, 9, 2, JointKind.ROTATING_PLAIN);
		turning(s, "rocker", "coupler", 5, 9, 2, JointKind.ROTATING_PLAIN);
		turning(s, "base", "rocker", 5, 4, 0, JointKind.ROTATING_PLAIN);
		turning(s, "rocker", "coupler 2", 5, 5, 2, JointKind.ROTATING_PLAIN);
		turning(s, "rocker 2", "coupler 2", 5, 0, 2, JointKind.ROTATING_PLAIN);
		turning(s, "base", "rocker 2", 6, 0, 0, JointKind.ROTATING_PLAIN);
		assertEquals(List.of(), s.check(RECIPES));
	}

	/** {@link #aCrankAtItsDeadPointLocksWhenItsRockerIsLocked} in real bars: without the last joint all turn, with it none. */
	@Test
	void aLockedRockerLocksItsCrank_inRealBars()
	{
		Structure s = new Structure(1.0);
		place(s, "base", 6, 7, 1, Vec3i.ZERO);
		place(s, "post", 1, 1, 1, new Vec3i(5, 6, 2));
		place(s, "crank", 2, 1, 1, new Vec3i(0, 0, 2));
		place(s, "coupler", 5, 1, 1, new Vec3i(1, 0, 4));
		place(s, "rocker", 1, 5, 1, new Vec3i(5, 0, 2));
		place(s, "link", 1, 3, 1, new Vec3i(5, 4, 4));
		s.join("base", "post", new Vec3i(5, 6, 0), Direction.Z_PLUS, JointKind.FIXED);
		turning(s, "base", "crank", 0, 0, 0, JointKind.ROTATING_PLAIN);
		turning(s, "crank", "coupler", 1, 0, 2, JointKind.ROTATING_PLAIN);
		turning(s, "rocker", "coupler", 5, 0, 2, JointKind.ROTATING_PLAIN);
		turning(s, "base", "rocker", 5, 2, 0, JointKind.ROTATING_PLAIN);
		turning(s, "rocker", "link", 5, 4, 2, JointKind.ROTATING_PLAIN);
		assertEquals(List.of(), s.check(RECIPES));
		turning(s, "post", "link", 5, 6, 2, JointKind.ROTATING_PLAIN);
		List<String> problems = s.check(RECIPES);
		assertEquals(6, problems.size(), problems.toString());
		assertTrue(problems.stream().allMatch(p -> p.endsWith("it is in a loop of turning joints that locks")), problems.toString());
	}

	@Test
	void theLoopCheckWorksOnASmallerGrid()
	{
		Structure s = threeAxes(0.5, false, JointKind.ROTATING_PLAIN);
		JointRecipes small = new JointRecipes(CSG, 0.5, 32);
		assertEquals(List.of(), s.check(small));
		turning(s, "post", "lid", 4, 0, 2, JointKind.ROTATING_PLAIN);
		assertEquals(3, s.check(small).size());
	}
}
