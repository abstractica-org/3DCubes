package org.abstractica.smartcubes.editor;

import org.abstractica.javacsg.JavaCSG;
import org.abstractica.javacsg.JavaCSGFactory;
import org.abstractica.smartcubes.base.MadePart;
import org.abstractica.smartcubes.base.connection.ConnectionPoint;
import org.abstractica.smartcubes.base.connection.Direction;
import org.abstractica.smartcubes.base.connection.Kind;
import org.abstractica.smartcubes.baseline.ShapeCheck;
import org.abstractica.smartcubes.structure.FlatPlate;
import org.abstractica.smartcubes.structure.Joint;
import org.abstractica.smartcubes.structure.JointKind;
import org.abstractica.smartcubes.structure.JointRecipes;
import org.abstractica.smartcubes.structure.PartsList;
import org.abstractica.smartcubes.structure.PartCatalogue;
import org.abstractica.smartcubes.structure.PlacedPart;
import org.abstractica.smartcubes.structure.Placement;
import org.abstractica.smartcubes.structure.Rotation;
import org.abstractica.smartcubes.structure.Stiffener;
import org.abstractica.smartcubes.structure.Structure;
import org.abstractica.smartcubes.structure.StructureFile;
import org.abstractica.smartcubes.structure.Vec3i;

import java.io.IOException;
import java.nio.file.Path;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Deque;
import java.util.HashSet;
import java.util.IdentityHashMap;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Predicate;
import java.util.function.UnaryOperator;

/**
 * The structure the editor keeps, and what the page is sent about it: every placed part with the id of its mesh and its
 * matrix ({@link PartMatrix}), and one GLB mesh per distinct made part, made the first time a part of it is shown.
 * <p>
 * The page's clicks change it (PLAN.md phase 9): {@link #add} a bar against a picked face, {@link #turn} a part a
 * quarter turn, {@link #remove} it, {@link #undo} the last of these. Each answers with a {@link Change}: the names of
 * the parts that went, the parts that came (a part that moved is both), the meshes of the parts that came, and the
 * quick check's problems ({@link Structure#check(JointRecipes, Set)}, overlaps measured only for the parts that came).
 * Only placed parts (bars, braces, feet) are clicked on; the parts a joint, an axle or a flat plate adds follow from
 * them. A click that cannot be done throws, and changes nothing.
 * <p>
 * A mesh's id is its made part's name. Two made parts that share a name but have different shape objects get the name
 * with {@code ~2}, {@code ~3}, ... after it, so an id never stands for two shapes. A catalogue part ({@link PartCatalogue})
 * is made once: a bar added at a length the structure has already is the same made part.
 */
public final class EditorStructure
{
	/** Parts are made at this many segments a circle; the parts library is pinned at 32 or finer. */
	public static final int ANGULAR_RESOLUTION = 32;
	/** The longest bar the editor adds, in cells. */
	public static final int LONGEST_BAR = 40;
	/** The parts a bar is added against: bars and bricks, whose bounding box is their cells' (a brace's or a foot's is not). */
	private static final java.util.regex.Pattern BAR = java.util.regex.Pattern.compile("Cube\\d+x\\d+x\\d+");
	/** How many clicks can be undone. */
	public static final int UNDO_DEPTH = 200;

	private final Path file;
	private final JavaCSG csg;
	private final JointRecipes recipes;
	private final PartCatalogue catalogue;
	private final Map<String, MadePart> madeOfName = new LinkedHashMap<>();
	private final Map<MadePart, String> idOfPart = new IdentityHashMap<>();
	private final Map<String, MadePart> madePartOfId = new LinkedHashMap<>();
	private final Map<String, byte[]> glbOfId = new LinkedHashMap<>();
	private final Deque<Structure> undo = new ArrayDeque<>();

	private Structure structure;
	private List<PlacedPart> parts;
	private List<PartView> partViews;

	private EditorStructure(Path file, Structure structure, JavaCSG csg)
	{
		this.file = file;
		this.csg = csg;
		this.recipes = new JointRecipes(csg, structure.scale(), ANGULAR_RESOLUTION);
		this.catalogue = new PartCatalogue(csg, structure.scale(), ANGULAR_RESOLUTION);
		for (Placement p : structure.placements())
		{
			madeOfName.putIfAbsent(p.part().name(), p.part());
		}
		show(structure);
	}

