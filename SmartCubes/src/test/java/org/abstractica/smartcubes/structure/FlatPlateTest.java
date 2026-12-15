package org.abstractica.smartcubes.structure;

import org.abstractica.javacsg.JavaCSG;
import org.abstractica.javacsg.JavaCSGFactory;
import org.abstractica.smartcubes.base.MadePart;
import org.abstractica.smartcubes.base.bricks.BasicBricks;
import org.abstractica.smartcubes.base.connection.Direction;
import org.abstractica.smartcubes.baseline.ShapeCheck;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

import static org.abstractica.smartcubes.base.connection.Direction.X_PLUS;
import static org.abstractica.smartcubes.base.connection.Direction.Y_PLUS;
import static org.abstractica.smartcubes.base.connection.Direction.Z_PLUS;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** The flush flat plates over several joints ({@link FlatPlate}): where they sit, and that they find their holes and dimples. */
class FlatPlateTest
{
	private static final JavaCSG CSG = JavaCSGFactory.createManifold();
	private static final int RES = 32;
	private static final MadePart CUBE = new BasicBricks(CSG, 1.0, RES).bar(1, 1, 1);
	private static final JointRecipes RECIPES = new JointRecipes(CSG, 1.0, RES);

	/**
	 * A cube at each tile of the shape as made, in the plane across {@code facing} (made +x and +y turned to two ways
	 * across it), each two neighbouring cubes joined, fixed; and the plate on their faces that look {@code facing}.
	 */
	static Structure cubesUnder(FlatPlate.Shape shape, Direction facing, List<Stiffener.Tile> tiles)
	{
		Rotation r = Rotation.all().stream().filter(x -> x.apply(Z_PLUS) == facing).findFirst().orElseThrow();
		Structure s = new Structure(1);
		List<int[]> cells = shape.tileCells();
		List<Vec3i> at = new ArrayList<>();
		for (int i = 0; i < cells.size(); i++)
		{
			Vec3i cell = r.apply(new Vec3i(cells.get(i)[0], cells.get(i)[1], 0));
			at.add(cell);
			s.place("cube" + i, CUBE, cell, Rotation.IDENTITY);
			Vec3i centre = cell.times(4).plus(Placement.FIRST_CELL_CENTRE);
			tiles.add(new Stiffener.Tile("cube" + i, Stiffener.Face.of(centre, facing)));
		}
		for (int i = 0; i < cells.size(); i++)
		{
			for (int k = 0; k < cells.size(); k++)
			{
				Vec3i d = at.get(k).minus(at.get(i));
				if (Math.abs(d.x()) + Math.abs(d.y()) + Math.abs(d.z()) == 2 && (d.x() + d.y() + d.z()) > 0 && (d.x() == 0 ? 1 : 0) + (d.y() == 0 ? 1 : 0) + (d.z() == 0 ? 1 : 0) == 2)
				{
					Vec3i unit = new Vec3i(d.x() / 2, d.y() / 2, d.z() / 2);
					s.join("cube" + i, "cube" + k, at.get(i), Direction.of(unit.x(), unit.y(), unit.z()), JointKind.FIXED);
				}
			}
		}
		return s;
	}

	private static Map<String, Integer> contacts(Structure s)
	{
		JointRule rule = s.rule(RECIPES);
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
		return name.replaceFirst("(joint|plate) \\d+: ", "").replaceFirst(" at \\(.*?\\)", "");
	}

	private static void put(Map<String, Integer> m, String a, String b, int n)
	{
		m.put(a.compareTo(b) < 0 ? a + "|" + b : b + "|" + a, n);
	}

	/**
	 * Every shape on cubes in every plane: each tile's four balls in its cube's dimples and its pocket on the base clicker
	 * in the cube's hole (the joint rule finds exactly those contacts), nothing overlapping, all one body.
	 */
	@ParameterizedTest
	@EnumSource(Direction.class)
	void everyShapeFindsItsHolesAndDimplesFacingEveryWay(Direction facing)
	{
		for (FlatPlate.Shape shape : FlatPlate.Shape.values())
		{
			List<Stiffener.Tile> tiles = new ArrayList<>();
			Structure s = cubesUnder(shape, facing, tiles);
			Map<String, Integer> want = contacts(s);
			FlatPlate plate = new FlatPlate(shape, facing, tiles);
			assertEquals(shape, plate.shape());
			s.addPlate(plate);
			String name = shape.partName;
			for (int i = 0; i < tiles.size(); i++)
			{
				put(want, name, "cube" + i, 4);
				put(want, "base clicker in cube" + i, "cube" + i, 1);
				put(want, "base clicker in cube" + i, name, 1);
			}
			assertEquals(want, contacts(s), shape + " facing " + facing);
			assertEquals(List.of(), s.check(RECIPES), shape + " facing " + facing);
			for (int b : s.rule(RECIPES).bodies())
			{
				assertEquals(0, b, shape + " facing " + facing + ": one rigid body");
			}
		}
	}

