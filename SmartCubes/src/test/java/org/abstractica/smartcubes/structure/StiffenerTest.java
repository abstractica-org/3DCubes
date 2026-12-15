package org.abstractica.smartcubes.structure;

import org.abstractica.javacsg.Geometry3D;
import org.abstractica.javacsg.JavaCSG;
import org.abstractica.javacsg.JavaCSGFactory;
import org.abstractica.smartcubes.Generate;
import org.abstractica.smartcubes.base.MadePart;
import org.abstractica.smartcubes.base.bricks.BasicBricks;
import org.abstractica.smartcubes.base.connection.Direction;
import org.abstractica.smartcubes.base.connection.Kind;
import org.abstractica.smartcubes.base.plates.PlatesOld;
import org.abstractica.smartcubes.baseline.ShapeCheck;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

import java.util.HashSet;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;

import static org.abstractica.smartcubes.base.connection.Direction.X_MINUS;
import static org.abstractica.smartcubes.base.connection.Direction.X_PLUS;
import static org.abstractica.smartcubes.base.connection.Direction.Y_MINUS;
import static org.abstractica.smartcubes.base.connection.Direction.Y_PLUS;
import static org.abstractica.smartcubes.base.connection.Direction.Z_PLUS;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** The stiffening plates round a joint (PLAN.md, "The model behind phases 7–9", layer 3). */
class StiffenerTest
{
	private static final JavaCSG CSG = JavaCSGFactory.createManifold();
	private static final int RES = 32;
	private static final MadePart LONG = new BasicBricks(CSG, 1.0, RES).bar(3, 1, 1), CUBE = new BasicBricks(CSG, 1.0, RES).bar(1, 1, 1);
	private static final MadePart HALF_LONG = new BasicBricks(CSG, 0.5, RES).bar(3, 1, 1), HALF_CUBE = new BasicBricks(CSG, 0.5, RES).bar(1, 1, 1);
	private static final JointRecipes RECIPES = new JointRecipes(CSG, 1.0, RES), HALF = new JointRecipes(CSG, 0.5, RES);

	/**
	 * An L: "long", 3 cells along {@code along} from cell 0, and "cube" two cells on toward {@code n}, on its first cell. The
	 * joint runs from a to b; a is the long bar, or the cube when {@code longIsB}. Every plate with its corner on the long
	 * bar and going {@code along} has its place here.
	 */
	private static Structure ell(double scale, Direction n, Direction along, boolean longIsB, JointKind kind)
	{
		Structure s = new Structure(scale);
		Rotation lie = Rotation.all().stream().filter(r -> r.apply(X_PLUS) == along).findFirst().orElseThrow();
		s.place("long", scale == 1 ? LONG : HALF_LONG, Vec3i.ZERO, lie);
		s.place("cube", scale == 1 ? CUBE : HALF_CUBE, Vec3i.of(n).times(2), Rotation.IDENTITY);
		if (longIsB)
		{
			s.join("cube", "long", Vec3i.of(n).times(2), n.opposite(), kind);
		}
		else
		{
			s.join("long", "cube", Vec3i.ZERO, n, kind);
		}
		return s;
	}

	/** Contacts between each two parts, counted; a base clicker under its part's name ("base clicker in long"). */
	private static Map<String, Integer> contacts(Structure s, JointRecipes recipes)
	{
		JointRule rule = s.rule(recipes);
		Map<String, Integer> found = new TreeMap<>();
		for (JointRule.Contact c : rule.contacts())
		{
			String a = shortName(rule.name(c.a())), b = shortName(rule.name(c.b()));
			found.merge(a.compareTo(b) < 0 ? a + "|" + b : b + "|" + a, 1, Integer::sum);
		}
		return found;
	}

	private static String shortName(String name)
	{
		return name.replaceFirst("joint \\d+: ", "").replaceFirst(" at \\(.*?\\)", "");
	}