	/** Reads the structure in {@code file} and makes its meshes. */
	public static EditorStructure load(Path file) throws IOException
	{
		JavaCSG csg = JavaCSGFactory.createManifold();
		return new EditorStructure(file, StructureFile.load(file, csg, ANGULAR_RESOLUTION), csg);
	}

	/** Makes {@code s} the structure shown: its parts, their views, and a mesh for each new shape. */
	private void show(Structure s)
	{
		List<PlacedPart> all = s.parts(recipes);
		Set<String> placed = new HashSet<>();
		for (Placement p : s.placements())
		{
			placed.add(p.name());
		}
		List<PartView> views = new ArrayList<>(all.size());
		for (PlacedPart p : all)
		{
			views.add(new PartView(p.name(), meshIdOf(p.part()), PartMatrix.of(p, s.quarter()), placed.contains(p.name())));
		}
		this.structure = s;
		this.parts = List.copyOf(all);
		this.partViews = List.copyOf(views);
	}

	private String meshIdOf(MadePart part)
	{
		String known = idOfPart.get(part);
		if (known != null)
		{
			return known;
		}
		String id = part.name();
		for (int n = 2; madePartOfId.containsKey(id); n++)
		{
			if (madePartOfId.get(id).shape() == part.shape())
			{
				idOfPart.put(part, id);
				return id;
			}
			id = part.name() + "~" + n;
		}
		glbOfId.put(id, TriangleMesh.of(csg, part.shape()).glb());
		madePartOfId.put(id, part);
		idOfPart.put(part, id);
		return id;
	}

	/** A copy of the structure as it stands; changing it changes nothing here. */
	public synchronized Structure structure()
	{
		return structure.copy();
	}

	public synchronized List<PlacedPart> parts()
	{
		return parts;
	}

	/** The id of the mesh of the {@code i}th part of {@link #parts()}. */
	public synchronized String meshId(int i)
	{
		return partViews.get(i).mesh();
	}

	/** Every mesh made so far, also those of parts since removed. */
	public synchronized List<String> meshIds()
	{
		return List.copyOf(glbOfId.keySet());
	}

	/** The GLB file of a mesh, or null if there is no such id. */
	public synchronized byte[] glb(String meshId)
	{
		return glbOfId.get(meshId);
	}

	/** What {@code GET /api/structure} answers: the meshes the parts use, and the parts. */
	public synchronized View view()
	{
		Set<String> used = new LinkedHashSet<>();
		for (PartView p : partViews)
		{
			used.add(p.mesh());
		}
		List<MeshView> meshViews = new ArrayList<>();
		for (String id : used)
		{
			meshViews.add(new MeshView(id, madePartOfId.get(id).name()));
		}
		String name = file.getFileName().toString().replaceFirst("\\.txt$", "");
		return new View(name, file.toString(), structure.quarter(), meshViews, partViews, !undo.isEmpty());
	}

	/** The full check, every pair of parts measured for overlap: about 10 s for the printer stand. */
	public synchronized List<String> checkAll()
	{
		return structure.check(recipes);
	}

	/**
	 * Adds a bar {@code length} cells long against a face of the placed part {@code nextTo}: the face the click went in
	 * through. The page sends the point hit ({@code point}, mm) and the direction it was looking along ({@code ray});
	 * the face is where that ray enters the part's bounding box ({@link #entryFace}). So a click on a chamfer, a dimple
	 * or deep in a hole still counts as the face it was made through; the hit face's own normal would not. The bar's
	 * first cell is two cells out from the part's cell under that entry point, leaving the 8 mm a joint takes, and the
	 * bar runs straight out from the face. It is not joined: joints are picked in a later step. Only against a bar
	 * ({@code Cube...}) for now: the cell under a point is found from the part's bounding box, which is its cells' only
	 * for a bar.
	 */
	public synchronized Change add(String nextTo, double[] point, double[] ray, int length)
	{
		Placement part = placedPart(nextTo);
		if (!BAR.matcher(part.part().name()).matches())
		{
			throw new IllegalArgumentException(nextTo + " is a " + part.part().name() + ": for now a bar is added only against a bar");
		}
		if (length < 1 || length > LONGEST_BAR)
		{
			throw new IllegalArgumentException("A bar is 1 to " + LONGEST_BAR + " cells long, not " + length);
		}
		double[] box = ShapeCheck.boundingBox(part.placed().solid(csg, structure.quarter()));
		Entry entry = entryFace(box, point, ray);
		Direction out = entry.face();
		double cell = structure.cellSize(), half = 12 * structure.scale(); // a bar is 24 mm thick: its faces 12 mm off its cells' centres
		int[] c = new int[3];
		for (int k = 0; k < 3; k++)
		{
			// the centre of the bar's cell under the entry point: 12 mm in from the face, and along the face no nearer
			// its edge than a cell's centre is (a cell's 24 mm overlaps its neighbours' by 8 mm, so the outer 4 mm of a
			// face, chamfers included, would round to the cell beside the bar)
			double centre = entry.point()[k] - half * (k == 0 ? out.x : k == 1 ? out.y : out.z);
			centre = Math.max(box[k] + half, Math.min(box[k + 3] - half, centre));
			c[k] = (int) Math.round((centre - half) / cell); // cell c is centred on (16 c + 12) mm
		}
		Vec3i at = new Vec3i(c[0], c[1], c[2]).plus(Vec3i.of(out).times(2));
		Rotation turn = null;
		for (Rotation r : Rotation.all())
		{
			if (r.apply(Direction.X_PLUS) == out)
			{
				turn = r; // a bar is made along +x
				break;
			}
		}
		String partName = "Cube" + length + "x1x1";
		MadePart bar = madeOfName.computeIfAbsent(partName, catalogue::part);
		String name = freeName("bar ");
		Structure next = structure.copy();
		next.place(name, bar, at, turn);
		return change(next);
	}

