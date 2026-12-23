package org.abstractica.smartcubes.structure;

import org.abstractica.javacsg.JavaCSG;
import org.abstractica.javacsg.JavaCSGFactory;
import org.abstractica.smartcubes.bambustuff.PrinterStand;
import org.abstractica.smartcubes.base.MadePart;
import org.abstractica.smartcubes.base.bricks.BasicBricks;
import org.abstractica.smartcubes.base.connection.Direction;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.BitSet;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.stream.Collectors;

import static org.abstractica.smartcubes.base.connection.Direction.X_MINUS;
import static org.abstractica.smartcubes.base.connection.Direction.X_PLUS;
import static org.abstractica.smartcubes.base.connection.Direction.Y_MINUS;
import static org.abstractica.smartcubes.base.connection.Direction.Y_PLUS;
import static org.abstractica.smartcubes.base.connection.Direction.Z_MINUS;
import static org.abstractica.smartcubes.base.connection.Direction.Z_PLUS;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Choosing a structure's stiffening plates as a whole ({@link PlateChooser}), on structures whose answer is known. */
class PlateChooserTest
{
	private static final JavaCSG CSG = JavaCSGFactory.createManifold();
	private static final int RES = 32;
	private static final BasicBricks BRICKS = new BasicBricks(CSG, 1.0, RES);
	private static final MadePart CUBE = BRICKS.bar(1, 1, 1);
	private static final JointRecipes RECIPES = new JointRecipes(CSG, 1.0, RES);

	/** Cubes at x = 0, 2, 4, ... cells, each joined to the next along +x, the joint {@code rotating} turning. */
	private static Structure line(int cubes, int rotating)
	{
		Structure s = new Structure(1);
		for (int i = 0; i < cubes; i++)
		{
			s.place("c" + i, CUBE, new Vec3i(2 * i, 0, 0), Rotation.IDENTITY);
		}
		for (int i = 0; i + 1 < cubes; i++)
		{
			s.join("c" + i, "c" + (i + 1), new Vec3i(2 * i, 0, 0), X_PLUS, i == rotating ? JointKind.ROTATING_PLAIN : JointKind.FIXED);
		}
		return s;
	}

	/** A cube with a 3-long bar fixed to it toward each of {@code arms} (in the x-y plane). */
	private static Structure star(Direction... arms)
	{
		Structure s = new Structure(1);
		s.place("centre", CUBE, Vec3i.ZERO, Rotation.IDENTITY);
		for (Direction d : arms)
		{
			Vec3i u = Vec3i.of(d);
			// the bar's cells 2, 3, 4 that way: placed from its lowest cell
			Vec3i from = u.x() + u.y() > 0 ? u.times(2) : u.times(4);
			MadePart bar = d.x != 0 ? BRICKS.bar(3, 1, 1) : BRICKS.bar(1, 3, 1);
			s.place("bar " + d, bar, from, Rotation.IDENTITY);
			s.join("centre", "bar " + d, Vec3i.ZERO, d, JointKind.FIXED);
		}
		return s;
	}

	private static String shapes(PlateChooser.Choice c)
	{
		Map<String, Integer> n = new TreeMap<>();
		for (PlateChooser.Candidate k : c.chosen())
		{
			String what = k.plate() != null ? k.plate().shape() + " " + k.plate().facing() : k.stiffener().shape() + "";
			n.merge(what, 1, Integer::sum);
		}
		return n.toString();
	}

	/** Lists, collides and chooses, and writes down the sizes and times (in the test's output file). */
	private static PlateChooser.Choice choose(PlateChooser chooser)
	{
		long t0 = System.nanoTime();
		int n = chooser.candidates().size();
		long t1 = System.nanoTime();
		int pairs = chooser.collisions().stream().mapToInt(BitSet::cardinality).sum() / 2;
		long t2 = System.nanoTime();
		PlateChooser.Choice c = chooser.choose();
		long t3 = System.nanoTime();
		System.out.printf("%s: %d candidates (%.0f ms), %d colliding pairs (%.0f ms), %d groups, largest %d, %d nodes (%.1f ms); chosen %s, bare %s%n",
				StackWalker.getInstance().walk(f -> f.skip(1).findFirst().orElseThrow().getMethodName()), n, (t1 - t0) / 1e6, pairs,
				(t2 - t1) / 1e6, c.groups(), c.largestGroup(), c.nodes(), (t3 - t2) / 1e6, shapes(c), c.bare());
		return c;
	}

	/** (joints plated, (joint, side) pairs covered, minus the plates not printed, weight) of a set of candidates. */
	private static List<Integer> score(List<PlateChooser.Candidate> set)
	{
		return score(set, Set.of());
	}