	/**
	 * Every plate there is round a joint along {@code toward}, on an L it has its place on, at both scales: each tile's four
	 * balls in its part's dimples, a base clicker through it into that part's hole, nothing overlapping, all held together.
	 */
	@ParameterizedTest
	@EnumSource(Direction.class)
	void everyPlateSitsOnBothPartsWithAllItsTiles(Direction toward)
	{
		List<Stiffener> all = Stiffener.around(toward);
		assertEquals(4 + 16 + 8 + 8, new HashSet<>(all).size(), "long, side corner, inside corner, outside corner");
		for (double scale : new double[] {1, 0.5})
		{
			JointRecipes recipes = scale == 1 ? RECIPES : HALF;
			for (Stiffener st : all)
			{
				// a long plate has no corner: the long bar then goes the way that leaves its side free
				Direction along = st.along() != null ? st.along() : st.side().opposite();
				Structure s = ell(scale, st.cornerOnB() ? toward.opposite() : toward, along, st.cornerOnB(), JointKind.FIXED);
				Map<String, Integer> want = contacts(s, recipes);
				s.stiffen(0, st);
				int onLong = switch (st.shape())
				{
					case LONG, INSIDE_CORNER -> 1;
					case SIDE_CORNER -> 2;
					case OUTSIDE_CORNER -> 3;
				};
				String plate = st.shape().label;
				put(want, plate, "long", 4 * onLong);
				put(want, plate, "cube", 4);
				put(want, "base clicker in long", "long", onLong);
				put(want, "base clicker in cube", "cube", 1);
				put(want, "base clicker in long", plate, onLong);
				put(want, "base clicker in cube", plate, 1);
				assertEquals(want, contacts(s, recipes), st + " at scale " + scale);
				assertEquals(List.of(), s.check(recipes), st + " at scale " + scale);
				JointRule rule = s.rule(recipes);
				int[] body = rule.bodies();
				for (int i = 0; i < body.length; i++)
				{
					// a base clicker in a bent corner's round pocket can spin in its hole; everything else is one body
					boolean spins = rule.name(i).contains("base clicker") && st.side() == null;
					assertEquals(spins ? i : 0, body[i], rule.name(i) + " with " + st);
				}
			}
		}
	}

	private static void put(Map<String, Integer> m, String a, String b, int n)
	{
		m.put(a.compareTo(b) < 0 ? a + "|" + b : b + "|" + a, n);
	}

	/**
	 * Each plate where a drawing puts it, by its walls' boxes in mm. The long bar takes x 0 to 56, y 0 to 24, z 0 to 24, the cube
	 * x 0 to 24, y 0 to 24, z 32 to 56. The solid lies in its walls (but for its balls) and reaches all their corners.
	 */
	@Test
	void eachPlateLiesWhereTheDrawingSays()
	{
		assertWalls(Stiffener.longPlate(Y_PLUS), new double[] {0, 24, 24, 28, 0, 56});
		assertWalls(Stiffener.longPlate(X_MINUS), new double[] {-4, 0, 0, 24, 0, 56});
		assertWalls(Stiffener.sideCorner(false, X_PLUS, Y_MINUS), new double[] {0, 60, -4, 0, 0, 24}, new double[] {0, 24, -4, 0, 0, 60});
		// on the bar's top beside the joint, and up the cube's +x face
		assertWalls(Stiffener.insideCorner(false, X_PLUS), new double[] {24, 60, 0, 24, 24, 28}, new double[] {24, 28, 0, 24, 24, 60});
		// under the bar, and up the two flush ends
		assertWalls(Stiffener.outsideCorner(false, X_PLUS), new double[] {-4, 60, 0, 24, -4, 0}, new double[] {-4, 0, 0, 24, -4, 60});
	}

	private static void assertWalls(Stiffener st, double[]... walls)
	{
		Structure s = ell(1, Z_PLUS, X_PLUS, false, JointKind.FIXED);
		s.stiffen(0, st);
		PlacedPart plate = s.parts(RECIPES).stream().filter(p -> p.name().contains(st.shape().label)).findFirst().orElseThrow();
		Geometry3D solid = plate.solid(CSG, 4), rest = solid;
		for (double[] w : walls)
		{
			rest = CSG.difference3D(rest, box(w[0], w[1], w[2], w[3], w[4], w[5]));
			for (double x : new double[] {w[0], w[1] - 1})
			{
				for (double y : new double[] {w[2], w[3] - 1})
				{
					for (double z : new double[] {w[4], w[5] - 1})
					{
						double there = ShapeCheck.volume(CSG.intersection3D(solid, box(x, x + 1, y, y + 1, z, z + 1)));
						assertEquals(1, there, 1e-6, st + ": the corner at " + x + ", " + y + ", " + z);
					}
				}
			}
		}
		// outside the walls only half balls, 4 mm across: 4/3 pi 8 / 2 = 16.8 mm³ each
		int balls = 4 * st.tiles(s.joints().get(0)).size();
		assertEquals(balls * 16.8, ShapeCheck.volume(rest), balls * 1.5, st.toString());
	}

