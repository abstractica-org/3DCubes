package org.abstractica.smartcubes.structure;

import org.abstractica.javacsg.JavaCSG;
import org.abstractica.smartcubes.base.MadePart;
import org.abstractica.smartcubes.baseline.ShapeCheck;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;

/**
 * What a structure is built from (PLAN.md, phase 8: an assembly "gives the parts list and the print files"): each
 * different part once with how many are needed, the placed parts and the joints' clickers and plates together.
 * Parts are told apart by their name ({@link MadePart#name()}), so a bar made as 1 by 3 by 1 and one made as 3 by 1 by 1
 * are two rows although they print alike: place the long bar turned instead. Two different shapes under one
 * name are refused.
 * <p>
 * The thrust bearing is bought, not printed: the list counts it and {@link #save} writes no file for it. A bearing
 * joint's axle is in its recipe ({@link JointRecipes#axleParts}) when the structure has one for it ({@link Structure#axles});
 * {@link #text} says how many bearing joints have none (the structure's check says why).
 */
public record PartsList(List<Row> rows, int jointsWithoutAxle)
{
	/** One kind of part: {@code count} of it are needed. */
	public record Row(MadePart part, int count, boolean bought)
	{
	}

	public PartsList
	{
		rows = List.copyOf(rows);
	}

	/** The printed parts by name, then the bought ones. */
	public static PartsList of(Structure structure, JointRecipes recipes)
	{
		Map<String, Row> byName = new TreeMap<>();
		for (PlacedPart placed : structure.parts(recipes))
		{
			MadePart part = placed.part();
			Row row = byName.get(part.name());
			if (row != null && !alike(row.part(), part))
			{
				throw new IllegalArgumentException("Two parts named " + part.name()
						+ " differ in shape or points, or were made at different angular resolutions");
			}
			byName.put(part.name(), row == null ? new Row(part, 1, recipes.bought(part)) : new Row(row.part(), row.count() + 1, row.bought()));
		}
		List<Row> rows = new ArrayList<>(byName.values());
		rows.sort(Comparator.comparing(Row::bought)); // stable: each half stays in name order
		Set<Integer> held = new HashSet<>();
		structure.axles().forEach(a -> held.addAll(a.joints()));
		int withoutAxle = 0;
		for (int i = 0; i < structure.joints().size(); i++)
		{
			withoutAxle += structure.joints().get(i).kind() == JointKind.ROTATING_BEARING && !held.contains(i) ? 1 : 0;
		}
		return new PartsList(rows, withoutAxle);
	}

	private static boolean alike(MadePart a, MadePart b)
	{
		if (a == b)
		{
			return true;
		}
		double va = ShapeCheck.volume(a.shape()), vb = ShapeCheck.volume(b.shape());
		return a.points().equals(b.points()) && Math.abs(va - vb) <= 1e-6 * va;
	}

	/** One line per row, "count x name", and what is missing from the list. */
	public String text()
	{
		StringBuilder sb = new StringBuilder();
		for (Row r : rows)
		{
			sb.append(r.count()).append(" x ").append(r.bought() ? "16 mm thrust ball bearing (bought)" : r.part().name()).append('\n');
		}
		if (jointsWithoutAxle > 0)
		{
			sb.append("Not in the list: the axle of each bearing joint that cannot have one (").append(jointsWithoutAxle).append(")\n");
		}
		return sb.toString();
	}

	/**
	 * Writes one STL per printed part, {@code <name>.stl}, lying as it is printed, into {@code dir} (made if missing), and the
	 * list itself as {@code parts.txt}. Returns the STL files. Files already there under other names are left alone.
	 * The parts are as fine as they were made: make the structure at an angular resolution of 128 to print it.
	 */
	public List<Path> save(JavaCSG csg, Path dir) throws IOException
	{
		Files.createDirectories(dir);
		List<Path> files = new ArrayList<>();
		for (Row r : rows)
		{
			if (!r.bought())
			{
				Path file = dir.resolve(r.part().name() + ".stl");
				Files.deleteIfExists(file);
				csg.saveSTL(file.toString(), r.part().printShape());
				if (!Files.isRegularFile(file))
				{
					throw new IOException("No STL written at " + file);
				}
				files.add(file);
			}
		}
		Files.writeString(dir.resolve("parts.txt"), text());
		return files;
	}
}
