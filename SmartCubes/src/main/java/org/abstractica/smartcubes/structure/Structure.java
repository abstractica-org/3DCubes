package org.abstractica.smartcubes.structure;

import org.abstractica.javacsg.Geometry3D;
import org.abstractica.smartcubes.base.MadePart;
import org.abstractica.smartcubes.base.connection.ConnectionPoint;
import org.abstractica.smartcubes.base.connection.Direction;
import org.abstractica.smartcubes.base.connection.Kind;
import org.abstractica.smartcubes.baseline.ShapeCheck;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * A structure (PLAN.md, "The model behind phases 7–9", layer 2): structural parts placed in grid cells
 * ({@link Placement}), joined by {@link Joint}s. It is described in cells and quarter cells; millimetres come only
 * from the grid size, {@link #cellSize()} = 16 · scale. Its parts must be made at the same scale.
 * <p>
 * The {@link JointRecipes} turn each joint into clickers and plates; {@link #rule} puts every part's points into a
 * {@link JointRule}, and {@link #check} reports what is wrong: a joint whose holes are not where it says, a
 * rotating joint that another join holds still (its two parts end up in one rigid body) or that a loop of rotating
 * joints locks ({@link JointRule#lockedByLoop}), and two parts that take up the same space ({@link #overlaps}).
 */
public final class Structure
{
	/** Shared volume (mm³) below this is the backend's rounding where two faces touch, not an overlap. */
	private static final double OVERLAP_LIMIT = 1e-6;

	private final double scale;
	private final List<Placement> placements = new ArrayList<>();
	private final List<Joint> joints = new ArrayList<>();

	public Structure(double scale)
	{
		this.scale = scale;
	}

	public double scale()
	{
		return scale;
	}

	/** The grid size: 16 mm at scale 1. */
	public double cellSize()
	{
		return 16 * scale;
	}

	/** The lattice step of connection points and recipe parts: a quarter cell, 4 mm at scale 1. */
	public double quarter()
	{
		return cellSize() / 4;
	}

	/** Places a part; its name must be its own, and not one a joint's parts could have ({@link #jointPrefix}). */
	public Placement place(String name, MadePart part, Vec3i cell, Rotation rotation)
	{
		if (name.matches("joint \\d+: .*"))
		{
			throw new IllegalArgumentException("The name " + name + " is kept for a joint's own parts");
		}
		for (Placement p : placements)
		{
			if (p.name().equals(name))
			{
				throw new IllegalArgumentException("Two parts named " + name);
			}
		}
		Placement p = new Placement(name, part, cell, rotation);
		placements.add(p);
		return p;
	}

	public Joint join(String a, String b, Vec3i cell, Direction toward, JointKind kind)
	{
		placement(a);
		placement(b);
		if (a.equals(b))
		{
			throw new IllegalArgumentException("A joint needs two parts: " + a);
		}
		Joint j = new Joint(a, b, cell, toward, kind);
		joints.add(j);
		return j;
	}

	public List<Placement> placements()
	{
		return List.copyOf(placements);
	}

	public List<Joint> joints()
	{
		return List.copyOf(joints);
	}

	public Placement placement(String name)
	{
		for (Placement p : placements)
		{
			if (p.name().equals(name))
			{
				return p;
			}
		}
		throw new IllegalArgumentException("No part named " + name);
	}

	/** The parts the recipe adds for joint {@code i}, each name prefixed "joint i: ". */
	public List<PlacedPart> jointParts(int i, JointRecipes recipes)
	{
		if (recipes.scale() != scale)
		{
			throw new IllegalArgumentException("Recipes at scale " + recipes.scale() + " for a structure at " + scale);
		}
		List<PlacedPart> parts = new ArrayList<>();
		for (PlacedPart p : recipes.parts(joints.get(i)))
		{
			parts.add(p.named(jointPrefix(i) + p.name()));
		}
		return parts;
	}

	public static String jointPrefix(int i)
	{
		return "joint " + i + ": ";
	}

	/** Every part: the placed ones, then each joint's. */
	public List<PlacedPart> parts(JointRecipes recipes)
	{
		List<PlacedPart> all = new ArrayList<>();
		for (Placement p : placements)
		{
			all.add(p.placed());
		}
		for (int i = 0; i < joints.size(); i++)
		{
			all.addAll(jointParts(i, recipes));
		}
		return all;
	}

	/** A joint rule holding every part's points, named as in {@link #parts}. */
	public JointRule rule(JointRecipes recipes)
	{
		JointRule rule = new JointRule();
		for (PlacedPart p : parts(recipes))
		{
			rule.place(p.name(), p.points(quarter()));
		}
		return rule;
	}

	/**
	 * Every two parts whose solids share volume, one line each: placed parts and the joints' own. Measured on the shapes
	 * themselves, so it needs the Manifold backend. A snap fit that is squeezed in as designed must come out at zero
	 * too, and the recipes' do. Make the parts at an angular resolution of 32 or finer: a coarse dimple's flat
	 * sides cut inside the ball that clears the real round one, and report an overlap that is not there.
	 */
	public List<String> overlaps(JointRecipes recipes)
	{
		List<PlacedPart> parts = parts(recipes);
		List<Geometry3D> solids = new ArrayList<>();
		for (PlacedPart p : parts)
		{
			solids.add(p.solid(recipes.csg(), quarter()));
		}
		List<String> found = new ArrayList<>();
		for (int i = 0; i < parts.size(); i++)
		{
			for (int k = i + 1; k < parts.size(); k++)
			{
				double shared = ShapeCheck.volume(recipes.csg().intersection3D(solids.get(i), solids.get(k)));
				if (shared > OVERLAP_LIMIT)
				{
					found.add(String.format(Locale.ROOT, "%s and %s overlap by %.3g mm³", parts.get(i).name(), parts.get(k).name(), shared));
				}
			}
		}
		return found;
	}

	/** What is wrong with the structure, one line each; empty when nothing is. */
	public List<String> check(JointRecipes recipes)
	{
		List<String> problems = new ArrayList<>(jointProblems());
		if (!problems.isEmpty())
		{
			return problems;
		}
		JointRule rule = rule(recipes);
		int[] body = rule.bodies();
		List<int[]> pairs = new ArrayList<>();
		for (Joint j : joints)
		{
			pairs.add(new int[] {rule.index(j.a()), rule.index(j.b())});
		}
		List<Boolean> lockedByLoop = rule.lockedByLoop(pairs);
		for (int i = 0; i < joints.size(); i++)
		{
			Joint j = joints.get(i);
			if (j.rotating() && body[rule.index(j.a())] == body[rule.index(j.b())])
			{
				problems.add("joint " + i + " (" + j.kind() + ", " + j.a() + " to " + j.b()
						+ ") cannot turn: another join holds " + j.a() + " and " + j.b() + " in one rigid body");
			}
			else if (j.rotating() && lockedByLoop.get(i))
			{
				problems.add("joint " + i + " (" + j.kind() + ", " + j.a() + " to " + j.b()
						+ ") cannot turn: it is in a loop of turning joints that locks");
			}
		}
		problems.addAll(overlaps(recipes));
		return problems;
	}

	/** Each joint whose holes are not there ({@code a}'s opening on its face toward {@code b}, and {@code b}'s back), and each bearing joint on another grid than 16 mm (the bought bearing does not scale). */
	public List<String> jointProblems()
	{
		List<String> problems = new ArrayList<>();
		for (int i = 0; i < joints.size(); i++)
		{
			Joint j = joints.get(i);
			if (j.kind() == JointKind.ROTATING_BEARING && scale != JointRecipes.BEARING_SCALE)
			{
				problems.add("joint " + i + ": the bearing joint is made for the 16 mm grid only, not for " + cellSize() + " mm");
			}
			if (!hasHole(j.a(), j.faceA(), j.toward()))
			{
				problems.add("joint " + i + ": " + j.a() + " has no hole opening at " + j.faceA() + " quarter cells facing " + j.toward());
			}
			if (!hasHole(j.b(), j.faceB(), j.toward().opposite()))
			{
				problems.add("joint " + i + ": " + j.b() + " has no hole opening at " + j.faceB() + " quarter cells facing "
						+ j.toward().opposite());
			}
		}
		return problems;
	}

	private boolean hasHole(String name, Vec3i at, Direction facing)
	{
		double q = quarter();
		ConnectionPoint want = new ConnectionPoint(Kind.HOLE, q * at.x(), q * at.y(), q * at.z(), facing, null);
		for (ConnectionPoint p : placement(name).placed().points(q))
		{
			if (p.kind() == Kind.HOLE && p.direction() == facing && near(p.x(), want.x()) && near(p.y(), want.y()) && near(p.z(), want.z()))
			{
				return true;
			}
		}
		return false;
	}

	private static boolean near(double u, double v)
	{
		return Math.abs(u - v) < 1e-6;
	}
}
