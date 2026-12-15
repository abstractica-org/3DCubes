package org.abstractica.smartcubes.baseline;

import org.abstractica.javacsg.Geometry3D;
import org.abstractica.javacsg.JavaCSG;
import org.abstractica.javacsg.JavaCSGFactory;
import org.abstractica.javacsg.impl.baseimpl.manifold.JavaCSGBaseManifoldImpl;
import org.abstractica.smartcubes.Generate;
import org.abstractica.smartcubes.base.Features;
import org.abstractica.smartcubes.base.Part;
import org.abstractica.smartcubes.base.bricks.BasicBricks;
import org.abstractica.smartcubes.base.plates.SimplePlates;
import org.abstractica.smartcubes.base.plates.Vector2i;
import org.abstractica.smartcubes.base.plates.instances.*;

import java.lang.reflect.Method;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Stream;

/**
 * The before/after shape check of phase 7 (decision record
 * {@code decisions/2026-12-10-how-should-a-smartcubes-part-declare-where.md}): while the part code is
 * refactored to declare connection points, no part may change shape, and the pinning tests cannot see a
 * moved hole (they compare volume, area and bounding box only). So every part is made before a refactoring
 * step and again after it, and each pair is compared by shape with <b>zero</b> tolerance.
 * <p>
 * "Every part" is all of {@link Generate#parts()} (the 91 committed parts, name plates included), the 14
 * fixed-size plates in {@code plates/instances/}, {@code SimplePlates}' demo plate, and a few bar shapes
 * that are not in the catalogue but run the bar code's other loops (more than one cell across or high).
 * Run from {@code SmartCubes/}:
 *
 * <pre>
 * ShapeCheck save &lt;dir&gt;              make every part into &lt;dir&gt; (STL, Manifold)
 * ShapeCheck compare &lt;before&gt; &lt;after&gt; compare two such folders
 * </pre>
 *
 * A pair passes when the files are the same bytes, or else when the volume of (A−B)∪(B−A), computed by
 * Manifold in-process, is exactly zero. Anything else, a file missing on either side, or a number of
 * parts other than {@link #entries()} makes, fails, and the command exits 1.
 */
public final class ShapeCheck
{
	private ShapeCheck()
	{
	}

	/** One part to check: its file name under the folder, and how to make it. */
	public record Entry(String path, Function<JavaCSG, Geometry3D> make)
	{
	}

	public static List<Entry> entries()
	{
		List<Entry> e = new ArrayList<>();
		for (Generate.Part p : Generate.parts())
		{
			if (p.generable())
			{
				e.add(new Entry(p.path(), p.make()));
			}
		}
		for (Part plate : List.<Part>of(new Plate1x1(), new Plate2x1(), new Plate3x1(), new Plate4x1(), new Plate5x1(),
				new Plate6x1(), new Plate7x1(), new Plate8x1(), new Plate9x1(), new Plate10x1(), new Plate2x2(),
				new Plate3x2(), new Plate3x3(), new Plate3x3_4Holes()))
		{
			e.add(new Entry("extra/instances/" + plate.getName() + ".stl", csg -> plate.getGeometry(csg, 1.0, 128)));
		}
		e.add(new Entry("extra/SimplePlatesDemo.stl", ShapeCheck::simplePlatesDemo));
		for (int[] s : new int[][]{{2, 2, 1}, {1, 2, 3}, {3, 2, 2}, {1, 1, 2}})
		{
			e.add(new Entry("extra/bars/Cube" + s[0] + "x" + s[1] + "x" + s[2] + ".stl",
					csg -> new BasicBricks(csg, 1.0, 128).basicBrick(s[0], s[1], s[2])));
		}
		return e;
	}

	/** The plate SimplePlates' main makes; {@code generatePlate} is package-private, so it is reached by reflection. */
	private static Geometry3D simplePlatesDemo(JavaCSG csg)
	{
		Set<Vector2i> filled = new LinkedHashSet<>();
		for (int x = 0; x < 5; x++)
		{
			filled.add(new Vector2i(x, 0));
		}
		for (int y = 1; y < 3; y++)
		{
			filled.add(new Vector2i(2, y));
		}
		Set<Vector2i> holes = new LinkedHashSet<>(List.of(new Vector2i(0, 0), new Vector2i(2, 0), new Vector2i(4, 0), new Vector2i(2, 2)));
		try
		{
			Method m = SimplePlates.class.getDeclaredMethod("generatePlate", Set.class, Set.class);
			m.setAccessible(true);
			return (Geometry3D) m.invoke(new SimplePlates(csg, new Features(csg, 1, 128)), filled, holes);
		}
		catch (ReflectiveOperationException ex)
		{
			throw new IllegalStateException("SimplePlates.generatePlate(Set, Set) not reachable", ex);
		}
	}

