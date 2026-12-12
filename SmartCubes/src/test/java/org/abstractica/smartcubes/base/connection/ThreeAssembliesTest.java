package org.abstractica.smartcubes.base.connection;

import org.abstractica.javacsg.JavaCSG;
import org.abstractica.javacsg.JavaCSGFactory;
import org.abstractica.smartcubes.base.Clickers;
import org.abstractica.smartcubes.base.MadePart;
import org.abstractica.smartcubes.base.bricks.BasicBricks;
import org.abstractica.smartcubes.base.plates.PlatesOld;
import org.abstractica.smartcubes.structure.JointRule;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;

/**
 * Tog's three assemblies (PLAN.md, "The model behind phases 7–9", layer 4), built from the declared points only
 * and judged by the joint rule ({@link JointRule}):
 * <ol>
 * <li>bar | square plate | double clicker | square plate | bar: rigid;</li>
 * <li>the plate toward the upper bar swapped for the turn plate: that bar turns about the clicker's axis
 * relative to the rest;</li>
 * <li>case 2 with an inside corner plate whose balls sit in dimples of both bars: rigid.</li>
 * </ol>
 * The structure: the lower bar (4 by 1 by 1) lies along x with its top face at z = 0; the joint is its hole
 * at (12, 12); two 4 mm plates take z = 0 to 8 (the half cell every joint takes) and the upper bar (1 by 1 by 3)
 * stands on them, from z = 8 up. The square plate is the catalogue's {@code SinglePlate}
 * ({@code simplePlate(1, 1, false)}: one cross pocket, four balls); the turn plate is {@code TurnPlate}; the
 * corner is {@code InsideCornerPlate1x1}, its one wall on the lower bar's top face and the other on the upper
 * bar's +x face.
 */
class ThreeAssembliesTest
{
	private static final JavaCSG CSG = JavaCSGFactory.createManifold();
	private static final PlatesOld PLATES = new PlatesOld(CSG, 1.0, 32);
	private static final BasicBricks BRICKS = new BasicBricks(CSG, 1.0, 32);
	private static final MadePart SQUARE_PLATE = PLATES.simplePlatePart(1, 1, false, null);
	private static final MadePart TURN_PLATE = PLATES.turnPlatePart();
	private static final MadePart CORNER = PLATES.insideCornerPart(1, 1);
	private static final MadePart CLICKER = new Clickers(CSG, 1.0, 32).doubleBaseClicker(1, 1);

	private static final String LOWER = "lower bar", UPPER = "upper bar";

	/** Lower bar, lower square plate, clicker; then the upper plate (square or turn) and the upper bar. */
	private static JointRule joint(boolean turnPlate)
	{
		JointRule s = new JointRule(CSG);
		s.place(LOWER, BRICKS.bar(4, 1, 1), CSG.translate3D(0, 0, -24));
		// as made the plate's balls face +z on top and its pocket -z below: turned over, its balls go down
		// into the lower bar's dimples and its pocket opens upward at z = 4
		s.place("lower square plate", SQUARE_PLATE, CSG.rotate3DX(CSG.degrees(180)), CSG.translate3D(0, 24, 4));
		s.place("double clicker", CLICKER, CSG.translate3D(12, 12, 4));
		if (turnPlate)
		{
			// as made its pocket opens upward at z = 4: turned over, it opens downward at z = 4
			s.place("turn plate", TURN_PLATE, CSG.rotate3DX(CSG.degrees(180)), CSG.translate3D(12, 12, 8));
		}
		else
		{
			s.place("upper square plate", SQUARE_PLATE, CSG.translate3D(0, 0, 4));
		}
		s.place(UPPER, BRICKS.bar(1, 1, 3), CSG.translate3D(0, 0, 8));
		return s;
	}

	private static int index(JointRule s, String name)
	{
		for (int i = 0; ; i++)
		{
			if (s.name(i).equals(name))
			{
				return i;
			}
		}
	}

	@Test
	void case1_barSquarePlateDoubleClickerSquarePlateBar_isRigid()
	{
		JointRule s = joint(false);
		assertContacts(s, Map.of(
				"lower bar|lower square plate", 4, // balls in dimples
				"lower bar|double clicker", 1, // tip in hole
				"lower square plate|double clicker", 1, // base in cross pocket
				"double clicker|upper square plate", 1,
				"double clicker|upper bar", 1,
				"upper square plate|upper bar", 4));
		System.out.println(s.describe());
		int[] body = s.bodies();
		assertEquals(body[index(s, LOWER)], body[index(s, UPPER)], s.describe());
		for (int b : body)
		{
			assertEquals(body[0], b, "every part in one rigid body\n" + s.describe());
		}
	}

	@Test
	void case2_turnPlateTowardTheUpperBar_upperBarTurnsAboutTheClickerAxis()
	{
		JointRule s = joint(true);
		assertContacts(s, Map.of(
				"lower bar|lower square plate", 4,
				"lower bar|double clicker", 1,
				"lower square plate|double clicker", 1,
				"double clicker|turn plate", 1, // base in round pocket; the turn plate has no balls
				"double clicker|upper bar", 1));
		System.out.println(s.describe());
		int[] body = s.bodies();
		int lower = body[index(s, LOWER)], upper = body[index(s, UPPER)];
		assertNotEquals(lower, upper, s.describe());
		assertEquals(lower, body[index(s, "lower square plate")], s.describe());
		assertEquals(lower, body[index(s, "double clicker")], s.describe());
		List<JointRule.Contact> between = s.between(body, s.contacts()).get(List.of(Math.min(lower, upper), Math.max(lower, upper)));
		assertEquals(new JointRule.Axis(2, 12, 12), JointRule.turnAxis(between), s.describe());
	}

	@Test
	void case3_case2WithACornerPlateOnBothBars_isRigid()
	{
		JointRule s = joint(true);
		// as made the corner's walls stand on the edge x = y = 0 with balls facing -x and -y; turned 90° about x,
		// the -y wall lies on the lower bar's top face (balls facing -z) and the -x wall stands against the
		// upper bar's +x face; moved to x = 24
		s.place("inside corner", CORNER, CSG.rotate3DX(CSG.degrees(90)), CSG.translate3D(24, 24, 0));
		assertContacts(s, Map.of(
				"lower bar|lower square plate", 4,
				"lower bar|double clicker", 1,
				"lower square plate|double clicker", 1,
				"double clicker|turn plate", 1,
				"double clicker|upper bar", 1,
				"lower bar|inside corner", 4,
				"upper bar|inside corner", 4));
		System.out.println(s.describe());
		int[] body = s.bodies();
		assertEquals(body[index(s, LOWER)], body[index(s, UPPER)], s.describe());
	}

	/** The contacts found, counted per pair of parts, are exactly the expected ones. */
	private static void assertContacts(JointRule s, Map<String, Integer> expected)
	{
		Map<String, Integer> found = new java.util.TreeMap<>();
		for (JointRule.Contact c : s.contacts())
		{
			found.merge(s.name(c.a()) + "|" + s.name(c.b()), 1, Integer::sum);
		}
		assertEquals(new java.util.TreeMap<>(expected), found);
	}
}