	/** {@link #score(List)}, the joints {@code already} plated counting for none. */
	private static List<Integer> score(List<PlateChooser.Candidate> set, Set<Integer> already)
	{
		Set<Integer> joints = new HashSet<>(), sides = new HashSet<>();
		int w = 0, fresh = 0;
		for (PlateChooser.Candidate c : set)
		{
			joints.addAll(c.joints());
			sides.addAll(c.sides());
			w += c.weight();
			fresh += c.printed() ? 0 : 1;
		}
		joints.removeAll(already);
		return List.of(joints.size(), sides.size(), -fresh, w);
	}

	/** The scores in the order the choice ranks them: each part in turn. */
	private static final Comparator<List<Integer>> RANK = Comparator.<List<Integer>, Integer>comparing(l -> l.get(0)).thenComparing(l -> l.get(1))
			.thenComparing(l -> l.get(2)).thenComparing(l -> l.get(3));

	/** The chosen set applied: nothing wrong with the structure, and no chosen two collide. */
	private static void assertApplies(Structure s, PlateChooser chooser, PlateChooser.Choice c)
	{
		List<PlateChooser.Candidate> all = chooser.candidates();
		for (PlateChooser.Candidate a : c.chosen())
		{
			for (PlateChooser.Candidate b : c.chosen())
			{
				assertFalse(chooser.collisions().get(all.indexOf(a)).get(all.indexOf(b)), a + " and " + b);
			}
		}
		Structure with = s.copy();
		c.applyTo(with);
		assertEquals(List.of(), with.check(RECIPES));
		PlateChooser.Choice again = new PlateChooser(with, RECIPES).choose();
		assertEquals(List.of(), again.chosen(), "a second choice adds nothing");
		assertEquals(c.bare().stream().map(PlateChooser.Bare::joint).toList(), again.bare().stream().map(PlateChooser.Bare::joint).toList());
	}

	/** Two cubes on one joint: a TWO on each of its four free sides, nothing else fits. */
	@Test
	void twoCubesGetATwoOnEachFreeSide()
	{
		Structure s = line(2, -1);
		PlateChooser chooser = new PlateChooser(s, RECIPES);
		assertEquals(4, chooser.candidates().size(), chooser.candidates().toString());
		PlateChooser.Choice c = choose(chooser);
		assertEquals("{TWO Y_MINUS=1, TWO Y_PLUS=1, TWO Z_MINUS=1, TWO Z_PLUS=1}", shapes(c));
		assertEquals(List.of(), c.bare());
		assertApplies(s, chooser, c);
	}

	/**
	 * Two 3-long bars end to end: a LONG_EL on each side. It covers the joint as a TWO or a THREE does, its 4 mm ends lie on
	 * the bars, it weighs more than the TWO, and it is printed where the THREE is not (Tog's ruling of 2026-12-15).
	 */
	@Test
	void twoBarsEndToEndGetALongPlateWithEndsOnEachSide()
	{
		Structure s = new Structure(1);
		s.place("a", BRICKS.bar(3, 1, 1), Vec3i.ZERO, Rotation.IDENTITY);
		s.place("b", BRICKS.bar(3, 1, 1), new Vec3i(4, 0, 0), Rotation.IDENTITY);
		s.join("a", "b", new Vec3i(2, 0, 0), X_PLUS, JointKind.FIXED);
		PlateChooser chooser = new PlateChooser(s, RECIPES);
		// on each side a TWO, a LONG_EL and two THREEs; a TWO on one bar alone spans no joint
		assertEquals(16, chooser.candidates().size(), chooser.candidates().toString());
		PlateChooser.Choice c = choose(chooser);
		assertEquals("{LONG_EL Y_MINUS=1, LONG_EL Y_PLUS=1, LONG_EL Z_MINUS=1, LONG_EL Z_PLUS=1}", shapes(c));
		assertEquals(List.of(1, 4, 0, 8), score(c.chosen()));
		assertApplies(s, chooser, c);
	}

	/** A cube with four bars: an X over the four joints on both faces, every joint plated. */
	@Test
	void aCrossGetsAnXOnBothFaces()
	{
		Structure s = star(X_PLUS, X_MINUS, Y_PLUS, Y_MINUS);
		PlateChooser chooser = new PlateChooser(s, RECIPES);
		PlateChooser.Choice c = choose(chooser);
		String got = shapes(c);
		assertTrue(got.contains("X Z_PLUS=1") && got.contains("X Z_MINUS=1"), got);
		assertEquals(List.of(), c.bare());
		assertEquals(4, score(c.chosen()).get(0));
		assertApplies(s, chooser, c);
	}

	/**
	 * A cube with three bars: a T on both faces; with two at a right angle, the printed side corner (an L whose 4 mm arm ends
	 * lie on the bars' middle cells), not the new L.
	 */
	@Test
	void aTGetsTsAndAnLGetsSideCorners()
	{
		for (Direction[] arms : new Direction[][] {{X_PLUS, X_MINUS, Y_PLUS}, {X_PLUS, Y_PLUS}})
		{
			Structure s = star(arms);
			PlateChooser chooser = new PlateChooser(s, RECIPES);
			PlateChooser.Choice c = choose(chooser);
			String shape = arms.length == 3 ? "T" : "SIDE_CORNER", got = shapes(c);
			assertTrue(got.contains(shape + " Z_PLUS=1") && got.contains(shape + " Z_MINUS=1"), got);
			assertEquals(List.of(), c.bare());
			assertApplies(s, chooser, c);
		}
	}

