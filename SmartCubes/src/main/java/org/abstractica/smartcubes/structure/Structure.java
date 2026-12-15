package org.abstractica.smartcubes.structure;

import org.abstractica.javacsg.Geometry3D;
import org.abstractica.smartcubes.base.MadePart;
import org.abstractica.smartcubes.base.connection.ConnectionPoint;
import org.abstractica.smartcubes.base.connection.Direction;
import org.abstractica.smartcubes.base.connection.Kind;
import org.abstractica.smartcubes.baseline.ShapeCheck;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

/**
 * A structure (PLAN.md, "The model behind phases 7–9", layer 2): structural parts placed in grid cells
 * ({@link Placement}), joined by {@link Joint}s. It is described in cells and quarter cells; millimetres come only
 * from the grid size, {@link #cellSize()} = 16 · scale. Its parts must be made at the same scale.
 * <p>
 * The {@link JointRecipes} turn each joint, with its chosen stiffening plates ({@link #stiffen}), into clickers and plates,
 * and each flat plate over several joints ({@link #addPlate}, {@link FlatPlate}; {@link PlateChooser} chooses them) into
 * the plate and its base clickers; {@link #rule} puts every part's points into a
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
	private final List<FlatPlate> plates = new ArrayList<>();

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

	/**
	 * Places a part; its name must be its own, and not one a joint's or a flat plate's parts could have ({@link #jointPrefix},
	 * {@link #platePrefix}).
	 */
	public Placement place(String name, MadePart part, Vec3i cell, Rotation rotation)
	{
		if (name.matches("(joint|plate) \\d+: .*"))
		{
			throw new IllegalArgumentException("The name " + name + " is kept for a joint's or a flat plate's own parts");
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

	/** Adds a stiffening plate to joint {@code i}; {@link #stiffenersThatFit} lists those there is room for. */
	public void stiffen(int i, Stiffener s)
	{
		joints.set(i, joints.get(i).with(s));
	}

	/**
	 * The stiffening plates there is room for round joint {@code i} as the structure stands ("where the layout allows"):
	 * each alone, so two from the list may still be in each other's way. Their tiles find their holes and dimples, share
	 * only faces they can ({@link #jointProblems}) and overlap nothing. None for a rotating joint, which any of them
	 * would hold still. Measured on the shapes, as {@link #overlaps} is, with the same need for fine parts.
	 */
	public List<Stiffener> stiffenersThatFit(int i, JointRecipes recipes)
	{
		List<Stiffener> fit = new ArrayList<>();
		Joint j = joints.get(i);
		if (j.rotating())
		{
			return fit;
		}
		int before = jointProblems().size();
		for (Stiffener s : Stiffener.around(j.toward()))
		{
			Structure with = copy();
			with.stiffen(i, s);
			if (with.jointProblems().size() > before)
			{
				continue;
			}
			Set<String> added = new HashSet<>();
			for (PlacedPart p : recipes.stiffenerParts(j, s, with.jointFaces()))
			{
				added.add(jointPrefix(i) + p.name());
			}
			if (with.overlaps(recipes, added).isEmpty())
			{
				fit.add(s);
			}
		}
		return fit;
	}

	/**
	 * Adds a flat plate lying over several joints ({@link FlatPlate}); {@link PlateChooser} lists and chooses those there is
	 * room for. Returns its number k: its parts are named "plate k: ...".
	 */
	public int addPlate(FlatPlate plate)
	{
		plates.add(plate);
		return plates.size() - 1;
	}

	public List<FlatPlate> plates()
	{
		return List.copyOf(plates);
	}

	/** A copy with the same parts, joints and plates, to try something on. */
	public Structure copy()
	{
		Structure c = new Structure(scale);
		c.placements.addAll(placements);
		c.joints.addAll(joints);
		c.plates.addAll(plates);
		return c;
	}

	/** Every face a joint takes. */
	Set<Stiffener.Face> jointFaces()
	{
		Set<Stiffener.Face> faces = new HashSet<>();
		for (Joint j : joints)
		{
			faces.addAll(JointRecipes.faces(j));
		}
		return faces;
	}

	/** Every face under a stiffening plate's tile, with that tile's pocket. */
	private Map<Stiffener.Face, Kind> tiles()
	{
		Map<Stiffener.Face, Kind> tiles = new HashMap<>();
		for (Joint j : joints)
		{
			for (Stiffener s : j.stiffeners())
			{
				for (Stiffener.Tile t : s.tiles(j))
				{
					tiles.put(t.face(), s.shape().pocket);
				}
			}
		}
		for (FlatPlate p : plates)
		{
			for (Stiffener.Tile t : p.tiles())
			{
				tiles.put(t.face(), Kind.CROSS_POCKET);
			}
		}
		return tiles;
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

	/**
	 * The parts the recipe adds for joint {@code i} and its stiffening plates, each name prefixed "joint i: ". A joint's
	 * own plate is left out where a stiffening plate (of any joint) stands in for it.
	 */
	public List<PlacedPart> jointParts(int i, JointRecipes recipes)
	{
		if (recipes.scale() != scale)
		{
			throw new IllegalArgumentException("Recipes at scale " + recipes.scale() + " for a structure at " + scale);
		}
		List<PlacedPart> parts = new ArrayList<>();
		Joint j = joints.get(i);
		for (PlacedPart p : recipes.parts(j, tiles()))
		{
			parts.add(p.named(jointPrefix(i) + p.name()));
		}
		if (j.kind() == JointKind.ROTATING_BEARING)
		{
			axleEnds(j).ifPresent(ends -> recipes.axleParts(j, ends).forEach(p -> parts.add(p.named(jointPrefix(i) + p.name()))));
		}
		Set<Stiffener.Face> jointFaces = jointFaces();
		for (Stiffener s : j.stiffeners())
		{
			for (PlacedPart p : recipes.stiffenerParts(j, s, jointFaces))
			{
				parts.add(p.named(jointPrefix(i) + p.name()));
			}
		}
		return parts;
	}

	/**
	 * Where bearing joint {@code j}'s axle leaves its two parts ({@link JointRecipes#axleParts}): the nearest hole opening of
	 * {@code a} behind its face toward {@code b} on the joint's axis, facing away from {@code b}, and the same of {@code b}
	 * beyond its face. Empty when either part has none there, or when no axle is long enough for the two by a whole length
	 * ({@link JointRecipes#axleLength}); {@link #jointProblems} says which. That the hole runs clear all the way is the
	 * overlap check's ({@link #overlaps}): the axle's solid passes through both parts.
	 */
	public Optional<JointRecipes.AxleEnds> axleEnds(Joint j)
	{
		Vec3i atA = farOpening(j.a(), j.faceA(), j.toward().opposite()), atB = farOpening(j.b(), j.faceB(), j.toward());
		if (atA == null || atB == null || JointRecipes.axleLength(quarter() * atB.minus(atA).dot(Vec3i.of(j.toward()))).isEmpty())
		{
			return Optional.empty();
		}
		return Optional.of(new JointRecipes.AxleEnds(atA, atB));
	}

	/** The nearest hole opening of the part on the line from {@code face} going {@code away}, past {@code face}, facing {@code away}; null if none. */
	private Vec3i farOpening(String name, Vec3i face, Direction away)
	{
		double q = quarter();
		Vec3i step = Vec3i.of(away), nearest = null;
		for (ConnectionPoint p : placement(name).placed().points(q))
		{
			if (p.kind() != Kind.HOLE || p.direction() != away)
			{
				continue;
			}
			Vec3i at = new Vec3i((int) Math.round(p.x() / q), (int) Math.round(p.y() / q), (int) Math.round(p.z() / q));
			Vec3i rel = at.minus(face);
			int t = rel.dot(step);
			boolean onLattice = near(p.x(), q * at.x()) && near(p.y(), q * at.y()) && near(p.z(), q * at.z());
			if (onLattice && t > 0 && rel.equals(step.times(t)) && (nearest == null || t < nearest.minus(face).dot(step)))
			{
				nearest = at;
			}
		}
		return nearest;
	}

	public static String jointPrefix(int i)
	{
		return "joint " + i + ": ";
	}

	public static String platePrefix(int k)
	{
		return "plate " + k + ": ";
	}

	/** The parts of flat plate {@code k}: the plate and its base clickers, each name prefixed "plate k: ". */
	public List<PlacedPart> plateParts(int k, JointRecipes recipes)
	{
		List<PlacedPart> parts = new ArrayList<>();
		for (PlacedPart p : recipes.flatPlateParts(plates.get(k), jointFaces()))
		{
			parts.add(p.named(platePrefix(k) + p.name()));
		}
		return parts;
	}

	/** Every part: the placed ones, then each joint's, then each flat plate's. */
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
		for (int k = 0; k < plates.size(); k++)
		{
			all.addAll(plateParts(k, recipes));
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
		return overlaps(recipes, null);
	}

	/** {@link #overlaps(JointRecipes)}, only the pairs with a part named in {@code of}; every pair when it is null. */
	List<String> overlaps(JointRecipes recipes, Set<String> of)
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
				if (of != null && !of.contains(parts.get(i).name()) && !of.contains(parts.get(k).name()))
				{
					continue;
				}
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
						+ ") cannot turn: another join or a stiffening plate holds " + j.a() + " and " + j.b() + " in one rigid body");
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

	/**
	 * Each joint whose holes are not there ({@code a}'s opening on its face toward {@code b}, and {@code b}'s back), each
	 * bearing joint on another grid than 16 mm (the bought bearing does not scale), and each stiffening plate with a tile
	 * where its part has no hole with four dimples, on a face another stiffening plate covers, or on the face of a joint
	 * whose plate there has another pocket ({@link JointRecipes#plateOn}); the same for each flat plate's tiles, and flat
	 * plates on another grid than 16 mm ({@code SimplePlates} is in millimetres).
	 */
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
			else if (j.kind() == JointKind.ROTATING_BEARING && hasHole(j.a(), j.faceA(), j.toward()))
			{
				axleProblems(problems, i, j);
			}
		}
		Set<Stiffener.Face> covered = new HashSet<>();
		for (int i = 0; i < joints.size(); i++)
		{
			for (Stiffener s : joints.get(i).stiffeners())
			{
				for (Stiffener.Tile t : s.tiles(joints.get(i)))
				{
					tileProblems(problems, covered, "joint " + i + ": the " + s.shape().label, t, s.shape().pocket);
				}
			}
		}
		if (!plates.isEmpty() && scale != JointRecipes.FLAT_PLATE_SCALE)
		{
			problems.add("the flat plates are made for the 16 mm grid only, not for " + cellSize() + " mm");
		}
		for (int k = 0; k < plates.size(); k++)
		{
			FlatPlate p = plates.get(k);
			for (Stiffener.Tile t : p.tiles())
			{
				tileProblems(problems, covered, "plate " + k + ": the " + p.shape().partName, t, Kind.CROSS_POCKET);
			}
		}
		return problems;
	}

	/**
	 * A bearing joint's axle problems: a part with no hole through it on the joint's axis, parts no axle fits by a whole
	 * length, and a far face that another joint or a plate's tile takes, where the axle's bearing plate would lie.
	 */
	private void axleProblems(List<String> problems, int i, Joint j)
	{
		String axle = "joint " + i + ": the axle ";
		Vec3i atA = farOpening(j.a(), j.faceA(), j.toward().opposite()), atB = farOpening(j.b(), j.faceB(), j.toward());
		if (atA == null || atB == null)
		{
			problems.add(axle + "finds no hole opening on the joint's axis on the far side of " + (atA == null ? j.a() : j.b()));
			return;
		}
		double stack = quarter() * atB.minus(atA).dot(Vec3i.of(j.toward()));
		if (JointRecipes.axleLength(stack).isEmpty())
		{
			problems.add(String.format(Locale.ROOT, "%sfits no whole length: %s and %s are %.1f mm thick along it", axle, j.a(), j.b(), stack));
			return;
		}
		Set<Stiffener.Face> taken = new HashSet<>();
		for (int k = 0; k < joints.size(); k++)
		{
			if (k != i)
			{
				taken.addAll(JointRecipes.faces(joints.get(k)));
			}
		}
		taken.addAll(tiles().keySet());
		for (Stiffener.Face far : List.of(new Stiffener.Face(atA, j.toward().opposite()), new Stiffener.Face(atB, j.toward())))
		{
			if (taken.contains(far))
			{
				problems.add(axle + "leaves its part at " + far.at() + " quarter cells facing " + far.facing()
						+ ", where another joint or a plate lies, so its bearing plate cannot");
			}
		}
	}

	/** A tile's problems: no hole, no dimples, a face another plate covers ({@code covered} so far), a joint's plate it cannot stand in for. */
	private void tileProblems(List<String> problems, Set<Stiffener.Face> covered, String plate, Stiffener.Tile t, Kind pocket)
	{
		String what = plate + "'s tile on " + t.part() + " at " + t.face().at() + " quarter cells facing " + t.face().facing();
		if (!hasHole(t.part(), t.face().at(), t.face().facing()))
		{
			problems.add(what + " finds no hole opening");
		}
		else if (!hasDimples(t.part(), t.face()))
		{
			problems.add(what + " finds no four dimples");
		}
		if (!covered.add(t.face()))
		{
			problems.add(what + " lies where another stiffening plate does");
		}
		for (int k = 0; k < joints.size(); k++)
		{
			if (JointRecipes.faces(joints.get(k)).contains(t.face()) && JointRecipes.plateOn(joints.get(k), t.face()) != pocket)
			{
				problems.add(what + " cannot stand in for joint " + k + "'s plate there");
			}
		}
	}

	/** Whether the part has a dimple under each of a tile's four balls: half a cell from the hole's middle, both ways across. */
	boolean hasDimples(String name, Stiffener.Face face)
	{
		Rotation r = Rotation.zTo(face.facing());
		for (int u : new int[] {-2, 2})
		{
			for (int v : new int[] {-2, 2})
			{
				if (!has(Kind.DIMPLE, name, face.at().plus(r.apply(new Vec3i(u, v, 0))), face.facing()))
				{
					return false;
				}
			}
		}
		return true;
	}

	boolean hasHole(String name, Vec3i at, Direction facing)
	{
		return has(Kind.HOLE, name, at, facing);
	}

	private boolean has(Kind kind, String name, Vec3i at, Direction facing)
	{
		double q = quarter();
		ConnectionPoint want = new ConnectionPoint(kind, q * at.x(), q * at.y(), q * at.z(), facing, null);
		for (ConnectionPoint p : placement(name).placed().points(q))
		{
			if (p.kind() == kind && p.direction() == facing && near(p.x(), want.x()) && near(p.y(), want.y()) && near(p.z(), want.z()))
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