	private static Geometry3D box(double x0, double x1, double y0, double y1, double z0, double z1)
	{
		return CSG.translate3D((x0 + x1) / 2, (y0 + y1) / 2, z0).transform(CSG.box3D(x1 - x0, y1 - y0, z1 - z0, false));
	}

	/** The inside corner sits as in Tog's third assembly ({@code ThreeAssembliesTest} case 3), placed there by hand. */
	@Test
	void theInsideCornerSitsAsInTogsThirdAssembly()
	{
		Structure s = ell(1, Z_PLUS, X_PLUS, false, JointKind.ROTATING_PLAIN);
		assertEquals(List.of(), s.check(RECIPES), "without the corner it turns");
		s.stiffen(0, Stiffener.insideCorner(false, X_PLUS));
		PlacedPart corner = s.parts(RECIPES).stream().filter(p -> p.part().name().equals("InsideCornerPlate1x1")).findFirst().orElseThrow();
		// there the bar's top is z = 0 and here z = 24
		Geometry3D byHand = CSG.translate3D(24, 24, 24).transform(CSG.rotate3DX(CSG.degrees(90)).transform(new PlatesOld(CSG, 1, RES).insideCorner(1, 1)));
		assertEquals(0, ShapeCheck.symmetricDifference(CSG, byHand, corner.solid(CSG, 4)), 1e-6);
		List<String> problems = s.check(RECIPES);
		assertEquals(1, problems.size(), problems.toString());
		assertTrue(problems.get(0).startsWith("joint 0 (ROTATING_PLAIN, long to cube) cannot turn"), problems.get(0));
	}

	/** Where the layout allows, counted by hand: a cube on a bar's end, then on its middle. */
	@Test
	void thePlatesThatFitAreThoseTheLayoutLeavesRoomFor()
	{
		Set<Stiffener> atTheEnd = Set.of(Stiffener.longPlate(Y_PLUS), Stiffener.longPlate(Y_MINUS), Stiffener.longPlate(X_MINUS),
				Stiffener.sideCorner(false, X_PLUS, Y_PLUS), Stiffener.sideCorner(false, X_PLUS, Y_MINUS), Stiffener.insideCorner(false, X_PLUS),
				Stiffener.outsideCorner(false, X_PLUS));
		Structure s = ell(1, Z_PLUS, X_PLUS, false, JointKind.FIXED);
		assertEquals(atTheEnd, Set.copyOf(s.stiffenersThatFit(0, RECIPES)));
		assertEquals(List.of(), ell(1, Z_PLUS, X_PLUS, false, JointKind.ROTATING_PLAIN).stiffenersThatFit(0, RECIPES));

		Structure t = new Structure(1);
		t.place("long", LONG, Vec3i.ZERO, Rotation.IDENTITY);
		t.place("cube", CUBE, new Vec3i(1, 0, 2), Rotation.IDENTITY);
		t.join("long", "cube", new Vec3i(1, 0, 0), Z_PLUS, JointKind.FIXED);
		// one cell of the bar is left on either side of the cube, and a corner's next tile is two cells on
		assertEquals(Set.of(Stiffener.longPlate(Y_PLUS), Stiffener.longPlate(Y_MINUS)), Set.copyOf(t.stiffenersThatFit(0, RECIPES)));
	}

	/** A joint elsewhere without its holes is that joint's problem: the plates that fit are the same. */
	@Test
	void aProblemElsewhereDoesNotHideThePlatesThatFit()
	{
		Structure s = ell(1, Z_PLUS, X_PLUS, false, JointKind.FIXED);
		List<Stiffener> fit = s.stiffenersThatFit(0, RECIPES);
		s.place("far one", CUBE, new Vec3i(20, 0, 0), Rotation.IDENTITY);
		s.place("far two", CUBE, new Vec3i(25, 0, 0), Rotation.IDENTITY);
		s.join("far one", "far two", new Vec3i(20, 0, 0), X_PLUS, JointKind.FIXED);
		assertFalse(s.jointProblems().isEmpty());
		assertEquals(fit, s.stiffenersThatFit(0, RECIPES));
	}

