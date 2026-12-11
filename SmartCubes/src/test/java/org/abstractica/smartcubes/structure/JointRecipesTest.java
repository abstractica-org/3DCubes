package org.abstractica.smartcubes.structure;

import org.abstractica.javacsg.JavaCSG;
import org.abstractica.javacsg.JavaCSGFactory;
import org.abstractica.smartcubes.base.MadePart;
import org.abstractica.smartcubes.base.bricks.BasicBricks;
import org.abstractica.smartcubes.base.connection.ConnectionPoint;
import org.abstractica.smartcubes.base.connection.Direction;
import org.abstractica.smartcubes.base.connection.Kind;
import org.abstractica.smartcubes.baseline.Measure;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * The two recipes (fixed, rotating plain), each proved on a structure of two bars joined along each of the three
 * axes, both ways, at each of the four quarter turns, at scale 1 and 0.5 (PLAN.md phase 8: "a test per recipe
 * proves that it lands on the grid and does what its kind says").
 * <p>
 * The structure: bar A ({@code bar(2, 1, 3)}) in cell (0, 0, 0), turned by {@code zTo(-d)} so the -z face of its
 * first cell faces d; bar B ({@code bar(1, 2, 3)}) in cell 2 · d, turned by {@code zTo(d)} and then q quarter turns
 * about d, so the -z face of its first cell faces back at A. Neither bar is a cube, so each quarter turn leaves B
 * somewhere else. The joint runs from A's cell (0, 0, 0) toward d: its axis through (12, 12, 12) · scale mm, A's
 * face 12 · scale mm along it, B's face 20 · scale mm along it, the half cell (8 · scale mm) between them.
 */
class JointRecipesTest
{
	private static final JavaCSG CSG = JavaCSGFactory.createManifold();
	private static final int RES = 32;
	private static final String A = "bar A", B = "bar B";

	private static final Map<Double, MadePart> BARS_A = new HashMap<>(), BARS_B = new HashMap<>();
	private static final Map<Double, JointRecipes> RECIPES = new HashMap<>();
	private static final Map<String, double[][]> BOXES = new HashMap<>();

	static List<Arguments> cases()
	{
		List<Arguments> all = new ArrayList<>();
		for (JointKind kind : new JointKind[] {JointKind.FIXED, JointKind.ROTATING_PLAIN})
		{
			for (double scale : new double[] {1.0, 0.5})
			{
				for (Direction d : Direction.values())
				{
					for (int q = 0; q < 4; q++)
					{
						all.add(Arguments.of(kind, scale, d, q));
					}
				}
			}
		}
		return all;
	}

	private static synchronized JointRecipes recipes(double scale)
	{
		return RECIPES.computeIfAbsent(scale, s -> new JointRecipes(CSG, s, RES));
	}

	private static synchronized Structure twoBars(JointKind kind, double scale, Direction d, int q)
	{
		MadePart a = BARS_A.computeIfAbsent(scale, s -> new BasicBricks(CSG, s, RES).bar(2, 1, 3));
		MadePart b = BARS_B.computeIfAbsent(scale, s -> new BasicBricks(CSG, s, RES).bar(1, 2, 3));
		Structure s = new Structure(scale);
		s.place(A, a, Vec3i.ZERO, Rotation.zTo(d.opposite()));
		s.place(B, b, Vec3i.of(d).times(2), Rotation.about(d, q).after(Rotation.zTo(d)));
		s.join(A, B, Vec3i.ZERO, d, kind);
		return s;
	}

	private static int along(Direction d)
	{
		return d.x != 0 ? 0 : d.y != 0 ? 1 : 2;
	}

	private static double coord(ConnectionPoint p, int axis)
	{
		return axis == 0 ? p.x() : axis == 1 ? p.y() : p.z();
	}

	private static boolean onLattice(double v, double step, double from)
	{
		double k = (v - from) / step;
		return Math.abs(k - Math.round(k)) < 1e-9;
	}

	/**
	 * (a) Every part lands on the grid: the bars' points on the quarter-cell lattice and their holes on cell
	 * centres; the joint's holes where it says; each recipe part's points on the lattice, on the axis or the two
	 * faces or the middle; each plate filling exactly its quarter of the half cell, within the bar's face; and the
	 * parts touching exactly as the recipe's stack says.
	 */
	@ParameterizedTest(name = "{0} at scale {1}, toward {2}, quarter turn {3}")
	@MethodSource("cases")
	void recipeLandsOnTheGrid(JointKind kind, double scale, Direction d, int q) throws IOException
	{
		Structure s = twoBars(kind, scale, d, q);
		double quarter = 4 * scale, cell = 16 * scale;
		assertEquals(quarter, s.quarter());
		assertEquals(List.of(), s.jointProblems());
		for (Placement p : s.placements())
		{
			for (ConnectionPoint c : p.placed().points(quarter))
			{
				assertTrue(c.onLattice(quarter), p.name() + ": " + c);
				if (c.kind() == Kind.HOLE)
				{
					int ax = along(c.direction());
					for (int k = 1; k <= 2; k++)
					{
						assertTrue(onLattice(coord(c, (ax + k) % 3), cell, 12 * scale), p.name() + "'s hole off a cell centre: " + c);
					}
				}
			}
		}

		int ax = along(d);
		int sign = d.x + d.y + d.z;
		double centre = 12 * scale, faceA = centre + sign * 12 * scale, middle = centre + sign * 16 * scale,
				faceB = centre + sign * 20 * scale;
		Joint j = s.joints().get(0);
		for (PlacedPart p : s.jointParts(0, recipes(scale)))
		{
			for (ConnectionPoint c : p.points(quarter))
			{
				assertTrue(c.onLattice(quarter), p.name() + ": " + c);
				double t = coord(c, ax);
				assertTrue(t == faceA || t == middle || t == faceB, p.name() + " has a point off the faces and the middle: " + c);
				if (c.kind() != Kind.BALL)
				{
					assertEquals(centre, coord(c, (ax + 1) % 3), p.name() + " off the axis: " + c);
					assertEquals(centre, coord(c, (ax + 2) % 3), p.name() + " off the axis: " + c);
				}
			}
			if (!p.name().endsWith("double clicker"))
			{
				// a plate fills its quarter of the half cell: from a's face to the middle, or the middle to b's face;
				// a square plate's balls (4 · scale mm across, half out of its face) reach 2 · scale mm on into the
				// bar's dimples
				double[][] box = box(p, quarter);
				boolean onA = p.name().endsWith("on " + A);
				double balls = p.name().contains("square plate") ? 2 * scale : 0;
				double face = onA ? faceA - sign * balls : faceB + sign * balls;
				double lo = Math.min(face, middle), hi = Math.max(face, middle);
				assertEquals(lo, box[0][ax], 1e-4, p.name() + " along the axis");
				assertEquals(hi, box[1][ax], 1e-4, p.name() + " along the axis");
				for (int k = 1; k <= 2; k++)
				{
					int across = (ax + k) % 3;
					assertTrue(box[0][across] >= centre - 12 * scale - 1e-4 && box[1][across] <= centre + 12 * scale + 1e-4,
							p.name() + " sticks out of the bar's face: " + box[0][across] + " to " + box[1][across]);
				}
			}
		}
		assertEquals(Vec3i.of(d).times(2), s.placement(B).cell());
		assertEquals(j.faceB(), j.faceA().plus(Vec3i.of(d).times(2)), "the joint takes two quarters, the half cell");

		String p = Structure.jointPrefix(0);
		Map<String, Integer> want = new TreeMap<>();
		want.put(A + "|" + p + "square plate on " + A, 4); // balls in dimples
		want.put(A + "|" + p + "double clicker", 1); // tip in hole
		want.put(B + "|" + p + "double clicker", 1);
		want.put(p + "double clicker|" + p + "square plate on " + A, 1); // base in cross pocket
		if (kind == JointKind.FIXED)
		{
			want.put(B + "|" + p + "square plate on " + B, 4);
			want.put(p + "double clicker|" + p + "square plate on " + B, 1);
		}
		else
		{
			want.put(p + "double clicker|" + p + "turn plate on " + B, 1); // base in round pocket; no balls
		}
		assertEquals(want, contacts(s.rule(recipes(scale))));
	}

	/**
	 * (b) By the joint rule, the fixed recipe makes one rigid body, and the plain rotating one lets B turn about the
	 * joint's axis while the clicker stays with A: the turning side is the one the turn plate lies on.
	 */
	@ParameterizedTest(name = "{0} at scale {1}, toward {2}, quarter turn {3}")
	@MethodSource("cases")
	void recipeDoesWhatItsKindSays(JointKind kind, double scale, Direction d, int q) throws IOException
	{
		Structure s = twoBars(kind, scale, d, q);
		JointRule rule = s.rule(recipes(scale));
		int[] body = rule.bodies();
		int a = rule.index(A), b = rule.index(B), clicker = rule.index(Structure.jointPrefix(0) + "double clicker");
		assertEquals(List.of(), s.check(recipes(scale)), rule.describe());
		if (kind == JointKind.FIXED)
		{
			for (int x : body)
			{
				assertEquals(body[a], x, "every part in one rigid body\n" + rule.describe());
			}
			return;
		}
		assertEquals(body[a], body[clicker], "the clicker is held to A\n" + rule.describe());
		assertEquals(body[a], body[rule.index(Structure.jointPrefix(0) + "square plate on " + A)], rule.describe());
		assertNotEquals(body[a], body[b], "B turns\n" + rule.describe());
		int ax = along(d);
		double c = 12 * scale;
		assertEquals(new JointRule.Axis(ax, c, c), rule.turnAxisBetween(a, b), rule.describe());
		// and the turn plate lies on B's side of the middle: the side that turns
		PlacedPart turnPlate = s.jointParts(0, recipes(scale)).get(2);
		assertTrue(turnPlate.name().endsWith("turn plate on " + B));
		int sign = d.x + d.y + d.z;
		double middle = c + sign * 16 * scale;
		double[][] box = box(turnPlate, 4 * scale);
		double towardB = sign > 0 ? box[0][ax] : -box[1][ax];
		assertEquals(sign * middle, towardB, 1e-4, "the turn plate starts at the middle and goes toward B");
	}

	/** The contacts found, counted per pair of parts. */
	static Map<String, Integer> contacts(JointRule rule)
	{
		Map<String, Integer> found = new TreeMap<>();
		for (JointRule.Contact c : rule.contacts())
		{
			String x = rule.name(c.a()), y = rule.name(c.b());
			found.merge(x.compareTo(y) < 0 ? x + "|" + y : y + "|" + x, 1, Integer::sum);
		}
		return found;
	}

	/** The placed part's bounding box [min, max] in mm, from its as-made mesh's box (measured once per part). */
	private static double[][] box(PlacedPart p, double quarter) throws IOException
	{
		double[][] made = madeBox(p.part());
		double[] min = {Double.MAX_VALUE, Double.MAX_VALUE, Double.MAX_VALUE};
		double[] max = {-Double.MAX_VALUE, -Double.MAX_VALUE, -Double.MAX_VALUE};
		for (int i = 0; i < 8; i++)
		{
			double[] t = p.rotation().apply(made[i & 1][0], made[(i >> 1) & 1][1], made[(i >> 2) & 1][2]);
			double[] o = {quarter * p.offset().x(), quarter * p.offset().y(), quarter * p.offset().z()};
			for (int k = 0; k < 3; k++)
			{
				min[k] = Math.min(min[k], t[k] + o[k]);
				max[k] = Math.max(max[k], t[k] + o[k]);
			}
		}
		return new double[][] {min, max};
	}

	private static synchronized double[][] madeBox(MadePart part) throws IOException
	{
		String key = part.name() + "@" + System.identityHashCode(part);
		double[][] box = BOXES.get(key);
		if (box == null)
		{
			Path f = Files.createTempFile("joint-recipe-", ".stl");
			try
			{
				CSG.saveSTL(f.toString(), part.shape());
				Measure.Stats st = Measure.measure(f);
				box = new double[][] {st.min(), st.max()};
				BOXES.put(key, box);
			}
			finally
			{
				Files.deleteIfExists(f);
			}
		}
		return box;
	}
}
