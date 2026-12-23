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
import org.abstractica.smartcubes.structure.PlateChooser;
import org.abstractica.smartcubes.structure.Rotation;
import org.abstractica.smartcubes.structure.Stiffener;
import org.abstractica.smartcubes.structure.Structure;
import org.abstractica.smartcubes.structure.StructureFile;
import org.abstractica.smartcubes.structure.Vec3i;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.LinkOption;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Deque;
import java.util.HashMap;
import java.util.HashSet;
import java.util.IdentityHashMap;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Predicate;
import java.util.function.UnaryOperator;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * The structure the editor keeps, and what the page is sent about it: every placed part with the id of its mesh and its
 * matrix ({@link PartMatrix}), and one GLB mesh per distinct made part, made the first time a part of it is shown: a
 * simplified shape ({@link DisplayShapes}), for the page to draw fast. The checks and the print files use the exact parts.
 * <p>
 * The page's clicks change it (PLAN.md phase 9): {@link #add} a bar, a brace or a foot against a picked face, {@link #turn} a part a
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
	/** The parts whose clicked cell is found from their bounding box: bars and bricks, whose bounding box is their cells' (a brace's or a foot's is not). */
	private static final java.util.regex.Pattern BAR = java.util.regex.Pattern.compile("Cube\\d+x\\d+x\\d+");
	/** How many clicks can be undone. */
	public static final int UNDO_DEPTH = 200;

	/** Print files are made at this many segments a circle (PartsList: make the structure at 128 to print it). */
	public static final int PRINT_RESOLUTION = 128;

	private final Path file;
	/** The file's leading comment lines (and blank lines among them), written back first on save: StructureFile skips them. */
	private final String leadingComments;
	private final JavaCSG csg;
	private final JointRecipes recipes;
	private final PartCatalogue catalogue;
	private final DisplayShapes display;
	private final Map<String, MadePart> madeOfName = new LinkedHashMap<>();
	private final Map<MadePart, String> idOfPart = new IdentityHashMap<>();
	private final Map<String, MadePart> madePartOfId = new LinkedHashMap<>();
	private final Map<String, byte[]> glbOfId = new LinkedHashMap<>();
	private final Deque<Structure> undo = new ArrayDeque<>();

	private Structure structure;
	private List<PlacedPart> parts;
	private List<PartView> partViews;

	private EditorStructure(Path file, String leadingComments, Structure structure, JavaCSG csg)
	{
		this.file = file;
		this.leadingComments = leadingComments;
		this.csg = csg;
		this.recipes = new JointRecipes(csg, structure.scale(), ANGULAR_RESOLUTION);
		this.catalogue = new PartCatalogue(csg, structure.scale(), ANGULAR_RESOLUTION);
		this.display = new DisplayShapes(csg, structure.scale());
		for (Placement p : structure.placements())
		{
			madeOfName.putIfAbsent(p.part().name(), p.part());
		}
		show(structure);
	}

	/**
	 * Reads the structure in {@code file} and makes its meshes. A file that is not there yet, or holds nothing but blanks,
	 * is a new structure with no parts (at scale 1), written there on the first save; a missing file's folder must exist,
	 * and a link that leads nowhere is refused. A file whose existence cannot be checked (a folder that may not be
	 * searched) is read, and so refused with the reading's error, never opened empty.
	 */
	public static EditorStructure load(Path file) throws IOException
	{
		JavaCSG csg = JavaCSGFactory.createManifold();
		if (Files.isSymbolicLink(file) && Files.notExists(file))
		{
			throw new IOException(file + " is a link that leads nowhere (" + Files.readSymbolicLink(file) + "): saving would replace the link");
		}
		if (Files.notExists(file)) // not "!exists": a file that cannot be checked (permission denied) is not new, reading it fails loudly
		{
			Path folder = file.toAbsolutePath().normalize().getParent();
			if (folder == null || !Files.isDirectory(folder))
			{
				throw new IOException("No folder " + folder + " to start a new structure " + file.getFileName() + " in");
			}
			return new EditorStructure(file, "", new Structure(1.0), csg);
		}
		String text = Files.readString(file);
		Structure s = text.isBlank() ? new Structure(1.0) : StructureFile.read(text, csg, ANGULAR_RESOLUTION);
		return new EditorStructure(file, leadingComments(text), s, csg);
	}

	/** An empty structure to practise on, at scale 1: it has no file, so it cannot be saved or printed. */
	public static EditorStructure practice()
	{
		return new EditorStructure(null, "", new Structure(1.0), JavaCSGFactory.createManifold());
	}

	private void refuseIfPractice(String what)
	{
		if (file == null)
		{
			throw new IllegalArgumentException("The tutorial's practice structure is not " + what + ": go back to your own first");
		}
	}

	/** The lines before the first that is neither empty nor a {@code #} comment, each ending in a line break; "" when none is a comment. */
	static String leadingComments(String text)
	{
		StringBuilder sb = new StringBuilder();
		boolean any = false;
		for (String line : text.split("\n", -1))
		{
			String l = line.strip();
			if (!l.isEmpty() && !l.startsWith("#"))
			{
				break;
			}
			any |= l.startsWith("#");
			sb.append(line.endsWith("\r") ? line.substring(0, line.length() - 1) : line).append('\n');
		}
		return any ? sb.toString() : "";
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
		List<PlacedPart> coarse = null; // the same parts made coarse, asked for only when there is a shape not drawn before
		for (int i = 0; i < all.size(); i++)
		{
			PlacedPart p = all.get(i);
			String id = idOfPart.get(p.part());
			if (id == null)
			{
				coarse = coarse == null ? display.coarseParts(s) : coarse;
				if (!coarse.get(i).name().equals(p.name()) || !coarse.get(i).part().name().equals(p.part().name()))
				{
					throw new IllegalStateException("The coarse parts are not in the parts' order: " + coarse.get(i).name() + " for " + p.name());
				}
				id = meshIdOf(p.part(), coarse.get(i).part());
			}
			views.add(new PartView(p.name(), id, PartMatrix.of(p, s.quarter()), placed.contains(p.name())));
		}
		this.structure = s;
		this.parts = List.copyOf(all);
		this.partViews = List.copyOf(views);
	}

	/** The id of a part not seen before: its shape's, or a new one, with the simplified mesh of {@code coarse}, the same part made coarse. */
	private String meshIdOf(MadePart part, MadePart coarse)
	{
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
		glbOfId.put(id, TriangleMesh.of(csg, display.of(coarse)).glb());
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
		String name = file == null ? "practice" : file.getFileName().toString().replaceFirst("\\.txt$", "");
		return new View(name, file == null ? "" : file.toString(), structure.quarter(), meshViews, partViews, !undo.isEmpty());
	}

	/** Measures every part where it sits, as the check after a click needs and then keeps: else the first click waits for it (seconds, on the stand). */
	public synchronized void measure()
	{
		structure.check(recipes, Set.of());
	}

	/** The full check, every pair of parts measured for overlap: about 10 s for the printer stand. */
	public synchronized List<String> checkAll()
	{
		return structure.check(recipes);
	}

	/** Adds a bar: {@link #add(String, double[], double[], int, String)} with part {@code "bar"}. */
	public synchronized Change add(String nextTo, double[] point, double[] ray, int length)
	{
		return add(nextTo, point, ray, length, null);
	}

	/**
	 * Adds a part against a face of the placed part {@code nextTo}: {@code part} is {@code "bar"} (also when null), a bar
	 * {@code Cube<length>x1x1}; {@code "brace"}, a brace {@code CrossBrick<length>x1x1}, 2 to {@link #LONGEST_BRACE} cells
	 * long as printed; or {@code "foot"}, the printer stand's foot {@code PrinterStand} (the length is not used). The page
	 * sends the point hit ({@code point}, mm) and the direction it was looking along ({@code ray}).
	 * <p>
	 * The clicked cell and the way out of it: against a bar ({@code Cube...}), where the ray enters the bar's bounding box
	 * ({@link #entryFace}), so a click on a chamfer, a dimple or deep in a hole still counts as the face it was made
	 * through (the hit face's own normal would not), the cell the bar's under that entry point; against a brace or a foot,
	 * whose bounding box is not its cells', from its own holes ({@link #holeFace}).
	 * <p>
	 * The new part's first cell is two cells out from the clicked cell, leaving the 8 mm a joint takes. A bar runs straight
	 * out from the face. A brace or a foot is turned by the first of {@link Rotation#all()} that gives it a hole on its first
	 * cell's face toward the clicked part, looking back at it; refused when none does. Named {@code bar k}, {@code brace k}
	 * or {@code foot k}, the first free k. It is not joined: joints are picked in a later step.
	 * <p>
	 * On a structure with no parts, {@code nextTo} is null (nothing to pick) and the first part goes in cell (0, 0, 0) as
	 * it is made (a bar or brace along x); with parts, a part to add against must be named.
	 */
	public synchronized Change add(String nextTo, double[] point, double[] ray, int length, String part)
	{
		String kind = part == null ? "bar" : part;
		if (!List.of("bar", "brace", "foot").contains(kind))
		{
			throw new IllegalArgumentException("The editor adds a bar, brace or foot, not " + part);
		}
		if (kind.equals("bar") && (length < 1 || length > LONGEST_BAR))
		{
			throw new IllegalArgumentException("A bar is 1 to " + LONGEST_BAR + " cells long, not " + length);
		}
		if (kind.equals("brace") && (length < 2 || length > LONGEST_BRACE))
		{
			throw new IllegalArgumentException("A brace is 2 to " + LONGEST_BRACE + " cells long, as printed, not " + length);
		}
		String partName = switch (kind)
		{
			case "brace" -> "CrossBrick" + length + "x1x1";
			case "foot" -> "PrinterStand";
			default -> "Cube" + length + "x1x1";
		};
		if (nextTo == null && structure.placements().isEmpty())
		{
			Structure first = structure.copy();
			first.place(freeName(kind + " "), madeOfName.computeIfAbsent(partName, catalogue::part), Vec3i.ZERO, Rotation.IDENTITY);
			return change(first);
		}
		if (nextTo == null)
		{
			throw new IllegalArgumentException("Pick a part to add the " + kind + " against");
		}
		Placement clicked = placedPart(nextTo);
		Vec3i cellHit;
		Direction out;
		if (BAR.matcher(clicked.part().name()).matches())
		{
			double[] box = ShapeCheck.boundingBox(clicked.placed().solid(csg, structure.quarter()));
			Entry entry = entryFace(box, point, ray);
			out = entry.face();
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
			cellHit = new Vec3i(c[0], c[1], c[2]);
		}
		else
		{
			HoleFace face = holeFace(clicked, point, ray);
			cellHit = face.cell();
			out = face.out();
		}
		Vec3i at = cellHit.plus(Vec3i.of(out).times(2));
		MadePart made = madeOfName.computeIfAbsent(partName, catalogue::part);
		String name = freeName(kind + " ");
		Rotation turn = null;
		for (Rotation r : Rotation.all())
		{
			if (kind.equals("bar") ? r.apply(Direction.X_PLUS) == out // a bar is made along +x
					: looksBack(new Placement(name, made, at, r), at, out))
			{
				turn = r;
				break;
			}
		}
		if (turn == null)
		{
			throw new IllegalArgumentException("No way to turn a " + partName + " so a hole of its first cell looks back at " + nextTo);
		}
		Structure next = structure.copy();
		next.place(name, made, at, turn);
		return change(next);
	}

	/** The longest brace, in cells: the catalogue's braces are CrossBrick2x1x1 to CrossBrick12x1x1, as printed. */
	public static final int LONGEST_BRACE = 12;

	/**
	 * Whether the placed part {@code p} has a hole opening on the face of its first cell {@code at} toward {@code -out},
	 * facing {@code -out}: the face 12 mm from the cell's centre, within a hundredth of a mm (at the structure's scale).
	 */
	private boolean looksBack(Placement p, Vec3i at, Direction out)
	{
		double scale = structure.scale(), cell = structure.cellSize();
		double[] want = new double[3];
		for (int k = 0; k < 3; k++)
		{
			want[k] = cell * at.get(k) + 12 * scale - 12 * scale * Vec3i.of(out).get(k);
		}
		for (ConnectionPoint h : p.placed().points(structure.quarter()))
		{
			if (h.kind() == Kind.HOLE && h.direction() == out.opposite() && Math.abs(h.x() - want[0]) < 0.01 * scale
					&& Math.abs(h.y() - want[1]) < 0.01 * scale && Math.abs(h.z() - want[2]) < 0.01 * scale)
			{
				return true;
			}
		}
		return false;
	}

	/** The clicked cell of a part and the way out of it, found from one of its holes. */
	record HoleFace(Vec3i cell, Direction out)
	{
	}

	/**
	 * Where a click on a brace or a foot went in, from the part's own holes rather than its bounding box (which is not its
	 * cells'): of its hole openings that face the viewer (direction · ray &lt; 0) and whose cell (the opening less 12 mm
	 * along its direction) is the centre of one of the structure's cells, the one nearest the point hit. Its cell, and its
	 * direction as the way out. Refused when there is none.
	 */
	HoleFace holeFace(Placement part, double[] point, double[] ray)
	{
		if (point == null || point.length != 3 || ray == null || ray.length != 3)
		{
			throw new IllegalArgumentException("The point and the ray are three numbers each");
		}
		if (!Double.isFinite(point[0] + point[1] + point[2]) || !Double.isFinite(ray[0] + ray[1] + ray[2]))
		{
			throw new IllegalArgumentException("No ray along " + Arrays.toString(ray) + " from " + Arrays.toString(point));
		}
		double scale = structure.scale(), cell = structure.cellSize();
		HoleFace best = null;
		double bestDistance = Double.POSITIVE_INFINITY;
		for (ConnectionPoint h : part.placed().points(structure.quarter()))
		{
			Direction d = h.direction();
			if (h.kind() != Kind.HOLE || d.x * ray[0] + d.y * ray[1] + d.z * ray[2] >= 0)
			{
				continue;
			}
			double[] opening = {h.x(), h.y(), h.z()};
			int[] c = new int[3];
			boolean centre = true;
			for (int k = 0; k < 3; k++)
			{
				double n = (opening[k] - 12 * scale * Vec3i.of(d).get(k) - 12 * scale) / cell; // cell c is centred on (16 c + 12) mm
				c[k] = (int) Math.round(n);
				centre &= Math.abs(n - c[k]) < 1e-6;
			}
			if (!centre)
			{
				continue;
			}
			double distance = sq(opening[0] - point[0]) + sq(opening[1] - point[1]) + sq(opening[2] - point[2]);
			if (distance < bestDistance)
			{
				bestDistance = distance;
				best = new HoleFace(new Vec3i(c[0], c[1], c[2]), d);
			}
		}
		if (best == null)
		{
			throw new IllegalArgumentException("No hole of " + part.name() + " faces the way you looked: click a face of it with a hole in it");
		}
		return best;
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
	 * its clickers, plates and stiffening plates; an axle that ran through it goes or shortens with it. A part of one of the
	 * joint's stiffening plates (the plate, or a base clicker through one of its tiles) removes only that stiffener
	 * ({@link #stiffenerOf}).
	 */
	public synchronized Change unjoin(String partName)
	{
		int i = numberIn(partName, "joint");
		boolean known = parts.stream().anyMatch(p -> p.name().equals(partName));
		if (i < 0 || i >= structure.joints().size() || !known)
		{
			throw new IllegalArgumentException(partName == null ? "No part named" : partName + " is not a part of a joint"
					+ (partName.matches("axle \\d+: .*") ? ": an axle comes with its bearing joints; remove one of them" : ""));
		}
		Joint gone = structure.joints().get(i);
		int k = stiffenerOf(i, partName);
		if (k >= 0)
		{
			List<Stiffener> kept = new ArrayList<>(gone.stiffeners());
			kept.remove(k);
			Joint less = new Joint(gone.a(), gone.b(), gone.cell(), gone.toward(), gone.kind(), kept);
			return change(rebuiltMapping(p -> p, j -> j == gone ? less : j, f -> true));
		}
		return change(rebuilt(p -> p, j -> j != gone, f -> true));
	}

	/**
	 * The number n in a name {@code "<word> n: ..."}, or -1 when the name is not one (or the number is too large to be
	 * one).
	 */
	private static int numberIn(String partName, String word)
	{
		java.util.regex.Matcher m = java.util.regex.Pattern.compile(word + " (\\d{1,9}): .*").matcher(partName == null ? "" : partName);
		return m.matches() ? Integer.parseInt(m.group(1)) : -1;
	}

	/**
	 * Which of joint {@code i}'s stiffeners the part {@code partName} belongs to, or -1 for the joint's own parts. Told
	 * apart by what the joint has without each stiffener: the names of joint i's parts now, less those it has with that
	 * stiffener left out, counted as a multiset, are that stiffener's parts. Not by the names' words: a part name is free
	 * text, so "joint 0: base clicker at ..." could also be a joint's own plate on a part so named.
	 */
	private int stiffenerOf(int i, String partName)
	{
		Joint j = structure.joints().get(i);
		Map<String, Integer> now = countNames(structure.jointParts(i, recipes));
		for (int k = 0; k < j.stiffeners().size(); k++)
		{
			List<Stiffener> kept = new ArrayList<>(j.stiffeners());
			kept.remove(k);
			Joint less = new Joint(j.a(), j.b(), j.cell(), j.toward(), j.kind(), kept);
			Map<String, Integer> without = countNames(rebuiltMapping(p -> p, o -> o == j ? less : o, f -> true).jointParts(i, recipes));
			if (now.getOrDefault(partName, 0) > without.getOrDefault(partName, 0))
			{
				return k;
			}
		}
		return -1;
	}

	private static Map<String, Integer> countNames(List<PlacedPart> parts)
	{
		Map<String, Integer> count = new HashMap<>();
		for (PlacedPart p : parts)
		{
			count.merge(p.name(), 1, Integer::sum);
		}
		return count;
	}

	/** Removes the flat plate whose part {@code partName} is (a name {@code "plate k: ..."}): the plate and its base clickers. */
	public synchronized Change removePlate(String partName)
	{
		int k = numberIn(partName, "plate");
		boolean known = parts.stream().anyMatch(p -> p.name().equals(partName));
		if (k < 0 || k >= structure.plates().size() || !known)
		{
			throw new IllegalArgumentException(partName == null ? "No part named" : partName + " is not a part of a flat plate");
		}
		FlatPlate gone = structure.plates().get(k);
		return change(rebuilt(p -> p, j -> true, f -> f != gone));
	}

	/**
	 * Adds to the fixed joint whose part {@code partName} is (a {@code "joint i: ..."} part) the first stiffening plate of
	 * {@link Structure#stiffenersThatFit} it does not have yet. Refused for a turning joint (a plate would hold it still)
	 * and when none fits.
	 */
	public synchronized Change stiffen(String partName)
	{
		int i = numberIn(partName, "joint");
		boolean known = parts.stream().anyMatch(p -> p.name().equals(partName));
		if (i < 0 || i >= structure.joints().size() || !known)
		{
			throw new IllegalArgumentException(partName == null ? "No part named" : "Pick a part of a fixed joint to stiffen it, not " + partName);
		}
		Joint j = structure.joints().get(i);
		if (j.rotating())
		{
			throw new IllegalArgumentException("Joint " + i + " (" + j.a() + " to " + j.b() + ") turns (" + j.kind()
					+ "): a stiffening plate would hold it still");
		}
		for (Stiffener s : structure.stiffenersThatFit(i, recipes))
		{
			if (!j.stiffeners().contains(s))
			{
				Structure next = structure.copy();
				next.stiffen(i, s);
				return change(next);
			}
		}
		throw new IllegalArgumentException("No more stiffening plates fit at joint " + i + " (" + j.a() + " to " + j.b() + ")");
	}

	/**
	 * Chooses the structure's plates ({@link PlateChooser}) and adds them, one undo step. The chooser measures its candidates
	 * against the structure as it stands, plates included: one whose tile lies on a face a plate covers already adds a
	 * joint problem, and one that overlaps a plate there overlaps, so neither is offered. As a guard, a chosen plate with a
	 * tile on a face already covered, or a corner the joint has already, is left out all the same (counted in
	 * {@link PlatesChange#leftOut}). The bare joints are the fixed ones with no plate after it, old or new, and why. Slow on a
	 * big structure: a cross about 3 s, the printer stand from bare nearly two minutes.
	 */
	public synchronized PlatesChange choosePlates()
	{
		return addChoice(new PlateChooser(structure.copy(), recipes).choose());
	}

	/**
	 * Adds a choice's plates as {@link #choosePlates} does, with its guard: a plate with a tile on a face already covered
	 * (by a plate there before or one added earlier in the choice), or a corner the joint has already, is left out. Its own
	 * method so a test can hand it a choice the chooser would not make, and see the guard fire.
	 */
	synchronized PlatesChange addChoice(PlateChooser.Choice choice)
	{
		Set<Stiffener.Face> covered = coveredFaces(structure);
		Structure next = structure.copy();
		int added = 0, leftOut = 0;
		for (PlateChooser.Candidate c : choice.chosen())
		{
			List<Stiffener.Tile> tiles = c.plate() != null ? c.plate().tiles() : c.stiffener().tiles(next.joints().get(c.joint()));
			boolean twice = tiles.stream().anyMatch(t -> covered.contains(t.face()))
					|| (c.stiffener() != null && next.joints().get(c.joint()).stiffeners().contains(c.stiffener()));
			if (twice)
			{
				leftOut++;
				continue;
			}
			tiles.forEach(t -> covered.add(t.face()));
			if (c.plate() != null)
			{
				next.addPlate(c.plate());
			}
			else
			{
				next.stiffen(c.joint(), c.stiffener());
			}
			added++;
		}
		Map<Integer, String> why = new HashMap<>();
		choice.bare().forEach(b -> why.put(b.joint(), b.why()));
		Set<Integer> plated = platedJoints(next);
		List<BareJoint> bare = new ArrayList<>();
		for (int i = 0; i < next.joints().size(); i++)
		{
			Joint j = next.joints().get(i);
			if (!j.rotating() && !plated.contains(i))
			{
				bare.add(new BareJoint(i, j.a(), j.b(), why.getOrDefault(i, "its chosen plate was left out: it would lie on a plate already there")));
			}
		}
		Change c = added == 0 ? new Change(List.of(), List.of(), List.of(), structure.check(recipes, Set.of()), !undo.isEmpty()) : change(next);
		return new PlatesChange(c, added, leftOut, bare);
	}

	/** Every face a stiffening plate's or a flat plate's tile covers. */
	private static Set<Stiffener.Face> coveredFaces(Structure s)
	{
		Set<Stiffener.Face> faces = new HashSet<>();
		for (Joint j : s.joints())
		{
			for (Stiffener st : j.stiffeners())
			{
				st.tiles(j).forEach(t -> faces.add(t.face()));
			}
		}
		for (FlatPlate f : s.plates())
		{
			f.tiles().forEach(t -> faces.add(t.face()));
		}
		return faces;
	}

	/**
	 * The fixed joints a plate holds, as {@link PlateChooser} counts them: those with a stiffening plate, and those a flat
	 * plate spans (two neighbouring tiles on the joint's two parts, at its two cells).
	 */
	static Set<Integer> platedJoints(Structure s)
	{
		Set<Integer> plated = new HashSet<>();
		List<Joint> joints = s.joints();
		for (int i = 0; i < joints.size(); i++)
		{
			if (!joints.get(i).stiffeners().isEmpty())
			{
				plated.add(i);
			}
		}
		for (FlatPlate f : s.plates())
		{
			Vec3i out = Vec3i.of(f.facing()).times(3);
			for (int[] pair : f.neighbours())
			{
				Stiffener.Tile a = f.tiles().get(pair[0]), b = f.tiles().get(pair[1]);
				Set<Vec3i> cells = Set.of(a.face().at().minus(out), b.face().at().minus(out));
				for (int i = 0; i < joints.size(); i++)
				{
					Joint j = joints.get(i);
					if (!j.rotating() && !a.part().equals(b.part()) && Set.of(j.a(), j.b()).equals(Set.of(a.part(), b.part()))
							&& Set.of(j.centre(), j.centre().plus(Vec3i.of(j.toward()).times(8))).equals(cells))
					{
						plated.add(i);
					}
				}
			}
		}
		return plated;
	}

	/** What choosing plates did: the change (one undo step; none when nothing was added), how many plates it added, how many it left out, and the fixed joints still bare. */
	public record PlatesChange(Change change, int added, int leftOut, List<BareJoint> bare)
	{
	}

	/** A fixed joint with no plate, its two parts, and why. */
	public record BareJoint(int joint, String a, String b, String why)
	{
	}

	/**
	 * Writes the print files ({@link PartsList#save}: one STL per printed part and {@code parts.txt}) into {@code folder}.
	 * The parts are made again at {@link #PRINT_RESOLUTION} segments a circle, as PartsList says to: the structure is
	 * read back from its file text at that resolution. A folder with a path component named {@code FinalParts} (the print
	 * projects') is refused, also when a link leads there; so is a folder whose {@code parts.txt} is a link (the list would
	 * be written through it). An STL file there that is a link is replaced by the file, the link's target left alone.
	 */
	public synchronized PrintView printFiles(Path folder) throws IOException
	{
		refuseIfPractice("printed");
		Path where = folder.toAbsolutePath().normalize();
		// the path as written, and where it really leads: a link into FinalParts is refused too
		Path existing = where;
		while (existing != null && !Files.exists(existing))
		{
			existing = existing.getParent();
		}
		Path real = existing == null ? where : existing.toRealPath().resolve(existing.relativize(where));
		List<Path> paths = new ArrayList<>(List.of(where, real));
		paths.addAll(linkTargets(where)); // a link that leads nowhere yet (toRealPath stops before it) is read as written
		for (Path p : paths)
		{
			for (Path name : p)
			{
				if (name.toString().equalsIgnoreCase("FinalParts"))
				{
					throw new IllegalArgumentException("Not into " + folder + ": FinalParts holds the printed parts' print projects");
				}
			}
		}
		if (Files.isSymbolicLink(where.resolve("parts.txt")))
		{
			throw new IllegalArgumentException("Not into " + folder + ": its parts.txt is a link, and the list would be written through it");
		}
		Structure fine = StructureFile.read(StructureFile.text(structure), csg, PRINT_RESOLUTION);
		PartsList list = PartsList.of(fine, new JointRecipes(csg, fine.scale(), PRINT_RESOLUTION));
		List<String> earlier = earlierPrint(where);
		List<Path> stls = list.save(csg, where);
		List<String> files = stls.stream().map(p -> p.getFileName().toString()).toList();
		List<String> removed = new ArrayList<>();
		for (String stl : earlier)
		{
			Path old = where.resolve(stl);
			if (!files.contains(stl) && where.equals(old.getParent()) && Files.isRegularFile(old, LinkOption.NOFOLLOW_LINKS))
			{
				Files.delete(old);
				removed.add(stl);
			}
		}
		return new PrintView(where.toString(), stls.size(), files, removed);
	}

	/**
	 * The STL files an earlier print wrote into {@code folder}: one {@code <name>.stl} for each {@code "<count> x <name>"}
	 * line of the {@code parts.txt} there ({@link PartsList#text}), none when there is no such file. Only these may be
	 * removed on printing again: anything else in the folder is the user's.
	 */
	private static List<String> earlierPrint(Path folder) throws IOException
	{
		Path list = folder.resolve("parts.txt");
		if (!Files.isRegularFile(list))
		{
			return List.of();
		}
		List<String> stls = new ArrayList<>();
		for (String line : Files.readAllLines(list, StandardCharsets.ISO_8859_1)) // any bytes read: a list not in UTF-8 names nothing printable, it does not stop printing
		{
			Matcher m = PARTS_LINE.matcher(line);
			if (m.matches())
			{
				stls.add(m.group(1) + ".stl");
			}
		}
		return stls;
	}

	private static final Pattern PARTS_LINE = Pattern.compile("\\d+ x (.+)");

	/**
	 * Where each link on the way to {@code where} says it leads, followed link by link (at most 40), also when it leads
	 * nowhere: each target with the rest of {@code where} after the link.
	 */
	private static List<Path> linkTargets(Path where) throws IOException
	{
		List<Path> targets = new ArrayList<>();
		Path prefix = where.getRoot();
		for (Path name : where)
		{
			prefix = prefix == null ? name : prefix.resolve(name);
			Path link = prefix;
			for (int hops = 0; hops < 40 && Files.isSymbolicLink(link); hops++)
			{
				Path parent = link.getParent();
				link = (parent == null ? Files.readSymbolicLink(link) : parent.resolve(Files.readSymbolicLink(link))).normalize();
				targets.add(link.resolve(prefix.relativize(where)));
			}
		}
		return targets;
	}

	/** The print files' folder ({@code print/<structure name>} under the working directory). */
	public synchronized Path defaultPrintFolder()
	{
		return Path.of("print", view().name());
	}

	/**
	 * Where the print files went, how many STLs, their file names, and the STLs of an earlier print into the same folder
	 * that this one no longer needs, removed.
	 */
	public record PrintView(String folder, int stls, List<String> files, List<String> oldFilesRemoved)
	{
	}

	/**
	 * Writes the structure to the file it was loaded from ({@link StructureFile}), its leading comment lines first; returns
	 * that file. Atomic: written to a temporary file in the same folder, then moved over it, with the file's permissions; a
	 * link is followed and stays a link.
	 */
	public synchronized Path save() throws IOException
	{
		refuseIfPractice("saved");
		String text = leadingComments + StructureFile.text(structure);
		// a link is followed, so the file it leads to is written and the link stays; the file keeps its permissions
		Path target = Files.exists(file) ? file.toRealPath() : file.toAbsolutePath();
		Path folder = target.getParent();
		Path temp = Files.createTempFile(folder, "." + target.getFileName(), ".tmp");
		try
		{
			Files.writeString(temp, text);
			if (Files.exists(target) && Files.getFileStore(target).supportsFileAttributeView("posix"))
			{
				Files.setPosixFilePermissions(temp, Files.getPosixFilePermissions(target));
			}
			try
			{
				Files.move(temp, target, StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING);
			}
			catch (AtomicMoveNotSupportedException e)
			{
				Files.move(temp, target, StandardCopyOption.REPLACE_EXISTING);
			}
		}
		finally
		{
			Files.deleteIfExists(temp);
		}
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
		return rebuiltMapping(map, j -> keepJoint.test(j) ? j : null, keepPlate);
	}

	/** The structure with each placement and joint mapped (to null: left out), and only the flat plates kept. */
	private Structure rebuiltMapping(UnaryOperator<Placement> map, UnaryOperator<Joint> mapJoint, Predicate<FlatPlate> keepPlate)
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
			Joint k = mapJoint.apply(j);
			if (k != null)
			{
				s.join(k.a(), k.b(), k.cell(), k.toward(), k.kind());
				int i = s.joints().size() - 1;
				for (Stiffener st : k.stiffeners())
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