	/**
	 * Bars in whole cells leave the plates their half cell; what can be in the way is another joint's own plate. A
	 * second cube three cells along, fixed to the bar: its square plate (x 48 to 72) and the inside corner (x 24 to 60).
	 */
	@Test
	void aPlateThatWouldRunIntoAnotherJointsPlateDoesNotFit()
	{
		Stiffener corner = Stiffener.insideCorner(false, X_PLUS);
		Structure s = new Structure(1);
		s.place("bar", new BasicBricks(CSG, 1, RES).bar(4, 1, 1), Vec3i.ZERO, Rotation.IDENTITY);
		s.place("one", CUBE, new Vec3i(0, 0, 2), Rotation.IDENTITY);
		s.place("two", CUBE, new Vec3i(3, 0, 2), Rotation.IDENTITY);
		s.join("bar", "one", Vec3i.ZERO, Z_PLUS, JointKind.FIXED);
		assertTrue(s.stiffenersThatFit(0, RECIPES).contains(corner), "the second cube alone is not in the way");
		s.join("bar", "two", new Vec3i(3, 0, 0), Z_PLUS, JointKind.FIXED);
		assertEquals(List.of(), s.check(RECIPES));
		assertFalse(s.stiffenersThatFit(0, RECIPES).contains(corner));
		s.stiffen(0, corner);
		List<String> problems = s.check(RECIPES);
		assertTrue(problems.get(0).startsWith("joint 0: inside corner at "), problems.toString());
		assertTrue(problems.stream().anyMatch(p -> p.contains("inside corner") && p.contains("joint 1: square plate on bar overlap by")),
				problems.toString());
	}

	/** A second fixed joint on a face under a flat plate: the tile is its square plate, its double clicker goes through. */
	@Test
	void aFlatPlatesTileStandsInForAnotherJointsSquarePlate()
	{
		Structure s = ell(1, Z_PLUS, X_PLUS, false, JointKind.FIXED);
		s.place("side", CUBE, new Vec3i(0, 2, 0), Rotation.IDENTITY);
		s.join("long", "side", Vec3i.ZERO, Y_PLUS, JointKind.FIXED);
		assertTrue(s.stiffenersThatFit(0, RECIPES).contains(Stiffener.longPlate(Y_PLUS)));
		s.stiffen(0, Stiffener.longPlate(Y_PLUS));
		assertEquals(List.of(), s.check(RECIPES));
		for (int b : s.rule(RECIPES).bodies())
		{
			assertEquals(0, b, "one rigid body");
		}
		assertEquals("""
				1 x BaseClicker
				2 x Cube1x1x1
				1 x Cube3x1x1
				2 x DoubleBaseClicker
				1 x LongPlate2
				3 x SinglePlate
				""", PartsList.of(s, RECIPES).text());
	}

	/** A bent corner's pocket is round: it stands in for a turn plate, and that joint still turns, but not for a square plate. */
	@Test
	void aBentCornersTileStandsInForATurnPlateOnly()
	{
		Stiffener under = Stiffener.outsideCorner(false, X_PLUS); // its tile on the long bar's first cell, facing down
		Structure s = ell(1, Z_PLUS, X_PLUS, false, JointKind.FIXED);
		s.place("below", CUBE, new Vec3i(0, 0, -2), Rotation.IDENTITY);
		s.join("below", "long", new Vec3i(0, 0, -2), Z_PLUS, JointKind.ROTATING_PLAIN);
		s.stiffen(0, under);
		assertEquals(List.of(), s.check(RECIPES));
		assertEquals(0, s.parts(RECIPES).stream().filter(p -> p.part().name().equals("TurnPlate")).count());
		JointRule rule = s.rule(RECIPES);
		assertEquals(new JointRule.Axis(2, 12, 12), rule.turnAxisBetween(rule.index("below"), rule.index("long")));

		for (JointKind kind : new JointKind[] {JointKind.FIXED, JointKind.ROTATING_PLAIN, JointKind.ROTATING_BEARING})
		{
			Structure t = ell(1, Z_PLUS, X_PLUS, false, JointKind.FIXED);
			t.place("below", CUBE, new Vec3i(0, 0, -2), Rotation.IDENTITY);
			t.join("long", "below", Vec3i.ZERO, Direction.Z_MINUS, kind); // the long bar is a: a square plate on it
			assertFalse(t.stiffenersThatFit(0, RECIPES).contains(under));
			t.stiffen(0, under);
			List<String> want = new ArrayList<>(List.of("joint 0: the outside corner's tile on long at (3, 3, 0) quarter cells facing Z_MINUS"
					+ " cannot stand in for joint 1's plate there"));
			if (kind == JointKind.ROTATING_BEARING)
			{
				// the bearing joint's axle runs through the long bar and would leave it where joint 0 is (Tog's ruling, 2026-12-13)
				want.add("joint 1: the axle leaves its part at (3, 3, 6) quarter cells facing Z_PLUS, where joint 0 lies, so its bearing plate cannot");
			}
			assertEquals(want, t.check(RECIPES), kind.toString());
			assertEquals(RECIPES.parts(t.joints().get(1)).size(), t.jointParts(1, RECIPES).size(), kind + ": the joint keeps its own plates");
		}
	}

