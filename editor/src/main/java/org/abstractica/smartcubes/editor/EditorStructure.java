package org.abstractica.smartcubes.editor;

import org.abstractica.javacsg.JavaCSG;
import org.abstractica.javacsg.JavaCSGFactory;
import org.abstractica.smartcubes.base.MadePart;
import org.abstractica.smartcubes.base.connection.Direction;
import org.abstractica.smartcubes.structure.FlatPlate;
import org.abstractica.smartcubes.structure.Joint;
import org.abstractica.smartcubes.structure.JointRecipes;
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
 * the parts that went, the parts that came (a part that moved is both), the meshes the page has not had yet, and the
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

	public synchronized Structure structure()
	{
		return structure;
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
	 * Adds a bar {@code length} cells long against a face of the placed part {@code nextTo}: the face hit at {@code point}
	 * (mm), facing {@code normal} (the page sends the hit face's normal, turned as the part is; {@link #axisOf} takes the
	 * nearest axis). The bar
	 * starts one cell out from the part's cell under the point, leaving the 8 mm a joint takes, and runs straight out from
	 * the face. It is not joined: joints are picked in a later step.
	 */
	public synchronized Change add(String nextTo, double[] point, double[] normal, int length)
	{
		placedPart(nextTo);
		if (length < 1 || length > LONGEST_BAR)
		{
			throw new IllegalArgumentException("A bar is 1 to " + LONGEST_BAR + " cells long, not " + length);
		}
		if (point == null || point.length != 3)
		{
			throw new IllegalArgumentException("The point is three numbers, x, y and z in mm");
		}
		Direction out = axisOf(normal);
		double cell = structure.cellSize(), half = 12 * structure.scale(); // a bar is 24 mm thick: its faces 12 mm off its cells' centres
		double[] centre = {point[0] - half * out.x, point[1] - half * out.y, point[2] - half * out.z};
		int[] c = new int[3];
		for (int k = 0; k < 3; k++)
		{
			c[k] = (int) Math.round((centre[k] - half) / cell); // cell c is centred on (16 c + 12) mm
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

	/** Goes back to the structure before the last click; throws when there is none. */
	public synchronized Change undo()
	{
		if (undo.isEmpty())
		{
			throw new IllegalStateException("Nothing to undo");
		}
		return diff(undo.pop());
	}

	private Change change(Structure next)
	{
		Structure before = structure;
		Change c = diff(next);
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
		Set<String> meshesBefore = new HashSet<>(glbOfId.keySet());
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
		List<MeshView> meshes = new ArrayList<>();
		for (String id : glbOfId.keySet())
		{
			if (!meshesBefore.contains(id))
			{
				meshes.add(new MeshView(id, madePartOfId.get(id).name()));
			}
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
	 * The axis nearest a hit face's normal. A click often lands on a slanted face: a chamfer, a dimple, the wall of a hole;
	 * it is taken as the bar's face it is nearest to facing. A normal with no component of at least 0.5 is no unit vector.
	 */
	static Direction axisOf(double[] normal)
	{
		if (normal == null || normal.length != 3)
		{
			throw new IllegalArgumentException("The normal is three numbers");
		}
		int k = 0;
		for (int i = 1; i < 3; i++)
		{
			if (Math.abs(normal[i]) > Math.abs(normal[k]))
			{
				k = i;
			}
		}
		if (!(Math.abs(normal[k]) >= 0.5))
		{
			throw new IllegalArgumentException("No face faces " + Arrays.toString(normal));
		}
		int sign = normal[k] > 0 ? 1 : -1;
		return Direction.of(k == 0 ? sign : 0, k == 1 ? sign : 0, k == 2 ? sign : 0);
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
	 * the parts that came, the meshes not sent before, the quick check's problems, and whether there is a click to undo.
	 */
	public record Change(List<String> removed, List<PartView> added, List<MeshView> meshes, List<String> problems, boolean canUndo)
	{
	}
}