	/** No plate crosses a turning joint or holds its parts: only the fixed joint is plated, and the turning one still turns. */
	@Test
	void noPlateCrossesATurningJoint()
	{
		Structure s = line(3, 1);
		PlateChooser chooser = new PlateChooser(s, RECIPES);
		for (PlateChooser.Candidate k : chooser.candidates())
		{
			assertEquals(List.of(0), k.joints(), k.toString());
			assertTrue(k.plate().tiles().stream().noneMatch(t -> t.part().equals("c2")), k.toString());
		}
		PlateChooser.Choice c = choose(chooser);
		assertEquals("{TWO Y_MINUS=1, TWO Y_PLUS=1, TWO Z_MINUS=1, TWO Z_PLUS=1}", shapes(c));
		assertEquals(List.of(), c.bare(), "a turning joint is never bare");
		assertApplies(s, chooser, c);
		assertEquals(List.of(), new PlateChooser(line(2, 0), RECIPES).candidates());
	}

	/**
	 * Four cubes in a line, three joints. On one side no set of plates covers all three (a THREE takes three faces of
	 * four), so each side gets one THREE, and the sides must differ. Taking the big plates first, in the order listed,
	 * puts the same THREE on every side and leaves the last joint bare; the exact choice plates all three.
	 */
	@Test
	void theExactChoicePlatesAJointThatBigPlatesFirstLeavesBare()
	{
		Structure s = line(4, -1);
		PlateChooser chooser = new PlateChooser(s, RECIPES);
		List<PlateChooser.Candidate> all = chooser.candidates();
		List<BitSet> coll = chooser.collisions();
		List<PlateChooser.Candidate> order = new ArrayList<>(all);
		order.sort(Comparator.comparingInt(PlateChooser.Candidate::weight).reversed());
		List<PlateChooser.Candidate> greedy = new ArrayList<>();
		for (PlateChooser.Candidate k : order)
		{
			if (greedy.stream().noneMatch(g -> coll.get(all.indexOf(g)).get(all.indexOf(k))))
			{
				greedy.add(k);
			}
		}
		assertEquals(2, score(greedy).get(0), "big plates first: " + greedy);

		PlateChooser.Choice c = choose(chooser);
		// one THREE covers the middle joint on one side; the other three sides take two TWOs each (printed)
		assertEquals(List.of(3, 8, -1, 8), score(c.chosen()), c.chosen().toString());
		assertEquals(List.of(), c.bare());
		assertApplies(s, chooser, c);
		// and nothing better exists: every set of candidates, no two colliding
		List<Integer> best = List.of(0, 0, 0, 0);
		for (int mask = 0; mask < 1 << all.size(); mask++)
		{
			List<PlateChooser.Candidate> set = new ArrayList<>();
			boolean ok = true;
			for (int i = 0; i < all.size() && ok; i++)
			{
				if ((mask & 1 << i) != 0)
				{
					for (PlateChooser.Candidate g : set)
					{
						ok &= !coll.get(i).get(all.indexOf(g));
					}
					set.add(all.get(i));
				}
			}
			List<Integer> sc = score(set);
			if (ok && RANK.compare(sc, best) > 0)
			{
				best = sc;
			}
		}
		assertEquals(best, score(c.chosen()), "by trying every set of the " + all.size());
	}

	/** A cube on a turning joint on each of {@code sides} of {@code part} (at {@code cell}): their turn plates leave no face for a tile there. */
	private static void spinners(Structure s, String part, Vec3i cell, Direction... sides)
	{
		for (Direction d : sides)
		{
			String n = "spinner on " + part + " " + d;
			s.place(n, CUBE, cell.plus(Vec3i.of(d).times(2)), Rotation.IDENTITY);
			s.join(n, part, cell.plus(Vec3i.of(d).times(2)), d.opposite(), JointKind.ROTATING_PLAIN);
		}
	}