	/** Where a ray enters a box, and through which face (its outward direction). */
	record Entry(Direction face, double[] point)
	{
	}

	/**
	 * Where the line through {@code point} along {@code ray} enters {@code box} ({min x, y, z, max x, y, z}), and the
	 * face it enters through: the slab entered last. The point is on the part, so the line meets its box.
	 */
	static Entry entryFace(double[] box, double[] point, double[] ray)
	{
		if (point == null || point.length != 3 || ray == null || ray.length != 3)
		{
			throw new IllegalArgumentException("The point and the ray are three numbers each");
		}
		double length = Math.sqrt(ray[0] * ray[0] + ray[1] * ray[1] + ray[2] * ray[2]);
		if (!(length > 1e-9) || !Double.isFinite(length) || !Double.isFinite(point[0] + point[1] + point[2]))
		{
			throw new IllegalArgumentException("No ray along " + Arrays.toString(ray) + " from " + Arrays.toString(point));
		}
		double tNear = Double.NEGATIVE_INFINITY;
		int axis = -1;
		for (int k = 0; k < 3; k++)
		{
			double d = ray[k] / length;
			if (Math.abs(d) < 1e-9)
			{
				continue; // parallel to this slab: it does not decide the entry
			}
			double t = ((d > 0 ? box[k] : box[k + 3]) - point[k]) / d; // the near side of the slab, back along the ray
			if (t > tNear)
			{
				tNear = t;
				axis = k;
			}
		}
		double[] at = new double[3];
		for (int k = 0; k < 3; k++)
		{
			at[k] = point[k] + tNear * ray[k] / length;
		}
		int sign = ray[axis] > 0 ? -1 : 1; // the face looks back at the viewer
		return new Entry(Direction.of(axis == 0 ? sign : 0, axis == 1 ? sign : 0, axis == 2 ? sign : 0), at);
	}

	/** Turns the placed part {@code name} a quarter turn about the world's {@code axis} ("X", "Y" or "Z", right-handed) through its first cell. */
	public synchronized Change turn(String name, String axis)
	{
		placedPart(name);
		Direction about = switch (axis == null ? "" : axis.toUpperCase(java.util.Locale.ROOT))
		{
			case "X" -> Direction.X_PLUS;
			case "Y" -> Direction.Y_PLUS;
			case "Z" -> Direction.Z_PLUS;
			default -> throw new IllegalArgumentException("Turn about X, Y or Z, not " + axis);
		};
		Rotation quarter = Rotation.about(about, 1);
		return change(rebuilt(p -> p.name().equals(name) ? new Placement(p.name(), p.part(), p.cell(), quarter.after(p.rotation())) : p,
				j -> true, f -> true));
	}

	/** Removes the placed part {@code name}, its joints, and the flat plates that lie on it. */
	public synchronized Change remove(String name)
	{
		placedPart(name);
		return change(rebuilt(p -> p.name().equals(name) ? null : p,
				j -> !j.a().equals(name) && !j.b().equals(name),
				f -> f.tiles().stream().noneMatch(t -> t.part().equals(name))));
	}