	public static void main(String[] args) throws Exception
	{
		if (args.length == 2 && args[0].equals("save"))
		{
			save(Path.of(args[1]));
		}
		else if (args.length == 3 && args[0].equals("compare"))
		{
			if (!compare(Path.of(args[1]), Path.of(args[2])))
			{
				System.exit(1);
			}
		}
		else
		{
			System.err.println("usage: ShapeCheck save <dir> | ShapeCheck compare <before> <after>");
			System.exit(2);
		}
	}

	static void save(Path dir) throws Exception
	{
		int n = 0;
		for (Entry e : entries())
		{
			Path out = dir.resolve(e.path());
			Files.createDirectories(out.getParent());
			Files.deleteIfExists(out);
			JavaCSG csg = JavaCSGFactory.createManifold();
			csg.saveSTL(out.toString(), e.make().apply(csg));
			if (!Files.isRegularFile(out))
			{
				throw new IllegalStateException("No STL written for " + e.path());
			}
			n++;
			System.out.println("saved " + e.path());
		}
		System.out.println("saved " + n + " parts into " + dir);
	}

	static boolean compare(Path before, Path after) throws Exception
	{
		List<String> paths = new ArrayList<>();
		try (Stream<Path> s = Stream.concat(Files.walk(before), Files.walk(after)))
		{
			s.filter(p -> p.toString().endsWith(".stl")).forEach(p -> {
				Path rel = (p.startsWith(before) ? before : after).relativize(p);
				if (!paths.contains(rel.toString()))
				{
					paths.add(rel.toString());
				}
			});
		}
		paths.sort(null);
		JavaCSG csg = JavaCSGFactory.createManifold();
		int same = 0, zero = 0, bad = 0;
		for (String rel : paths)
		{
			Path a = before.resolve(rel), b = after.resolve(rel);
			if (!Files.isRegularFile(a) || !Files.isRegularFile(b))
			{
				System.out.println("MISSING  " + rel + (Files.isRegularFile(a) ? " (not in after)" : " (not in before)"));
				bad++;
				continue;
			}
			if (Arrays.equals(Files.readAllBytes(a), Files.readAllBytes(b)))
			{
				System.out.println("same     " + rel);
				same++;
				continue;
			}
			double v = symmetricDifference(csg, csg.loadSTL(a.toString()), csg.loadSTL(b.toString()));
			if (v == 0)
			{
				System.out.println("zero     " + rel + " (bytes differ, shape difference 0)");
				zero++;
			}
			else
			{
				System.out.printf(Locale.ROOT, "DIFFER   %s (shape difference %.9f mm3)%n", rel, v);
				bad++;
			}
		}
		System.out.println("same bytes " + same + ", zero shape difference " + zero + ", failed " + bad + " (of " + paths.size() + ")");
		int expected = entries().size();
		if (paths.size() != expected)
		{
			System.out.println("FAILED: compared " + paths.size() + " parts, but there are " + expected + " to check");
			return false;
		}
		return bad == 0;
	}

	/** Volume of (A−B)∪(B−A), by Manifold in-process (the geometries must come from a Manifold JavaCSG). */
	public static double symmetricDifference(JavaCSG csg, Geometry3D a, Geometry3D b)
	{
		return volume(csg.union3D(csg.difference3D(a, b), csg.difference3D(b, a)));
	}

	/** A Manifold geometry's bounding box, {min x, min y, min z, max x, max y, max z} as Manifold gives it; fails loudly for any other backend. */
	public static double[] boundingBox(Geometry3D g)
	{
		if (!(g instanceof JavaCSGBaseManifoldImpl.Geometry3DImpl m))
		{
			throw new IllegalArgumentException("Not a Manifold geometry: " + g.getClass().getName());
		}
		return m.getManifold().boundingBox();
	}

	/** A Manifold geometry's volume, in-process; fails loudly for any other backend. */
	public static double volume(Geometry3D g)
	{
		if (!(g instanceof JavaCSGBaseManifoldImpl.Geometry3DImpl m))
		{
			throw new IllegalArgumentException("Not a Manifold geometry: " + g.getClass().getName());
		}
		return Math.abs(m.getManifold().volume());
	}
}