	/**
	 * The fixed joints left bare, each with why. Four cubes in a line with only their tops free: no set covers all three
	 * joints there, so one is bare, its candidates taken by a better set. Two cubes with none of their sides free: their
	 * joint has no candidate at all.
	 */
	@Test
	void theBareJointsAreNamedWithWhy()
	{
		Structure s = line(4, -1);
		for (int i = 0; i < 4; i++)
		{
			spinners(s, "c" + i, new Vec3i(2 * i, 0, 0), Y_PLUS, Y_MINUS, Z_MINUS);
		}
		s.place("lone", CUBE, new Vec3i(20, 0, 0), Rotation.IDENTITY);
		s.place("lone2", CUBE, new Vec3i(22, 0, 0), Rotation.IDENTITY);
		int lone = s.joints().size();
		s.join("lone", "lone2", new Vec3i(20, 0, 0), X_PLUS, JointKind.FIXED);
		spinners(s, "lone", new Vec3i(20, 0, 0), Y_PLUS, Y_MINUS, Z_PLUS, Z_MINUS);
		spinners(s, "lone2", new Vec3i(22, 0, 0), Y_PLUS, Y_MINUS, Z_PLUS, Z_MINUS);
		PlateChooser chooser = new PlateChooser(s, RECIPES);
		PlateChooser.Choice c = choose(chooser);
		assertEquals(List.of(2, 2, 0, 2), score(c.chosen()), c.chosen().toString());
		assertEquals(2, c.bare().size(), c.bare().toString());
		PlateChooser.Bare taken = c.bare().get(0);
		assertTrue(taken.joint() < 3 && taken.why().startsWith("every candidate"), taken.toString());
		assertEquals(new PlateChooser.Bare(lone, "no candidate at all: no plate fits there alone"), c.bare().get(1));
		assertApplies(s, chooser, c);
	}

	/**
	 * The corners: kept only where each 4 mm extra edge lies over a part's next cell (rule 2). A 4-long bar and a 4-long
	 * upright on its end: the inside and outside corner round that joint on the bar's side are both kept; with the bar 3
	 * long their extra edge would reach past it, and neither is offered. Each kept one is one {@code stiffenersThatFit} lists.
	 */
	@Test
	void aCornerIsOfferedOnlyWhereItsExtraEdgesLieOnABeam()
	{
		for (int length : new int[] {4, 3})
		{
			Structure s = new Structure(1);
			s.place("bar", BRICKS.bar(length, 1, 1), Vec3i.ZERO, Rotation.IDENTITY);
			s.place("up", BRICKS.bar(1, 1, 4), new Vec3i(0, 0, 2), Rotation.IDENTITY);
			s.join("bar", "up", Vec3i.ZERO, Z_PLUS, JointKind.FIXED);
			PlateChooser chooser = new PlateChooser(s, RECIPES);
			Set<Stiffener> corners = chooser.candidates().stream().filter(k -> k.plate() == null).map(PlateChooser.Candidate::stiffener)
					.collect(Collectors.toSet());
			assertEquals(length == 4 ? Set.of(Stiffener.insideCorner(false, X_PLUS), Stiffener.outsideCorner(false, X_PLUS)) : Set.of(), corners,
					"bar " + length + " long");
			assertTrue(s.stiffenersThatFit(0, RECIPES).containsAll(corners));
			if (length == 4)
			{
				PlateChooser.Choice c = choose(chooser);
				assertApplies(s, chooser, c);
				assertEquals(List.of(), c.bare());
			}
		}
	}

	/**
	 * Rule 2 for a flat plate, on a lattice: a 3-long bar whose middle cell has no hole on top (its points taken away, the
	 * shape the same) and a cube fixed to its end. The THREE over the bar's two end cells and the cube would lie over a cell
	 * with no face, and is not offered; with the hole there it is.
	 */
	@Test
	void aFlatPlateOverACellWithoutAFaceIsNotOffered()
	{
		MadePart bar = BRICKS.bar(3, 1, 1);
		MadePart holed = new MadePart("holed", bar.shape(), bar.points().stream()
				.filter(p -> !(p.direction() == Z_PLUS && Math.abs(p.x() - 28) < 1e-6 && Math.abs(p.y() - 12) < 1e-6)).toList(), bar.printTurn());
		for (MadePart b : List.of(bar, holed))
		{
			Structure s = new Structure(1);
			s.place("bar", b, Vec3i.ZERO, Rotation.IDENTITY);
			s.place("cube", CUBE, new Vec3i(4, 0, 0), Rotation.IDENTITY);
			s.join("bar", "cube", new Vec3i(2, 0, 0), X_PLUS, JointKind.FIXED);
			boolean offered = new PlateChooser(s, RECIPES).candidates().stream()
					.anyMatch(k -> k.plate() != null && k.plate().shape() == FlatPlate.Shape.THREE && k.plate().facing() == Z_PLUS);
			assertEquals(b == bar, offered, b.name());
		}
	}

