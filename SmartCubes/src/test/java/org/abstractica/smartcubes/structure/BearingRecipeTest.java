package org.abstractica.smartcubes.structure;

import org.abstractica.javacsg.JavaCSG;
import org.abstractica.javacsg.JavaCSGFactory;
import org.abstractica.smartcubes.base.MadePart;
import org.abstractica.smartcubes.base.bricks.BasicBricks;
import org.abstractica.smartcubes.base.connection.ConnectionPoint;
import org.abstractica.smartcubes.base.connection.Direction;
import org.abstractica.smartcubes.base.connection.Kind;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * The bearing joint's recipe, proved on the two bars of {@link JointRecipesTest}, joined along each axis, both ways, at
 * each quarter turn. Scale 1 only: the bearing is bought, so the recipe is for the 16 mm grid. The expected heights are
 * written here from the parts' drawings: along the joint's axis, 0 is A's face and 8 mm is B's.
 */
class BearingRecipeTest
{
	private static final JavaCSG CSG = JavaCSGFactory.createManifold();
	private static final int RES = 32;
	private static final String A = "bar A", B = "bar B", J = Structure.jointPrefix(0);
	private static final String PLATE_A = J + "bearing plate on " + A, PLATE_B = J + "bearing plate on " + B,
			INSERT_A = J + "free insert in " + A, INSERT_B = J + "free insert in " + B, BEARING = J + "thrust bearing",
			X = Structure.axlePrefix(0), FAR_PLATE_A = X + "bearing plate on " + A + "'s far face",
			FAR_PLATE_B = X + "bearing plate on " + B + "'s far face", FAR_BEARING_A = X + "thrust bearing on " + A + "'s far face",
			FAR_BEARING_B = X + "thrust bearing on " + B + "'s far face", AXLE = X + "axle";
	private static final MadePart BAR_A = new BasicBricks(CSG, 1, RES).bar(2, 1, 3),
			BAR_B = new BasicBricks(CSG, 1, RES).bar(1, 2, 3);
	private static final JointRecipes RECIPES = new JointRecipes(CSG, 1, RES);

	static List<Arguments> cases()
	{
		List<Arguments> all = new ArrayList<>();
		for (Direction d : Direction.values())
		{
			for (int q = 0; q < 4; q++)
			{
				all.add(Arguments.of(d, q));
			}
		}
		return all;
	}

	private static Structure twoBars(Direction d, int q)
	{
		Structure s = new Structure(1);
		s.place(A, BAR_A, Vec3i.ZERO, Rotation.zTo(d.opposite()));
		s.place(B, BAR_B, Vec3i.of(d).times(2), Rotation.about(d, q).after(Rotation.zTo(d)));
		s.join(A, B, Vec3i.ZERO, d, JointKind.ROTATING_BEARING);
		return s;
	}

	/** Every point of every part the recipe adds, as "kind at height, facing B or A", but for the balls across the axis. */
	private static List<String> along(PlacedPart p, Direction d)
	{
		List<String> found = new ArrayList<>();
		for (ConnectionPoint c : p.points(4))
		{
			double[] v = {c.x() - 12, c.y() - 12, c.z() - 12};
			double t = v[0] * d.x + v[1] * d.y + v[2] * d.z;
			double across = Math.sqrt(v[0] * v[0] + v[1] * v[1] + v[2] * v[2] - t * t);
			assertEquals(c.kind() == Kind.BALL ? 8 * Math.sqrt(2) : 0, across, 1e-5, p.name() + ": " + c);
			assertTrue(c.direction() == d || c.direction() == d.opposite(), p.name() + ": " + c);
			found.add(c.kind() + " " + Math.round((t - 12) * 10) / 10.0 + (c.direction() == d ? " to B" : " to A"));
		}
		return found.stream().sorted().toList();
	}