	/**
	 * Joins the placed parts {@code a} and {@code b} by a joint of {@code kind} ({@link JointKind}'s names: FIXED,
	 * ROTATING_PLAIN, ROTATING_BEARING); for a turning kind {@code b} is the part that turns. The joint goes where a hole of
	 * {@code a} opens facing a hole of {@code b} across the 8 mm a joint takes ({@link #joinPlaces}), on a face neither part
	 * has a joint on yet. Where there are several such places, the one whose middle is nearest the points clicked on the two
	 * parts ({@code pointA}, {@code pointB}, mm; either may be null) is taken. The recipe adds the joint's clickers and
	 * plates, and a bearing joint its axle when it can have one; the quick check reports what does not fit.
	 */
	public synchronized Change join(String a, String b, String kind, double[] pointA, double[] pointB)
	{
		placedPart(a);
		placedPart(b);
		if (a.equals(b))
		{
			throw new IllegalArgumentException("A joint needs two parts, not " + a + " twice");
		}
		JointKind k = jointKind(kind);
		List<Joint> places = joinPlaces(a, b, k);
		if (places.isEmpty())
		{
			throw new IllegalArgumentException(a + " and " + b + " have no holes facing each other across the 8 mm a joint takes");
		}
		List<Joint> free = new ArrayList<>();
		Set<String> taken = takenFaces();
		for (Joint j : places)
		{
			if (!taken.contains(face(j.a(), j.faceA(), j.toward())) && !taken.contains(face(j.b(), j.faceB(), j.toward().opposite())))
			{
				free.add(j);
			}
		}
		if (free.isEmpty())
		{
			throw new IllegalArgumentException("Every place where " + a + " and " + b + " meet has a joint already");
		}
		Joint best = free.get(0);
		double bestScore = Double.POSITIVE_INFINITY;
		double q = structure.quarter();
		for (Joint j : free)
		{
			double score = 0;
			for (double[] p : new double[][] {pointA, pointB})
			{
				if (p != null)
				{
					if (p.length != 3 || !Double.isFinite(p[0] + p[1] + p[2]))
					{
						throw new IllegalArgumentException("A point is three numbers, not " + Arrays.toString(p));
					}
					Vec3i m = j.middle();
					score += Math.sqrt(sq(q * m.x() - p[0]) + sq(q * m.y() - p[1]) + sq(q * m.z() - p[2]));
				}
			}
			if (score < bestScore)
			{
				bestScore = score;
				best = j;
			}
		}
		Structure next = structure.copy();
		next.join(best.a(), best.b(), best.cell(), best.toward(), best.kind());
		return change(next);
	}

	private static double sq(double v)
	{
		return v * v;
	}

	private static JointKind jointKind(String kind)
	{
		for (JointKind k : JointKind.values())
		{
			if (k.name().equals(kind))
			{
				return k;
			}
		}
		throw new IllegalArgumentException("A joint is FIXED, ROTATING_PLAIN or ROTATING_BEARING, not " + kind);
	}

	/**
	 * Every place a joint of {@code kind} from {@code a} to {@code b} could go, joints taken or not: each opening of a hole
	 * of {@code a} on the quarter-cell lattice, 3 quarters out from the centre of one of the structure's cells, with an
	 * opening of a hole of {@code b} 2 quarters on (8 mm), facing back. Found from the parts' own points, so it holds for
	 * any part, not only bars.
	 */
	List<Joint> joinPlaces(String a, String b, JointKind kind)
	{
		double q = structure.quarter();
		Set<String> holesOfB = new HashSet<>();
		for (ConnectionPoint p : placedPart(b).placed().points(q))
		{
			Vec3i at = onLattice(p, q);
			if (p.kind() == Kind.HOLE && at != null)
			{
				holesOfB.add(face(b, at, p.direction()));
			}
		}
		Set<String> seen = new HashSet<>();
		List<Joint> places = new ArrayList<>();
		for (ConnectionPoint p : placedPart(a).placed().points(q))
		{
			Vec3i at = onLattice(p, q);
			if (p.kind() != Kind.HOLE || at == null)
			{
				continue;
			}
			Direction toward = p.direction();
			Vec3i fourCells = at.minus(Vec3i.of(toward).times(3)).minus(Placement.FIRST_CELL_CENTRE);
			if (Math.floorMod(fourCells.x(), 4) != 0 || Math.floorMod(fourCells.y(), 4) != 0 || Math.floorMod(fourCells.z(), 4) != 0)
			{
				continue;
			}
			Vec3i cell = new Vec3i(fourCells.x() / 4, fourCells.y() / 4, fourCells.z() / 4);
			Joint j = new Joint(a, b, cell, toward, kind);
			if (holesOfB.contains(face(b, j.faceB(), toward.opposite())) && seen.add(face(a, at, toward)))
			{
				places.add(j);
			}
		}
		return places;
	}