	/**
	 * A candidate alone overlaps nothing: a 5-long bar with a 4-long upright on its end and a cube three cells along, both
	 * fixed. The inside corner round the upright's joint would run into the cube's square plate (x 48 to 72 against 24 to
	 * 60), so it is not offered; without the cube it is.
	 */
	@Test
	void aCandidateThatOverlapsAloneIsNotOffered()
	{
		for (boolean withCube : new boolean[] {false, true})
		{
			Structure s = new Structure(1);
			s.place("bar", BRICKS.bar(5, 1, 1), Vec3i.ZERO, Rotation.IDENTITY);
			s.place("up", BRICKS.bar(1, 1, 4), new Vec3i(0, 0, 2), Rotation.IDENTITY);
			s.join("bar", "up", Vec3i.ZERO, Z_PLUS, JointKind.FIXED);
			if (withCube)
			{
				s.place("cube", CUBE, new Vec3i(3, 0, 2), Rotation.IDENTITY);
				s.join("bar", "cube", new Vec3i(3, 0, 0), Z_PLUS, JointKind.FIXED);
			}
			boolean offered = new PlateChooser(s, RECIPES).candidates().stream()
					.anyMatch(k -> Stiffener.insideCorner(false, X_PLUS).equals(k.stiffener()) && k.joint() == 0);
			assertEquals(!withCube, offered, withCube ? "with the cube" : "alone");
		}
	}

	/**
	 * Tog's ruling of 2026-12-15: a printed plate beats a new one that covers the same joints and sides, however much the new
	 * one weighs; only more joints or more sides beat a printed set. Here a printed TWO and a new X on one side of one joint
	 * (they collide); then a new THREE that covers a second side as well.
	 */
	@Test
	void aPrintedPlateBeatsANewOneCoveringTheSameSides()
	{
		PlateChooser.Candidate two = PlateChooser.Candidate.abstractOne(List.of(0), List.of(0), 1, true);
		PlateChooser.Candidate x = PlateChooser.Candidate.abstractOne(List.of(0), List.of(0), 5, false);
		List<BitSet> coll = List.of(BitSet.valueOf(new long[] {2}), BitSet.valueOf(new long[] {1}));
		assertEquals(List.of(two), PlateChooser.best(List.of(two, x), coll).chosen());
		assertEquals(List.of(two), PlateChooser.best(List.of(x, two), coll).chosen());
		PlateChooser.Candidate three = PlateChooser.Candidate.abstractOne(List.of(0, 1), List.of(0, 6), 2, false);
		assertEquals(List.of(three), PlateChooser.best(List.of(two, three), coll).chosen());
	}

	/**
	 * A LONG_EL ({@code LongPlate2_el}) is offered only where both its 4 mm ends lie over the next cell's face of a part (rule
	 * 2, "only where the beam goes on"): two 3-long bars end to end, one on each free side; a 3-long bar and a cube, or two
	 * cubes, none (an end would reach past the cube).
	 */
	@Test
	void aLongPlateWithEndsIsOfferedOnlyWhereItsEndsLieOnBeams()
	{
		MadePart bar = BRICKS.bar(3, 1, 1);
		for (int kind = 0; kind < 3; kind++)
		{
			Structure s = new Structure(1);
			s.place("a", kind == 2 ? CUBE : bar, kind == 2 ? new Vec3i(2, 0, 0) : Vec3i.ZERO, Rotation.IDENTITY);
			s.place("b", kind == 0 ? bar : CUBE, new Vec3i(4, 0, 0), Rotation.IDENTITY);
			s.join("a", "b", new Vec3i(2, 0, 0), X_PLUS, JointKind.FIXED);
			Set<Direction> sides = new PlateChooser(s, RECIPES).candidates().stream()
					.filter(k -> k.plate() != null && k.plate().shape() == FlatPlate.Shape.LONG_EL).map(k -> k.plate().facing()).collect(Collectors.toSet());
			assertEquals(kind == 0 ? Set.of(Y_PLUS, Y_MINUS, Z_PLUS, Z_MINUS) : Set.of(), sides, "case " + kind);
		}
	}

	/**
	 * A SQUARE ({@code SquarePlate}) is found where it fits: two 3-long bars side by side two cells apart, fixed at both ends.
	 * Its tiles lie on the bars' end cells, its sides over the bars' middle cells and the two joints' gaps, its centre amid
	 * them (over nothing, but past no beam). It covers both joints on top and below, where two TWOs would too but weigh less.
	 * Between the bars a TWO on each bar takes the place of the two joints' small plates there (Tog's ruling of 2026-12-23).
	 */
	@Test
	void aSquarePlateIsFoundWhereItFits()
	{
		Structure s = new Structure(1);
		s.place("front", BRICKS.bar(3, 1, 1), Vec3i.ZERO, Rotation.IDENTITY);
		s.place("back", BRICKS.bar(3, 1, 1), new Vec3i(0, 2, 0), Rotation.IDENTITY);
		s.join("front", "back", Vec3i.ZERO, Y_PLUS, JointKind.FIXED);
		s.join("front", "back", new Vec3i(2, 0, 0), Y_PLUS, JointKind.FIXED);
		PlateChooser chooser = new PlateChooser(s, RECIPES);
		Set<Direction> squares = chooser.candidates().stream().filter(k -> k.plate() != null && k.plate().shape() == FlatPlate.Shape.SQUARE)
				.map(k -> k.plate().facing()).collect(Collectors.toSet());
		assertEquals(Set.of(Z_PLUS, Z_MINUS), squares);
		PlateChooser.Choice c = choose(chooser);
		assertEquals("{SQUARE Z_MINUS=1, SQUARE Z_PLUS=1, TWO X_MINUS=1, TWO X_PLUS=1, TWO Y_MINUS=1, TWO Y_PLUS=1}", shapes(c));
		assertEquals(List.of(), c.bare());
		assertApplies(s, chooser, c);
	}

