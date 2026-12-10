package org.abstractica.smartcubes.baseline;

import org.abstractica.javacsg.Geometry3D;
import org.abstractica.javacsg.JavaCSG;
import org.abstractica.javacsg.JavaCSGFactory;
import org.abstractica.smartcubes.Generate;

import java.io.PrintWriter;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Locale;

/**
 * The backend comparison of PLAN.md, phase 6: every part made by both JavaCSG backends, Manifold
 * (in {@code build/parts/}) and OpenSCAD (in {@code build/parts-openscad/}), compared part by part.
 * Run from {@code SmartCubes/} after both Generate runs:
 *
 * <pre>
 * mvn -q -o compile org.codehaus.mojo:exec-maven-plugin:3.5.0:java -Dexec.mainClass=org.abstractica.smartcubes.Generate
 * mvn -q -o compile org.codehaus.mojo:exec-maven-plugin:3.5.0:java -Dexec.mainClass=org.abstractica.smartcubes.Generate \
 *     -Dexec.args="--backend openscad"
 * mvn -q -o compile org.codehaus.mojo:exec-maven-plugin:3.5.0:java -Dexec.mainClass=org.abstractica.smartcubes.baseline.Backends
 * </pre>
 *
 * It writes {@code baseline/backends.tsv}. The method is csgworkshop's backend comparison
 * ({@code tools/backend-compare/} there), reproduced here so this repo needs nothing from another:
 * the numbers judged by {@link Baseline#judge} (volume 0.5 %, bounding box 0.01 mm, area 1 %), plus a
 * shape check, which loads both STLs into Manifold and measures the volume of (A−B)∪(B−A); it agrees
 * when that is at most {@value #SHAPE_TOL_PCT} % of the part's volume. The shape check catches a part
 * whose numbers agree but whose shape does not (mirrored, a hole moved).
 */
public final class Backends
{
	public static final Path BACKENDS_TSV = Path.of("baseline/backends.tsv");
	public static final double SHAPE_TOL_PCT = 0.5;

	private Backends()
	{
	}

	public static void main(String[] args) throws Exception
	{
		Path m = Path.of(Generate.Backend.MANIFOLD.outDir());
		Path o = Path.of(Generate.Backend.OPENSCAD.outDir());
		Path tmp = Files.createTempDirectory("smartcubes-backends");
		JavaCSG csg = JavaCSGFactory.createManifold();
		int agree = 0, differ = 0, missing = 0;
		try (PrintWriter pw = new PrintWriter(Files.newBufferedWriter(BACKENDS_TSV, StandardCharsets.UTF_8)))
		{
			pw.println("# Manifold (build/parts/) against OpenSCAD (build/parts-openscad/), both from JavaCSG main. Tolerances for \"agree\": volume "
					+ Baseline.VOLUME_TOL_PCT + " %, bbox " + Baseline.BBOX_TOL_MM + " mm per coordinate, area " + Baseline.AREA_TOL_PCT
					+ " %, shape (volume of the symmetric difference) " + SHAPE_TOL_PCT + " % of the OpenSCAD part's volume. Triangle counts are not judged.");
			pw.println(String.join("\t", "path", "verdict", "volume_openscad", "volume_manifold", "volume_diff_pct", "bbox_max_diff_mm",
					"area_openscad", "area_manifold", "area_diff_pct", "shape_diff_mm3", "shape_diff_pct",
					"triangles_openscad", "triangles_manifold", "closed_openscad", "closed_manifold"));
			for (Generate.Part part : Generate.parts())
			{
				Path mp = m.resolve(part.path()), op = o.resolve(part.path());
				if (!Files.isRegularFile(mp) || !Files.isRegularFile(op))
				{
					System.out.printf(Locale.ROOT, "%-7s %s%n", "missing", part.path());
					pw.println(part.path() + "\tmissing");
					missing++;
					continue;
				}
				Measure.Stats ms = Measure.measure(mp), os = Measure.measure(op);
				Baseline.Verdict v = Baseline.judge(os, ms);
				double shape = shapeDifference(csg, op, mp, tmp);
				double shapePct = os.volume() == 0 ? 0 : 100.0 * shape / os.volume();
				boolean ok = v.agrees() && shapePct <= SHAPE_TOL_PCT && (ms.closed() || !os.closed());
				if (ok)
				{
					agree++;
				}
				else
				{
					differ++;
				}
				String verdict = ok ? "agree" : "differ";
				pw.println(String.join("\t", part.path(), verdict, f4(os.volume()), f4(ms.volume()), f3(v.volumeDiffPct()),
						f4(v.bboxMaxDiffMm()), f4(os.area()), f4(ms.area()), f3(v.areaDiffPct()), f4(shape), f3(shapePct),
						String.valueOf(os.triangles()), String.valueOf(ms.triangles()), String.valueOf(os.closed()),
						String.valueOf(ms.closed())));
				System.out.printf(Locale.ROOT, "%-7s %-45s vol %+8.3f %%  bbox %8.4f mm  area %+8.3f %%  shape %8.3f %%%n",
						verdict, part.path(), v.volumeDiffPct(), v.bboxMaxDiffMm(), v.areaDiffPct(), shapePct);
			}
		}
		System.out.println("agree " + agree + ", differ " + differ + ", missing " + missing + "; wrote " + BACKENDS_TSV);
	}

	/** Volume of (A−B)∪(B−A), computed by Manifold and measured from the saved STL (0 when it is empty). */
	static double shapeDifference(JavaCSG csg, Path a, Path b, Path tmp) throws Exception
	{
		Geometry3D ga = csg.loadSTL(a.toString());
		Geometry3D gb = csg.loadSTL(b.toString());
		Geometry3D xor = csg.union3D(csg.difference3D(ga, gb), csg.difference3D(gb, ga));
		Path out = tmp.resolve("xor.stl");
		Files.deleteIfExists(out);
		csg.saveSTL(out.toString(), xor);
		if (!Files.isRegularFile(out) || Files.size(out) <= 84)
		{
			return 0;
		}
		return Math.abs(Measure.measure(out).volume());
	}

	private static String f4(double v)
	{
		return String.format(Locale.ROOT, "%.4f", v);
	}

	private static String f3(double v)
	{
		return String.format(Locale.ROOT, "%.3f", v);
	}
}