	/** A point's position in quarter cells, or null when it is not on the lattice. */
	private static Vec3i onLattice(ConnectionPoint p, double q)
	{
		double x = p.x() / q, y = p.y() / q, z = p.z() / q;
		long rx = Math.round(x), ry = Math.round(y), rz = Math.round(z);
		if (Math.abs(x - rx) > 1e-6 || Math.abs(y - ry) > 1e-6 || Math.abs(z - rz) > 1e-6)
		{
			return null;
		}
		return new Vec3i((int) rx, (int) ry, (int) rz);
	}

	private static String face(String part, Vec3i at, Direction facing)
	{
		return part + "|" + at + "|" + facing;
	}

	/** The faces the joints have taken: each joint's two ends. */
	private Set<String> takenFaces()
	{
		Set<String> taken = new HashSet<>();
		for (Joint j : structure.joints())
		{
			taken.add(face(j.a(), j.faceA(), j.toward()));
			taken.add(face(j.b(), j.faceB(), j.toward().opposite()));
		}
		return taken;
	}

	/**
	 * Removes the joint whose part {@code partName} is (a name {@code "joint i: ..."}, as {@link #parts()} names them), with
	 * its clickers, plates and stiffening plates; an axle that ran through it goes or shortens with it.
	 */
	public synchronized Change unjoin(String partName)
	{
		java.util.regex.Matcher m = java.util.regex.Pattern.compile("joint (\\d+): .*").matcher(partName == null ? "" : partName);
		int i = m.matches() ? Integer.parseInt(m.group(1)) : -1;
		boolean known = parts.stream().anyMatch(p -> p.name().equals(partName));
		if (i < 0 || i >= structure.joints().size() || !known)
		{
			throw new IllegalArgumentException(partName == null ? "No part named" : partName + " is not a part of a joint"
					+ (partName.matches("axle \\d+: .*") ? ": an axle comes with its bearing joints; remove one of them" : ""));
		}
		Joint gone = structure.joints().get(i);
		return change(rebuilt(p -> p, j -> j != gone, f -> true));
	}

	/** Writes the structure to the file it was loaded from ({@link StructureFile}); returns that file. */
	public synchronized Path save() throws IOException
	{
		StructureFile.save(structure, file);
		return file;
	}

	/** The parts list ({@link PartsList}) of the structure as it stands. */
	public synchronized PartsListView partsList()
	{
		PartsList list = PartsList.of(structure, recipes);
		List<PartsListView.Row> rows = new ArrayList<>();
		for (PartsList.Row r : list.rows())
		{
			rows.add(new PartsListView.Row(r.part().name(), r.count(), r.bought()));
		}
		return new PartsListView(rows, list.jointsWithoutAxle(), list.text());
	}

	/** The parts list as the page gets it: one row per kind of part, the bearing joints without an axle, and the list as text. */
	public record PartsListView(List<Row> rows, int jointsWithoutAxle, String text)
	{
		public record Row(String part, int count, boolean bought)
		{
		}
	}

	/** Goes back to the structure before the last click; throws when there is none. */
	public synchronized Change undo()
	{
		if (undo.isEmpty())
		{
			throw new NothingToUndo();
		}
		Structure now = structure;
		try
		{
			Change c = diff(undo.peek());
			undo.pop();
			return new Change(c.removed(), c.added(), c.meshes(), c.problems(), !undo.isEmpty());
		}
		catch (RuntimeException e)
		{
			show(now);
			throw e;
		}
	}

	/** Undo with no click to undo. */
	public static final class NothingToUndo extends IllegalStateException
	{
		NothingToUndo()
		{
			super("Nothing to undo");
		}
	}

	private Change change(Structure next)
	{
		Structure before = structure;
		Change c;
		try
		{
			c = diff(next);
		}
		catch (RuntimeException e)
		{
			show(before); // a click that fails changes nothing
			throw e;
		}
		undo.push(before);
		while (undo.size() > UNDO_DEPTH)
		{
			undo.removeLast();
		}
		return new Change(c.removed(), c.added(), c.meshes(), c.problems(), true);
	}