	/**
	 * Where a drawing puts them, in mm: on two cubes joined along x (x 0 to 24 and 32 to 56, y and z 0 to 24), the TWO on top
	 * ({@code LongPlate2}) fills x 0 to 56, y 0 to 24, z 24 to 28 but for its balls, with no 4 mm extra; the LONG_EL
	 * ({@code LongPlate2_el}) x -4 to 60, 4 mm past each end. On four cubes in a square (x and y 0 to 24 and 32 to 56) the
	 * SQUARE fills x and y 0 to 56; the SIDE_CORNER on three of them reaches 4 mm past the ends of its two arms. The X under five cubes in a plus sign fills
	 * the plus sign's 88 by 88 mm square from z -4 to 0, flush with the cubes' outer ends, but for its four empty corners.
	 */
	@Test
	void theFlatPlatesLieWhereTheDrawingSays()
	{
		List<Stiffener.Tile> tiles = new ArrayList<>();
		Structure s = cubesUnder(FlatPlate.Shape.TWO, Z_PLUS, tiles);
		s.addPlate(new FlatPlate(Z_PLUS, tiles));
		PlacedPart two = s.parts(RECIPES).stream().filter(p -> p.part().name().equals("LongPlate2")).findFirst().orElseThrow();
		assertSlab(two, 0, 56, 0, 24, 24, 28, 0);
		List<Stiffener.Tile> elTiles = new ArrayList<>();
		Structure el = cubesUnder(FlatPlate.Shape.LONG_EL, Z_PLUS, elTiles);
		el.addPlate(new FlatPlate(FlatPlate.Shape.LONG_EL, Z_PLUS, elTiles));
		PlacedPart longEl = el.parts(RECIPES).stream().filter(p -> p.part().name().equals("LongPlate2_el")).findFirst().orElseThrow();
		assertSlab(longEl, -4, 60, 0, 24, 24, 28, 0);

		List<Stiffener.Tile> squareTiles = new ArrayList<>();
		Structure sq = cubesUnder(FlatPlate.Shape.SQUARE, Z_PLUS, squareTiles);
		sq.addPlate(new FlatPlate(FlatPlate.Shape.SQUARE, Z_PLUS, squareTiles));
		PlacedPart square = sq.parts(RECIPES).stream().filter(p -> p.part().name().equals("SquarePlate")).findFirst().orElseThrow();
		assertSlab(square, 0, 56, 0, 56, 24, 28, 0);

		List<Stiffener.Tile> cornerTiles = new ArrayList<>();
		Structure sc = cubesUnder(FlatPlate.Shape.SIDE_CORNER, Z_PLUS, cornerTiles);
		sc.addPlate(new FlatPlate(FlatPlate.Shape.SIDE_CORNER, Z_PLUS, cornerTiles));
		PlacedPart corner = sc.parts(RECIPES).stream().filter(p -> p.part().name().equals("SideCornerPlate2x2")).findFirst().orElseThrow();
		// an L: the slab x and y 0 to 60 but for the 36 by 36 mm square away from the corner tile
		assertSlab(corner, 0, 60, 0, 60, 24, 28, 36 * 36 * 4);
		var cornerSolid = corner.solid(CSG, 4);
		for (double[] e : new double[][] {{59, 0}, {59, 23}, {0, 59}, {23, 59}, {0, 0}})
		{
			assertEquals(1, ShapeCheck.volume(CSG.intersection3D(cornerSolid, box(e[0], e[0] + 1, e[1], e[1] + 1, 24, 25))), 1e-6,
					"the side corner at " + e[0] + ", " + e[1]);
		}
		assertEquals(0, ShapeCheck.volume(CSG.intersection3D(cornerSolid, box(24, 60, 24, 60, 24, 28))), 1e-6, "the side corner's empty square");

		List<Stiffener.Tile> xTiles = new ArrayList<>();
		Structure t = cubesUnder(FlatPlate.Shape.X, Direction.Z_MINUS, xTiles);
		t.addPlate(new FlatPlate(Direction.Z_MINUS, xTiles));
		PlacedPart x = t.parts(RECIPES).stream().filter(p -> p.part().name().equals("FlatPlateX")).findFirst().orElseThrow();
		double x0 = Double.MAX_VALUE, y0 = Double.MAX_VALUE, x1 = -Double.MAX_VALUE, y1 = -Double.MAX_VALUE;
		for (Placement p : t.placements())
		{
			var g = p.placed().solid(CSG, 4);
			x0 = Math.min(x0, g.getMin().x());
			y0 = Math.min(y0, g.getMin().y());
			x1 = Math.max(x1, g.getMax().x());
			y1 = Math.max(y1, g.getMax().y());
		}
		assertEquals(88, x1 - x0, 1e-6, "five cubes in a plus sign");
		assertEquals(88, y1 - y0, 1e-6, "five cubes in a plus sign");
		assertSlab(x, x0, x1, y0, y1, -4, 0, 4 * 32 * 32 * 4);
		var solid = x.solid(CSG, 4);
		for (double[] c : new double[][] {{x0, y0}, {x1 - 32, y0}, {x0, y1 - 32}, {x1 - 32, y1 - 32}})
		{
			assertEquals(0, ShapeCheck.volume(CSG.intersection3D(solid, box(c[0], c[0] + 32, c[1], c[1] + 32, -4, 0))), 1e-6, "an empty corner");
		}
		// the ends of the four arms reach the cubes' outer faces
		for (double[] e : new double[][] {{x0, y0 + 32}, {x1 - 1, y0 + 32}, {x0 + 32, y0}, {x0 + 32, y1 - 1}})
		{
			assertEquals(1, ShapeCheck.volume(CSG.intersection3D(solid, box(e[0], e[0] + 1, e[1], e[1] + 1, -4, -3))), 1e-6, "an arm's end");
		}
	}