	/**
	 * A plate across a joint is not given up for one that only stands in for the same joint, however heavy (it covers no side),
	 * but is for one that plates more joints; and a new plate
	 * that would only stand in for a joint plated already is not worth making, where for a bare joint it is.
	 */
	@Test
	void standingInWinsOverAPlateAcrossAJointOnlyByPlatingMoreJoints()
	{
		PlateChooser.Candidate across = PlateChooser.Candidate.abstractOne(List.of(0), List.of(0), 1, true);
		PlateChooser.Candidate standsIn = PlateChooser.Candidate.abstractOne(List.of(0), List.of(), 4, true);
		List<BitSet> colliding = List.of(BitSet.valueOf(new long[] {2}), BitSet.valueOf(new long[] {1}));
		assertEquals(List.of(across), PlateChooser.best(List.of(across, standsIn), colliding).chosen());
		PlateChooser.Candidate standsInForTwo = PlateChooser.Candidate.abstractOne(List.of(0, 1), List.of(), 1, true);
		assertEquals(List.of(standsInForTwo), PlateChooser.best(List.of(across, standsInForTwo), colliding).chosen());
		assertEquals(List.of(across, standsIn), PlateChooser.best(List.of(across, standsIn), List.of(new BitSet(), new BitSet())).chosen());
		PlateChooser.Candidate fresh = PlateChooser.Candidate.abstractOne(List.of(0), List.of(), 3, false);
		assertEquals(List.of(fresh), PlateChooser.best(List.of(fresh), List.of(new BitSet())).chosen());
		assertEquals(List.of(), PlateChooser.best(List.of(fresh), List.of(new BitSet()), Set.of(0)).chosen());
	}

	/**
	 * A second choice knows which joints have a plate: a 3 by 3 slab with cubes fixed on two corners and one turning on the
	 * corner between them. TWOs plate both fixed joints on their outer sides; a new L on the slab would stand in for both, is
	 * a candidate, and is left out as gaining nothing, the second time too.
	 */
	@Test
	void aSecondChoiceDoesNotAddAPlateTheFirstLeftOut()
	{
		Structure s = new Structure(1);
		s.place("slab", BRICKS.bar(3, 3, 1), Vec3i.ZERO, Rotation.IDENTITY);
		for (Vec3i c : List.of(new Vec3i(2, 0, 0), new Vec3i(0, 2, 0)))
		{
			String n = "cube " + c.x() + c.y();
			s.place(n, CUBE, c.plus(new Vec3i(0, 0, 2)), Rotation.IDENTITY);
			s.join("slab", n, c, Z_PLUS, JointKind.FIXED);
		}
		// its turn plate lies on the slab, where no plate's cross pocket can stand in: no square there
		spinners(s, "slab", new Vec3i(2, 2, 0), Z_PLUS);
		PlateChooser chooser = new PlateChooser(s, RECIPES);
		PlateChooser.Choice c = choose(chooser);
		List<PlateChooser.Candidate> ls = chooser.candidates().stream().filter(k -> k.plate() != null && k.plate().shape() == FlatPlate.Shape.L
				&& k.joints().equals(List.of(0, 1)) && k.sides().isEmpty()).toList();
		assertEquals(1, ls.size(), ls.toString());
		assertTrue(c.chosen().stream().noneMatch(ls::contains), c.chosen().toString());
		assertEquals(List.of(), c.bare());
		assertApplies(s, chooser, c);
	}

	/** A plate stays on the joints under it when another joint it lay across is not there: a THREE over three cubes, one pair joined. */
	@Test
	void aPlateOverAJointTakenApartStillPlatesTheOther()
	{
		Structure s = line(3, -1);
		FlatPlate three = new PlateChooser(s, RECIPES).candidates().stream().map(PlateChooser.Candidate::plate)
				.filter(p -> p.shape() == FlatPlate.Shape.THREE).findFirst().orElseThrow();
		for (int left = 0; left < 2; left++)
		{
			Structure one = new Structure(1);
			s.placements().forEach(p -> one.place(p.name(), p.part(), p.cell(), p.rotation()));
			Joint j = s.joints().get(left);
			one.join(j.a(), j.b(), j.cell(), j.toward(), j.kind());
			one.addPlate(three);
			assertEquals(Set.of(0), PlateChooser.platedJoints(one), "joint " + left + " left");
		}
	}

