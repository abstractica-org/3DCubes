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
		if (name.matches("(joint|axle|plate) \\d+: .*"))
		{
			throw new IllegalArgumentException("The name " + name + " is kept for a joint's, an axle's or a flat plate's own parts");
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
	 * A bearing joint's axle ({@link JointRecipes#axleParts}), or one axle for several bearing joints in a line on one axis
	 * (a part turning between two others, say): it runs through every part of the line, and leaves the outermost two by their
	 * far faces, where its bearing plates and bearings lie. {@code joints} are the line's bearing joints in order of number;
	 * {@code toward} is the first one's, and {@code partA}'s far face {@code ends.a()} is the end on the side it points away
	 * from.
	 */
	public record Axle(List<Integer> joints, Direction toward, String partA, String partB, JointRecipes.AxleEnds ends)
	{
		public Axle
		{
			joints = List.copyOf(joints);
		}
	}

	/** A line of bearing joints and where its axle would leave it, or why it finds no way out ({@code problem}). */
	private record AxleLine(List<Integer> joints, Direction toward, String partA, Vec3i endA, String partB, Vec3i endB, String problem)
	{
		String label()
		{
			return joints.size() == 1 ? "joint " + joints.get(0) : "joints " + String.join(", ", joints.stream().map(String::valueOf).toList());
		}
	}

	/**
	 * The axles the bearing joints have ({@link Axle}): one per line of bearing joints on one axis, for each line that has a
	 * hole opening at both ends, a whole length of axle between them ({@link JointRecipes#axleLength}), and both far faces free
	 * of other joints and plates;
	 * {@link #jointProblems} says why a line has none. That the holes run clear all the way is the overlap check's
	 * ({@link #overlaps}): the axle's solid passes through every part of the line.
	 */
	public List<Axle> axles()
	{
		List<Axle> all = new ArrayList<>();
		for (AxleLine l : axleLines())
		{
			if (l.problem() == null)
			{
				all.add(new Axle(l.joints(), l.toward(), l.partA(), l.partB(), new JointRecipes.AxleEnds(l.endA(), l.endB())));
			}
		}
		return all;
	}

	/** The parts of axle {@code k} ({@link #axles}), each name prefixed "axle k: ". */
	public List<PlacedPart> axleParts(int k, JointRecipes recipes)
	{
		return axleParts(k, axles().get(k), recipes);
	}

	private static List<PlacedPart> axleParts(int k, Axle a, JointRecipes recipes)
	{
		List<PlacedPart> parts = new ArrayList<>();
		for (PlacedPart p : recipes.axleParts(a.toward(), a.partA(), a.partB(), a.ends()))
		{
			parts.add(p.named(axlePrefix(k) + p.name()));
		}
		return parts;
	}

	private List<AxleLine> axleLines()
	{
		List<AxleLine> lines = new ArrayList<>();
		Set<Integer> done = new HashSet<>();
		for (int i = 0; i < joints.size(); i++)
		{
			Joint j = joints.get(i);
			if (j.kind() != JointKind.ROTATING_BEARING || done.contains(i))
			{
				continue;
			}
			List<Integer> line = new ArrayList<>(List.of(i));
			done.add(i);
			Object[] endA = lineEnd(j.a(), j.faceA(), j.toward().opposite(), line, done);
			Object[] endB = lineEnd(j.b(), j.faceB(), j.toward(), line, done);
			line.sort(null);
			String problem = null;
			for (Object[] end : List.of(endA, endB))
			{
				if (end[1] == null && problem == null)
				{
					problem = "the axle finds no hole opening on the joint's axis on the far side of " + end[0];
				}
			}
			if (problem == null)
			{
				double stack = quarter() * ((Vec3i) endB[1]).minus((Vec3i) endA[1]).dot(Vec3i.of(j.toward()));
				if (JointRecipes.axleLength(stack).isEmpty())
				{
					problem = String.format(Locale.ROOT, "the axle fits no whole length: from %s to %s is %.1f mm along it", endA[0], endB[0], stack);
				}
			}
			if (problem == null)
			{
				problem = farFaceTaken(line, new Stiffener.Face((Vec3i) endA[1], j.toward().opposite()), new Stiffener.Face((Vec3i) endB[1], j.toward()));
			}
			lines.add(new AxleLine(line, j.toward(), (String) endA[0], (Vec3i) endA[1], (String) endB[0], (Vec3i) endB[1], problem));
		}
		return lines;
	}

	/**
	 * Why the axle's far parts cannot go on one of the two far faces: another joint or a plate's tile is there, or a part's hole
	 * opens back at it across the half cell (Tog's ruling: the ends stick out, so nothing else can sit there); null if none is.
	 */
	private String farFaceTaken(List<Integer> line, Stiffener.Face... far)
	{
		Set<Stiffener.Face> tiled = tiles().keySet();
		for (Stiffener.Face f : far)
		{
			for (int k = 0; k < joints.size(); k++)
			{
				if (!line.contains(k) && JointRecipes.faces(joints.get(k)).contains(f))
				{
					return "the axle leaves its part at " + f.at() + " quarter cells facing " + f.facing() + ", where joint " + k
							+ " lies, so its bearing plate cannot";
				}
			}
			if (tiled.contains(f))
			{
				return "the axle leaves its part at " + f.at() + " quarter cells facing " + f.facing() + ", where a plate lies, so its bearing plate cannot";
			}
			// the bearing and the axle's end reach past the half cell (the head 8.2 mm, the snap tip 9 mm): into the mouth of a
			// hole facing back across it, where they share no volume with the part but would rub on it
			Vec3i across = f.at().plus(Vec3i.of(f.facing()).times(2));
			for (Placement p : placements)
			{
				if (hasHole(p.name(), across, f.facing().opposite()))
				{
					return "the axle leaves its part at " + f.at() + " quarter cells facing " + f.facing() + ", and its end reaches into "
							+ p.name() + "'s hole across the half cell";
				}
			}
		}
		return null;
	}

	/**
	 * From a part's face on a bearing joint, through the part to its far face going {@code away}, and on through each bearing
	 * joint that takes that far face (adding it to {@code line}): the last part and its far face, the face null where the
	 * part has no hole opening there.
	 */
	private Object[] lineEnd(String part, Vec3i face, Direction away, List<Integer> line, Set<Integer> done)
	{
		while (true)
		{
			Vec3i far = farOpening(part, face, away);
			if (far == null)
			{
				return new Object[] {part, null};
			}
			Stiffener.Face f = new Stiffener.Face(far, away);
			int next = -1;
			for (int m = 0; m < joints.size(); m++)
			{
				if (joints.get(m).kind() == JointKind.ROTATING_BEARING && !line.contains(m) && JointRecipes.faces(joints.get(m)).contains(f))
				{
					next = m;
					break;
				}
			}
			if (next < 0)
			{
				return new Object[] {part, far};
			}
			line.add(next);
			done.add(next);
			Joint m = joints.get(next);
			boolean fromA = JointRecipes.faces(m).get(0).equals(f);
			part = fromA ? m.b() : m.a();
			face = fromA ? m.faceB() : m.faceA();
		}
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

	public static String axlePrefix(int k)
	{
		return "axle " + k + ": ";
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

	/** Every part: the placed ones, then each joint's, then each axle's ({@link #axles}), then each flat plate's. */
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
		List<Axle> axles = axles();
		for (int k = 0; k < axles.size(); k++)
		{
			all.addAll(axleParts(k, axles.get(k), recipes));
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
	 * too, and the recipes' do. Pairs whose bounding boxes share no volume are not measured. Make the parts at an angular
	 * resolution of 32 or finer: a coarse dimple's flat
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
		List<double[]> boxes = new ArrayList<>();
		recipes.keepSolidsOf(parts.size());
		for (PlacedPart p : parts)
		{
			JointRecipes.PlacedSolid ps = recipes.placedSolid(p, quarter());
			solids.add(ps.solid());
			boxes.add(ps.box());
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
				if (apart(boxes.get(i), boxes.get(k)))
				{
					continue; // bounding boxes that share no volume: the solids share none either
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

	/** Whether two bounding boxes ({min x, y, z, max x, y, z}) share no volume: apart, or touching, along some axis. */
	private static boolean apart(double[] a, double[] b)
	{
		for (int k = 0; k < 3; k++)
		{
			if (a[k + 3] <= b[k] || b[k + 3] <= a[k])
			{
				return true;
			}
		}
		return false;
	}

	/** What is wrong with the structure, one line each; empty when nothing is. */
	public List<String> check(JointRecipes recipes)
	{
		return check(recipes, null);
	}

	/**
	 * {@link #check(JointRecipes)}, measuring only the overlaps of pairs with a part named in {@code changed} (every pair
	 * when it is null): the editor's check after one click, which cannot have made an overlap between two parts it did not
	 * touch. Everything else is checked in full. Overlaps are the slow part: about 10 s for the printer stand, against
	 * about half a second for one part's.
	 */
	public List<String> check(JointRecipes recipes, Set<String> changed)
	{
		List<String> problems = new ArrayList<>(jointProblems());
		if (!problems.isEmpty())
		{
			return problems;
		}
		if (joints.stream().noneMatch(Joint::rotating))
		{
			// what follows asks only about turning joints: with none, it has nothing to say (and takes seconds on the stand)
			problems.addAll(overlaps(recipes, changed));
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
		problems.addAll(overlaps(recipes, changed));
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
		if (scale == JointRecipes.BEARING_SCALE)
		{
			axleProblems(problems);
		}
		return problems;
	}

	/**
	 * The bearing joints' axle problems ({@link #axles}), for each line of them whose own holes are there: a part with no hole
	 * through it on the axis, no whole length of axle, and a far face that another joint or a plate's tile takes, where the
	 * axle's bearing plate would lie.
	 */
	private void axleProblems(List<String> problems)
	{
		for (AxleLine l : axleLines())
		{
			boolean holes = true;
			for (int i : l.joints())
			{
				Joint j = joints.get(i);
				holes &= hasHole(j.a(), j.faceA(), j.toward()) && hasHole(j.b(), j.faceB(), j.toward().opposite());
			}
			if (holes && l.problem() != null)
			{
				problems.add(l.label() + ": " + l.problem());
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
