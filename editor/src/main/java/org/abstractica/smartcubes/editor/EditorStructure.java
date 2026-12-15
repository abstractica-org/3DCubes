package org.abstractica.smartcubes.editor;

import org.abstractica.javacsg.JavaCSG;
import org.abstractica.javacsg.JavaCSGFactory;
import org.abstractica.smartcubes.base.MadePart;
import org.abstractica.smartcubes.structure.JointRecipes;
import org.abstractica.smartcubes.structure.PlacedPart;
import org.abstractica.smartcubes.structure.Structure;
import org.abstractica.smartcubes.structure.StructureFile;

import java.io.IOException;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.IdentityHashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * The structure the editor shows, and what the page is sent about it: every placed part with the id of its mesh and its
 * matrix ({@link PartMatrix}), and one GLB mesh per distinct made part, made once when the structure is loaded.
 * <p>
 * A mesh's id is its made part's name. Two made parts that share a name but are different objects with different shape
 * objects get the name with {@code ~2}, {@code ~3}, ... after it, so an id never stands for two shapes. (In the printer
 * stand every name is one object.)
 */
public final class EditorStructure
{
	/** Parts are made at this many segments a circle; the parts library is pinned at 32 or finer. */
	public static final int ANGULAR_RESOLUTION = 32;

	private final Path file;
	private final Structure structure;
	private final double quarter;
	private final List<PlacedPart> parts;
	private final List<String> meshIdOfPart = new ArrayList<>();
	private final Map<String, MadePart> madePartOfId = new LinkedHashMap<>();
	private final Map<String, byte[]> glbOfId = new LinkedHashMap<>();

	private EditorStructure(Path file, Structure structure, JavaCSG csg)
	{
		this.file = file;
		this.structure = structure;
		this.quarter = structure.quarter();
		JointRecipes recipes = new JointRecipes(csg, structure.scale(), ANGULAR_RESOLUTION);
		this.parts = List.copyOf(structure.parts(recipes));
		Map<MadePart, String> idOfPart = new IdentityHashMap<>();
		for (PlacedPart p : parts)
		{
			meshIdOfPart.add(idOfPart.computeIfAbsent(p.part(), this::newId));
		}
		for (Map.Entry<String, MadePart> e : madePartOfId.entrySet())
		{
			glbOfId.put(e.getKey(), TriangleMesh.of(csg, e.getValue().shape()).glb());
		}
	}

	/** Reads the structure in {@code file} and makes its meshes. */
	public static EditorStructure load(Path file) throws IOException
	{
		JavaCSG csg = JavaCSGFactory.createManifold();
		return new EditorStructure(file, StructureFile.load(file, csg, ANGULAR_RESOLUTION), csg);
	}

	private String newId(MadePart part)
	{
		String id = part.name();
		for (int n = 2; madePartOfId.containsKey(id); n++)
		{
			MadePart known = madePartOfId.get(id);
			if (known.shape() == part.shape())
			{
				return id;
			}
			id = part.name() + "~" + n;
		}
		madePartOfId.put(id, part);
		return id;
	}

	public Structure structure()
	{
		return structure;
	}

	public List<PlacedPart> parts()
	{
		return parts;
	}

	/** The id of the mesh of the {@code i}th part of {@link #parts()}. */
	public String meshId(int i)
	{
		return meshIdOfPart.get(i);
	}

	public List<String> meshIds()
	{
		return List.copyOf(glbOfId.keySet());
	}

	/** The GLB file of a mesh, or null if there is no such id. */
	public byte[] glb(String meshId)
	{
		return glbOfId.get(meshId);
	}

	/** What {@code GET /api/structure} answers. */
	public View view()
	{
		List<PartView> partViews = new ArrayList<>(parts.size());
		for (int i = 0; i < parts.size(); i++)
		{
			PlacedPart p = parts.get(i);
			partViews.add(new PartView(p.name(), meshIdOfPart.get(i), PartMatrix.of(p, quarter)));
		}
		List<MeshView> meshViews = new ArrayList<>();
		for (Map.Entry<String, MadePart> e : madePartOfId.entrySet())
		{
			meshViews.add(new MeshView(e.getKey(), e.getValue().name()));
		}
		String name = file.getFileName().toString().replaceFirst("\\.txt$", "");
		return new View(name, file.toString(), quarter, meshViews, partViews);
	}

	/** The structure as the page gets it: its name and file, the lattice step in mm, the meshes and the parts. */
	public record View(String name, String file, double quarter, List<MeshView> meshes, List<PartView> parts)
	{
	}

	/** A mesh, fetched from {@code /api/mesh/{id}}, and the name of the made part it is the shape of. */
	public record MeshView(String id, String part)
	{
	}

	/** A placed part: its name in the structure, its mesh's id and its 4 by 4 matrix in mm, column-major. */
	public record PartView(String name, String mesh, double[] matrix)
	{
	}
}