	/**
	 * The plate's solid fills the slab's eight corners (x0..x1, y0..y1, z0..z1) and lies in it but for its half balls (4 mm
	 * across, 16.8 mm³ each); {@code empty} mm³ of the slab is not the plate's (the X's corners).
	 */
	private static void assertSlab(PlacedPart plate, double x0, double x1, double y0, double y1, double z0, double z1, double empty)
	{
		var solid = plate.solid(CSG, 4);
		double outside = ShapeCheck.volume(CSG.difference3D(solid, box(x0, x1, y0, y1, z0, z1)));
		long balls = plate.part().points().stream().filter(p -> p.kind() == org.abstractica.smartcubes.base.connection.Kind.BALL).count();
		assertEquals(balls * 16.8, outside, balls * 1.5, plate.name() + ": outside the slab");
		if (empty == 0)
		{
			for (double x : new double[] {x0, x1 - 1})
			{
				for (double y : new double[] {y0, y1 - 1})
				{
					for (double z : new double[] {z0, z1 - 1})
					{
						assertEquals(1, ShapeCheck.volume(CSG.intersection3D(solid, box(x, x + 1, y, y + 1, z, z + 1))), 1e-6,
								plate.name() + " at " + x + ", " + y + ", " + z);
					}
				}
			}
		}
	}

	private static org.abstractica.javacsg.Geometry3D box(double x0, double x1, double y0, double y1, double z0, double z1)
	{
		return CSG.translate3D((x0 + x1) / 2, (y0 + y1) / 2, z0).transform(CSG.box3D(x1 - x0, y1 - y0, z1 - z0, false));
	}

	/** A flat plate's tile on a joint's face takes the place of its square plate; the joint's double clicker goes through. */
	@Test
	void aTileOnAJointsFaceStandsInForItsSquarePlate()
	{
		List<Stiffener.Tile> tiles = new ArrayList<>();
		Structure s = cubesUnder(FlatPlate.Shape.TWO, Z_PLUS, tiles);
		s.place("above", CUBE, new Vec3i(0, 0, 2), Rotation.IDENTITY);
		s.join("cube0", "above", Vec3i.ZERO, Z_PLUS, JointKind.FIXED);
		s.addPlate(new FlatPlate(Z_PLUS, tiles));
		assertEquals(List.of(), s.check(RECIPES));
		assertEquals("""
				1 x BaseClicker
				3 x Cube1x1x1
				2 x DoubleBaseClicker
				1 x LongPlate2
				3 x SinglePlate
				""", PartsList.of(s, RECIPES).text());
		for (int b : s.rule(RECIPES).bodies())
		{
			assertEquals(0, b, "one rigid body");
		}
	}