	/** Shows {@code next} and answers with how its parts differ from those shown before. */
	private Change diff(Structure next)
	{
		Map<String, PartView> before = new LinkedHashMap<>();
		for (PartView p : partViews)
		{
			before.put(p.name(), p);
		}
		show(next);
		Set<String> nowNamed = new HashSet<>();
		List<PartView> added = new ArrayList<>();
		Set<String> changed = new HashSet<>();
		for (PartView p : partViews)
		{
			nowNamed.add(p.name());
			PartView old = before.get(p.name());
			if (old == null || !old.sameAs(p))
			{
				added.add(p);
				changed.add(p.name());
			}
		}
		List<String> removed = new ArrayList<>();
		for (PartView p : before.values())
		{
			if (!nowNamed.contains(p.name()) || changed.contains(p.name()))
			{
				removed.add(p.name());
			}
		}
		// the meshes of every part added, whether or not the page had them: a page loaded again since has only those
		// view() named, and it skips the ones it has
		Set<String> addedMeshes = new LinkedHashSet<>();
		for (PartView p : added)
		{
			addedMeshes.add(p.mesh());
		}
		List<MeshView> meshes = new ArrayList<>();
		for (String id : addedMeshes)
		{
			meshes.add(new MeshView(id, madePartOfId.get(id).name()));
		}
		return new Change(removed, added, meshes, structure.check(recipes, changed), !undo.isEmpty());
	}

	/** The structure with each placement mapped (to null: left out), and only the joints and flat plates kept. */
	private Structure rebuilt(UnaryOperator<Placement> map, Predicate<Joint> keepJoint, Predicate<FlatPlate> keepPlate)
	{
		Structure s = new Structure(structure.scale());
		for (Placement p : structure.placements())
		{
			Placement q = map.apply(p);
			if (q != null)
			{
				s.place(q.name(), q.part(), q.cell(), q.rotation());
			}
		}
		for (Joint j : structure.joints())
		{
			if (keepJoint.test(j))
			{
				s.join(j.a(), j.b(), j.cell(), j.toward(), j.kind());
				int i = s.joints().size() - 1;
				for (Stiffener st : j.stiffeners())
				{
					s.stiffen(i, st);
				}
			}
		}
		for (FlatPlate f : structure.plates())
		{
			if (keepPlate.test(f))
			{
				s.addPlate(f);
			}
		}
		return s;
	}

	private Placement placedPart(String name)
	{
		for (Placement p : structure.placements())
		{
			if (p.name().equals(name))
			{
				return p;
			}
		}
		throw new IllegalArgumentException(name == null ? "No part named" : "No placed part named " + name
				+ (name.matches("(joint|axle|plate) \\d+: .*") ? ": a joint's, an axle's or a flat plate's own parts follow from the placed parts" : ""));
	}

	private String freeName(String prefix)
	{
		Set<String> taken = new HashSet<>();
		for (Placement p : structure.placements())
		{
			taken.add(p.name());
		}
		for (int n = 1; ; n++)
		{
			if (!taken.contains(prefix + n))
			{
				return prefix + n;
			}
		}
	}

	/**
	 * The structure as the page gets it: its name and file, the lattice step in mm, the meshes the parts use, the parts,
	 * and whether there is a click to undo.
	 */
	public record View(String name, String file, double quarter, List<MeshView> meshes, List<PartView> parts, boolean canUndo)
	{
	}

	/** A mesh, fetched from {@code /api/mesh/{id}}, and the name of the made part it is the shape of. */
	public record MeshView(String id, String part)
	{
	}

	/**
	 * A part: its name in the structure, its mesh's id, its 4 by 4 matrix in mm, column-major, and whether it is placed
	 * (a bar, a brace, a foot: one the clicks act on) rather than one a joint, an axle or a flat plate adds.
	 */
	public record PartView(String name, String mesh, double[] matrix, boolean placed)
	{
		boolean sameAs(PartView o)
		{
			return name.equals(o.name) && mesh.equals(o.mesh) && Arrays.equals(matrix, o.matrix) && placed == o.placed;
		}
	}

	/**
	 * What a click changed: the names of the parts that went (a part that moved is among them, and among the added),
	 * the parts that came, the meshes those use (the page fetches those it lacks), the quick check's problems, and
	 * whether there is a click to undo.
	 */
	public record Change(List<String> removed, List<PartView> added, List<MeshView> meshes, List<String> problems, boolean canUndo)
	{
	}
}