	@Test
	void aTileWithoutItsHoleOrOnAnotherPlateIsReported()
	{
		Structure s = ell(1, Z_PLUS, X_PLUS, false, JointKind.FIXED);
		s.stiffen(0, Stiffener.longPlate(X_PLUS)); // the bar goes on that way: no face there
		assertEquals(List.of("joint 0: the long plate's tile on long at (6, 3, 3) quarter cells facing X_PLUS finds no hole opening"),
				s.check(RECIPES));
		Structure t = ell(1, Z_PLUS, X_PLUS, false, JointKind.FIXED);
		t.stiffen(0, Stiffener.longPlate(Y_PLUS));
		t.stiffen(0, Stiffener.sideCorner(false, X_PLUS, Y_PLUS));
		List<String> problems = t.check(RECIPES);
		assertEquals(2, problems.size(), problems.toString());
		assertTrue(problems.stream().allMatch(p -> p.endsWith("lies where another stiffening plate does")), problems.toString());
	}

	/** A hole without dimples round it cannot take a tile's balls. */
	@Test
	void aTileWithoutItsDimplesIsReported()
	{
		MadePart bare = new MadePart("bare", CUBE.shape(), CUBE.points().stream()
				.filter(p -> !(p.kind() == Kind.DIMPLE && p.direction() == Y_PLUS && p.x() > 12)).toList(),
				CUBE.printTurn());
		Structure s = new Structure(1);
		s.place("bare", bare, Vec3i.ZERO, Rotation.IDENTITY);
		s.place("cube", CUBE, new Vec3i(0, 0, 2), Rotation.IDENTITY);
		s.join("bare", "cube", Vec3i.ZERO, Z_PLUS, JointKind.FIXED);
		s.stiffen(0, Stiffener.longPlate(Y_PLUS));
		assertEquals(List.of("joint 0: the long plate's tile on bare at (3, 6, 3) quarter cells facing Y_PLUS finds no four dimples"), s.check(RECIPES));
	}

	/** What the parts list names is the catalogue's part of that name, moved at most on the print bed. */
	@Test
	void thePlatesAndTheClickerAreTheCatalogues()
	{
		Map<String, double[]> moved = Map.of("Plates/LongPlate2", new double[2], "Plates/SideCornerPlate2x2", new double[] {12, 12},
				"Plates/InsideCornerPlate1x1", new double[2], "Plates/OutsideCornerPlate2x2", new double[2], "Clickers/BaseClicker", new double[2]);
		Structure s = ell(1, Z_PLUS, X_PLUS, false, JointKind.FIXED);
		for (Stiffener st : List.of(Stiffener.longPlate(Y_PLUS), Stiffener.sideCorner(false, X_PLUS, Y_MINUS), Stiffener.insideCorner(false, X_PLUS),
				Stiffener.outsideCorner(false, X_PLUS)))
		{
			s.stiffen(0, st);
		}
		assertEquals(List.of(), s.check(RECIPES), "all four round one joint");
		// the catalogue's long plate is made finer than the rest (Generate)
		List<PlacedPart> at128 = s.jointParts(0, new JointRecipes(CSG, 1, 128)), at256 = s.jointParts(0, new JointRecipes(CSG, 1, 256));
		moved.forEach((path, by) ->
		{
			MadePart part = (path.equals("Plates/LongPlate2") ? at256 : at128).stream().map(PlacedPart::part).filter(p -> p.name().equals(path.substring(path.indexOf('/') + 1))).findFirst().orElseThrow();
			Generate.Part catalogue = Generate.parts().stream().filter(p -> p.path().equals(path + ".stl")).findFirst().orElseThrow();
			assertEquals(0, ShapeCheck.symmetricDifference(CSG, CSG.translate3D(by[0], by[1], 0).transform(part.printShape()), catalogue.make().apply(CSG)),
					1e-6, path);
		});
	}

	@Test
	void aPlateAlongTheJointsAxisIsRefused()
	{
		Structure s = ell(1, Z_PLUS, X_PLUS, false, JointKind.FIXED);
		assertThrows(IllegalArgumentException.class, () -> s.stiffen(0, Stiffener.longPlate(Z_PLUS)));
		assertThrows(IllegalArgumentException.class, () -> s.stiffen(0, Stiffener.sideCorner(false, X_PLUS, X_MINUS)));
		assertThrows(IllegalArgumentException.class, () -> Stiffener.insideCorner(false, null));
	}
}