	/** A tile that finds no hole, two plates on one face, a plate on the turn plate's side, a plate at scale 0.5: each said. */
	@Test
	void aFlatPlatesProblemsAreReported()
	{
		List<Stiffener.Tile> tiles = new ArrayList<>();
		Structure s = cubesUnder(FlatPlate.Shape.TWO, Z_PLUS, tiles);
		s.addPlate(new FlatPlate(Z_PLUS, tiles));
		s.addPlate(new FlatPlate(Z_PLUS, tiles));
		List<String> problems = s.jointProblems();
		assertEquals(2, problems.size(), problems.toString());
		assertTrue(problems.stream().allMatch(p -> p.startsWith("plate 1: the LongPlate2's tile") && p.endsWith("lies where another stiffening plate does")));

		Structure t = new Structure(1);
		t.place("cube0", CUBE, Vec3i.ZERO, Rotation.IDENTITY);
		t.addPlate(new FlatPlate(Z_PLUS, List.of(new Stiffener.Tile("cube0", Stiffener.Face.of(new Vec3i(3, 3, 3), Z_PLUS)),
				new Stiffener.Tile("cube0", Stiffener.Face.of(new Vec3i(11, 3, 3), Z_PLUS)))));
		assertEquals(List.of("plate 0: the LongPlate2's tile on cube0 at (11, 3, 6) quarter cells facing Z_PLUS finds no hole opening"),
				t.jointProblems());

		Structure u = new Structure(1);
		u.place("a", CUBE, Vec3i.ZERO, Rotation.IDENTITY);
		u.place("b", CUBE, new Vec3i(0, 0, 2), Rotation.IDENTITY);
		u.place("c", CUBE, new Vec3i(2, 0, 2), Rotation.IDENTITY);
		u.join("a", "b", Vec3i.ZERO, Z_PLUS, JointKind.ROTATING_PLAIN);
		u.join("b", "c", new Vec3i(0, 0, 2), X_PLUS, JointKind.FIXED);
		// on b's face toward a, where the turn plate is: a cross pocket cannot stand in for it
		u.addPlate(new FlatPlate(Direction.Z_MINUS, List.of(new Stiffener.Tile("b", Stiffener.Face.of(new Vec3i(3, 3, 11), Direction.Z_MINUS)),
				new Stiffener.Tile("c", Stiffener.Face.of(new Vec3i(11, 3, 11), Direction.Z_MINUS)))));
		assertEquals(List.of("plate 0: the FlatPlateTWO's tile on b at (3, 3, 8) quarter cells facing Z_MINUS cannot stand in for joint 0's plate there"
				.replace("FlatPlateTWO", "LongPlate2")), u.jointProblems());

		assertThrows(UnsupportedOperationException.class, () -> new JointRecipes(CSG, 0.5, RES).flatPlate(FlatPlate.Shape.TWO));
		Structure half = new Structure(0.5);
		half.place("cube0", new BasicBricks(CSG, 0.5, RES).bar(1, 1, 1), Vec3i.ZERO, Rotation.IDENTITY);
		half.addPlate(new FlatPlate(Z_PLUS, List.of(new Stiffener.Tile("cube0", Stiffener.Face.of(new Vec3i(3, 3, 3), Z_PLUS)),
				new Stiffener.Tile("cube0", Stiffener.Face.of(new Vec3i(11, 3, 3), Z_PLUS)))));
		assertTrue(half.jointProblems().contains("the flat plates are made for the 16 mm grid only, not for 8.0 mm"), half.jointProblems().toString());
	}

	/** Tiles that make no shape, or face two ways, are no flat plate; a placed part may not take a plate's names. */
	@Test
	void tilesThatMakeNoShapeAreRefused()
	{
		Stiffener.Tile a = new Stiffener.Tile("p", Stiffener.Face.of(new Vec3i(3, 3, 3), Z_PLUS));
		assertThrows(IllegalArgumentException.class, () -> new FlatPlate(Z_PLUS, List.of(a, new Stiffener.Tile("p", Stiffener.Face.of(new Vec3i(7, 3, 3), Z_PLUS)))));
		assertThrows(IllegalArgumentException.class, () -> new FlatPlate(Z_PLUS, List.of(a, new Stiffener.Tile("p", Stiffener.Face.of(new Vec3i(11, 11, 3), Z_PLUS)))));
		assertThrows(IllegalArgumentException.class, () -> new FlatPlate(Z_PLUS, List.of(a, new Stiffener.Tile("p", Stiffener.Face.of(new Vec3i(11, 3, 3), Y_PLUS)))));
		Structure s = new Structure(1);
		assertThrows(IllegalArgumentException.class, () -> s.place("plate 0: LongPlate2", CUBE, Vec3i.ZERO, Rotation.IDENTITY));
	}
}