	@ParameterizedTest(name = "toward {0}, quarter turn {1}")
	@MethodSource("cases")
	void recipeLandsOnTheGridAndTouchesAsItsStackSays(Direction d, int q)
	{
		Structure s = twoBars(d, q);
		assertEquals(List.of(), s.jointProblems());
		Map<String, List<String>> found = new TreeMap<>();
		List<PlacedPart> added = new ArrayList<>(s.jointParts(0, RECIPES));
		added.addAll(s.axleParts(0, RECIPES));
		for (PlacedPart p : added)
		{
			found.put(p.name(), along(p, d));
		}
		Map<String, List<String>> want = new TreeMap<>();
		want.put(PLATE_A, List.of("BALL 0.0 to A", "BALL 0.0 to A", "BALL 0.0 to A", "BALL 0.0 to A", "BEARING_SEAT 1.4 to B", "INSERT_POCKET 0.0 to A"));
		want.put(PLATE_B, List.of("BALL 8.0 to B", "BALL 8.0 to B", "BALL 8.0 to B", "BALL 8.0 to B", "BEARING_SEAT 6.6 to A", "INSERT_POCKET 8.0 to B"));
		want.put(INSERT_A, List.of("AXLE_HOLE -3.0 to A", "AXLE_HOLE 1.4 to B", "INSERT_BOSS 0.0 to A", "INSERT_KEY 0.0 to B"));
		want.put(INSERT_B, List.of("AXLE_HOLE 11.0 to B", "AXLE_HOLE 6.6 to A", "INSERT_BOSS 8.0 to B", "INSERT_KEY 8.0 to A"));
		want.put(BEARING, List.of("AXLE_HOLE 1.5 to A", "AXLE_HOLE 6.5 to B", "BEARING 1.5 to A", "BEARING 6.5 to B"));
		// the axle (Tog's ruling, 2026-12-13): A and B are each three cells (56 mm) along the axis, so their far faces are at
		// -56 and 64; a plate and a bearing on each, the head on A's far bearing, the snap lip 0.4 mm past B's
		want.put(FAR_PLATE_A, List.of("BALL -56.0 to B", "BALL -56.0 to B", "BALL -56.0 to B", "BALL -56.0 to B", "BEARING_SEAT -57.4 to A", "INSERT_POCKET -56.0 to B"));
		want.put(FAR_PLATE_B, List.of("BALL 64.0 to A", "BALL 64.0 to A", "BALL 64.0 to A", "BALL 64.0 to A", "BEARING_SEAT 65.4 to B", "INSERT_POCKET 64.0 to A"));
		want.put(FAR_BEARING_A, List.of("AXLE_HOLE -57.4 to B", "AXLE_HOLE -62.4 to A", "BEARING -57.4 to B", "BEARING -62.4 to A"));
		want.put(FAR_BEARING_B, List.of("AXLE_HOLE 65.4 to A", "AXLE_HOLE 70.4 to B", "BEARING 65.4 to A", "BEARING 70.4 to B"));
		want.put(AXLE, List.of("AXLE_HEAD -62.4 to B", "AXLE_SNAP 70.8 to A"));
		assertEquals(want, found);

		Map<String, Integer> touch = new TreeMap<>();
		touch(touch, A, PLATE_A, 4); // balls in dimples
		touch(touch, B, PLATE_B, 4);
		touch(touch, A, INSERT_A, 1); // boss in hole
		touch(touch, B, INSERT_B, 1);
		touch(touch, PLATE_A, INSERT_A, 1); // key in cross pocket
		touch(touch, PLATE_B, INSERT_B, 1);
		touch(touch, PLATE_A, BEARING, 1); // ring in seat
		touch(touch, PLATE_B, BEARING, 1);
		touch(touch, A, FAR_PLATE_A, 4);
		touch(touch, B, FAR_PLATE_B, 4);
		touch(touch, FAR_PLATE_A, FAR_BEARING_A, 1);
		touch(touch, FAR_PLATE_B, FAR_BEARING_B, 1);
		touch(touch, AXLE, FAR_BEARING_A, 1); // head on the bearing
		touch(touch, AXLE, FAR_BEARING_B, 1); // snap lip behind the other
		assertEquals(touch, JointRecipesTest.contacts(s.rule(RECIPES)));
	}

	private static void touch(Map<String, Integer> m, String x, String y, int count)
	{
		m.put(x.compareTo(y) < 0 ? x + "|" + y : y + "|" + x, count);
	}

	/** Each plate and insert is held to its own bar; the two bars, the three bearings and the axle turn about the joint's axis. */
	@ParameterizedTest(name = "toward {0}, quarter turn {1}")
	@MethodSource("cases")
	void theBarsTurnOnTheBearing(Direction d, int q)
	{
		Structure s = twoBars(d, q);
		JointRule rule = s.rule(RECIPES);
		assertEquals(List.of(), s.check(RECIPES), rule.describe());
		int[] body = rule.bodies();
		for (String[] held : new String[][] {{A, PLATE_A}, {A, INSERT_A}, {B, PLATE_B}, {B, INSERT_B}, {A, FAR_PLATE_A}, {B, FAR_PLATE_B}})
		{
			assertEquals(body[rule.index(held[0])], body[rule.index(held[1])], rule.describe());
		}
		JointRule.Axis axis = new JointRule.Axis(d.x != 0 ? 0 : d.y != 0 ? 1 : 2, 12, 12);
		String[] free = {A, B, BEARING, FAR_BEARING_A, FAR_BEARING_B, AXLE};
		for (int i = 0; i < free.length; i++)
		{
			for (int k = i + 1; k < free.length; k++)
			{
				int x = rule.index(free[i]), y = rule.index(free[k]);
				assertNotEquals(body[x], body[y], free[i] + " and " + free[k] + "\n" + rule.describe());
				assertEquals(axis, rule.turnAxisBetween(x, y), free[i] + " and " + free[k] + "\n" + rule.describe());
			}
		}
	}

	@Test
	void anotherGridSizeIsRefused()
	{
		JointRecipes half = new JointRecipes(CSG, 0.5, RES);
		Joint j = new Joint(A, B, Vec3i.ZERO, Direction.Z_PLUS, JointKind.ROTATING_BEARING);
		assertThrows(UnsupportedOperationException.class, () -> half.parts(j));
	}
}