	/** A foot ({@code PrinterStand}) on four cubes' tops, joined to nothing else and the cubes not to each other: joints 0 to 3. */
	private static Structure foot(MadePart foot)
	{
		Structure s = new Structure(1);
		s.place("foot", foot, new Vec3i(0, 0, 2), Rotation.IDENTITY);
		for (int i = 0; i < 4; i++)
		{
			Vec3i cell = new Vec3i(2 * (i % 2), 2 * (i / 2), 0);
			s.place("c" + i, CUBE, cell, Rotation.IDENTITY);
			s.join("c" + i, "foot", cell, Z_PLUS, JointKind.FIXED);
		}
		return s;
	}

	/**
	 * Tog's ruling of 2026-12-23: a plate that takes the place of joints' own small plates stiffens those joints. Under a foot
	 * on four joints one SQUARE lies on the foot's own faces; it spans no joint, and no joint is bare. The four small plates
	 * it replaces are gone from the parts.
	 */
	@Test
	void aSquareStandingInForAFootsFourSmallPlatesPlatesItsJoints()
	{
		Structure s = foot(new PrinterStand(CSG, 1, RES).printerStandPart());
		PlateChooser chooser = new PlateChooser(s, RECIPES);
		PlateChooser.Choice c = choose(chooser);
		assertEquals("{SQUARE Z_MINUS=1}", shapes(c));
		assertEquals(Set.of("foot"), c.chosen().get(0).plate().tiles().stream().map(Stiffener.Tile::part).collect(Collectors.toSet()));
		assertEquals(Set.of(0, 1, 2, 3), Set.copyOf(c.chosen().get(0).joints()));
		assertEquals(List.of(), c.bare());
		assertApplies(s, chooser, c);
		assertEquals(Set.of(), PlateChooser.platedJoints(s));
		Structure with = s.copy();
		c.applyTo(with);
		assertEquals(Set.of(0, 1, 2, 3), PlateChooser.platedJoints(with));
		assertEquals(8, s.parts(RECIPES).stream().filter(p -> p.name().contains("square plate")).count());
		assertEquals(4, with.parts(RECIPES).stream().filter(p -> p.name().contains("square plate")).count());
	}

	/**
	 * Rule 2 for such a plate: between its tiles the part must be there. The same foot with an 8 mm slot sawn into its face
	 * between two of its holes, its points unchanged: no plate lies over the slot, those beside it stay.
	 */
	@Test
	void aPlateStandingInIsNotOfferedOverAPartsGap()
	{
		MadePart foot = new PrinterStand(CSG, 1, RES).printerStandPart();
		// x 24 to 32, y 0 to 24, 5 mm deep: between the holes at (12, 12) and (44, 12)
		MadePart slotted = new MadePart("slotted", CSG.difference3D(foot.shape(),
				CSG.translate3D(28, 12, 0).transform(CSG.box3D(8, 24, 5, false))), foot.points(), foot.printTurn());
		for (MadePart f : List.of(foot, slotted))
		{
			List<Set<Vec3i>> twos = new PlateChooser(foot(f), RECIPES).candidates().stream()
					.filter(k -> k.plate().shape() == FlatPlate.Shape.TWO)
					.map(k -> k.plate().tiles().stream().map(t -> t.face().at()).collect(Collectors.toSet())).toList();
			assertEquals(f == foot ? 4 : 3, twos.size(), f.name() + ": " + twos);
			assertEquals(f == foot, twos.contains(Set.of(new Vec3i(3, 3, 8), new Vec3i(11, 3, 8))), f.name());
			assertEquals(f == foot, new PlateChooser(foot(f), RECIPES).candidates().stream()
					.anyMatch(k -> k.plate().shape() == FlatPlate.Shape.SQUARE), f.name());
		}
	}

	/**
	 * A plate that spans nothing is offered only where it takes the place of two fixed joints' small plates or more: a 3-long
	 * bar with cubes on its two end cells gets a TWO under both; with one of the two turning, or not there, a plate would only
	 * make one joint's small plate longer, and none is offered.
	 */
	@Test
	void aPlateThatOnlyStandsInNeedsTwoFixedJoints()
	{
		for (JointKind second : new JointKind[] {JointKind.FIXED, JointKind.ROTATING_PLAIN, null})
		{
			Structure s = new Structure(1);
			s.place("bar", BRICKS.bar(3, 1, 1), Vec3i.ZERO, Rotation.IDENTITY);
			s.place("c0", CUBE, new Vec3i(0, 0, 2), Rotation.IDENTITY);
			s.join("bar", "c0", Vec3i.ZERO, Z_PLUS, JointKind.FIXED);
			if (second != null)
			{
				s.place("c1", CUBE, new Vec3i(2, 0, 2), Rotation.IDENTITY);
				s.join("bar", "c1", new Vec3i(2, 0, 0), Z_PLUS, second);
			}
			PlateChooser chooser = new PlateChooser(s, RECIPES);
			List<PlateChooser.Candidate> onBar = chooser.candidates().stream().filter(k -> k.plate() != null
					&& k.plate().tiles().stream().allMatch(t -> t.part().equals("bar"))).toList();
			assertEquals(second == JointKind.FIXED ? 1 : 0, onBar.size(), second + ": " + onBar);
			if (second == JointKind.FIXED)
			{
				assertEquals(FlatPlate.Shape.TWO, onBar.get(0).plate().shape());
				assertEquals(Z_PLUS, onBar.get(0).plate().facing());
				assertEquals(List.of(0, 1), onBar.get(0).joints());
				assertEquals(List.of(), onBar.get(0).sides(), "it lies across neither joint");
				PlateChooser.Choice c = choose(chooser);
				assertTrue(c.chosen().contains(onBar.get(0)), c.chosen().toString());
				assertApplies(s, chooser, c);
			}
		}
	}

	/**
	 * A stiffening plate's tile counts the same way: cubes a and b on a joint, c on top of b. A long plate over a and b on
	 * their tops stands in for the small plate between b and c, so both joints are plated; on their sides, only its own.
	 */
	@Test
	void aStiffeningPlateStandingInForAnotherJointsSmallPlatePlatesThatJointToo()
	{
		for (Direction side : new Direction[] {Z_PLUS, Y_PLUS})
		{
			Structure s = line(2, -1);
			s.place("top", CUBE, new Vec3i(2, 0, 2), Rotation.IDENTITY);
			s.join("c1", "top", new Vec3i(2, 0, 0), Z_PLUS, JointKind.FIXED);
			s.stiffen(0, Stiffener.longPlate(side));
			assertEquals(List.of(), s.check(RECIPES));
			assertEquals(side == Z_PLUS ? Set.of(0, 1) : Set.of(0), PlateChooser.platedJoints(s), side.toString());
		}
	}

	/**
	 * The choice alone is exact: on 400 made-up sets of candidates (up to 14, on up to 6 joints, random sides, weights, printed
	 * or not, one in four covering no side, and collisions), up to half with some joints plated already, it scores the same as
	 * trying every set.
	 */
	@Test
	void theChoiceIsTheBestOfEverySetOnMadeUpCandidates()
	{
		java.util.Random random = new java.util.Random(20261215);
		Comparator<List<Integer>> lex = RANK;
		for (int round = 0; round < 400; round++)
		{
			int n = 1 + random.nextInt(14), joints = 1 + random.nextInt(6);
			List<PlateChooser.Candidate> all = new ArrayList<>();
			for (int i = 0; i < n; i++)
			{
				List<Integer> js = new ArrayList<>(), sides = new ArrayList<>();
				for (int k = 1 + random.nextInt(3); k > 0; k--)
				{
					int j = random.nextInt(joints);
					if (!js.contains(j))
					{
						js.add(j);
						if (random.nextInt(4) > 0)
						{
							sides.add(6 * j + random.nextInt(6));
						}
					}
				}
				all.add(PlateChooser.Candidate.abstractOne(js, sides, 1 + random.nextInt(5), random.nextBoolean()));
			}
			Set<Integer> already = new HashSet<>();
			for (int j = 0; j < joints && round % 2 == 1; j++)
			{
				if (random.nextInt(3) == 0)
				{
					already.add(j);
				}
			}
			List<BitSet> coll = new ArrayList<>();
			for (int i = 0; i < n; i++)
			{
				coll.add(new BitSet());
			}
			double p = random.nextDouble() * 0.6;
			for (int i = 0; i < n; i++)
			{
				for (int k = i + 1; k < n; k++)
				{
					if (random.nextDouble() < p)
					{
						coll.get(i).set(k);
						coll.get(k).set(i);
					}
				}
			}
			List<Integer> best = List.of(0, 0, 0, 0);
			for (int mask = 0; mask < 1 << n; mask++)
			{
				List<PlateChooser.Candidate> set = new ArrayList<>();
				boolean ok = true;
				for (int i = 0; i < n && ok; i++)
				{
					if ((mask & 1 << i) != 0)
					{
						final int m = mask;
						ok = coll.get(i).stream().noneMatch(k -> (m & 1 << k) != 0);
						set.add(all.get(i));
					}
				}
				if (ok && lex.compare(score(set, already), best) > 0)
				{
					best = score(set, already);
				}
			}
			List<PlateChooser.Candidate> chosen = PlateChooser.best(all, coll, already).chosen();
			for (PlateChooser.Candidate a : chosen)
			{
				for (PlateChooser.Candidate b : chosen)
				{
					assertFalse(coll.get(all.indexOf(a)).get(all.indexOf(b)), "round " + round + ": two colliding chosen");
				}
			}
			assertEquals(best, score(chosen, already), "round " + round + ": " + all + " colliding " + coll);
		}
	}
}
