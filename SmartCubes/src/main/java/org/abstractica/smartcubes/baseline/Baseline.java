package org.abstractica.smartcubes.baseline;

import org.abstractica.smartcubes.Generate;

import java.io.IOException;
import java.io.PrintWriter;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HexFormat;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.stream.Stream;

/**
 * Writes the baseline numbers. Run from {@code SmartCubes/}.
 * <ul>
 * <li>{@code Baseline parts}: measures every committed STL under
 *     {@code FinalParts/} and writes {@code baseline/parts.tsv}.</li>
 * <li>{@code Baseline compare}: measures every part in {@code build/parts/}
 *     (made by {@link Generate}) and compares it with its committed STL,
 *     writing {@code baseline/compare.tsv}.</li>
 * </ul>
 * Tolerances for the verdict "agree": volume within {@value #VOLUME_TOL_PCT} %,
 * every bounding-box coordinate within {@value #BBOX_TOL_MM} mm, surface area
 * within {@value #AREA_TOL_PCT} %. Triangle counts are reported, not judged.
 */
public final class Baseline
{
	public static final double VOLUME_TOL_PCT = 0.5;
	public static final double BBOX_TOL_MM = 0.01;
	public static final double AREA_TOL_PCT = 1.0;

	private static final Path FINAL = Path.of("FinalParts");
	private static final Path GENERATED = Path.of(Generate.OUT_DIR);
	private static final Path PARTS_TSV = Path.of("baseline/parts.tsv");
	private static final Path COMPARE_TSV = Path.of("baseline/compare.tsv");

	private Baseline()
	{
	}

	public static void main(String[] args) throws Exception
	{
		String cmd = args.length > 0 ? args[0] : "";
		switch (cmd)
		{
			case "parts" -> writeParts();
			case "compare" -> writeCompare();
			default ->
			{
				System.err.println("Usage: Baseline parts|compare  (run from SmartCubes/)");
				System.exit(2);
			}
		}
	}

	private static List<String> committedStls() throws IOException
	{
		try (Stream<Path> s = Files.walk(FINAL))
		{
			return s.filter(p -> p.toString().endsWith(".stl"))
					.map(p -> FINAL.relativize(p).toString().replace('\\', '/'))
					.sorted()
					.toList();
		}
	}

	private static void writeParts() throws IOException, NoSuchAlgorithmException
	{
		Files.createDirectories(PARTS_TSV.getParent());
		try (PrintWriter pw = new PrintWriter(Files.newBufferedWriter(PARTS_TSV, StandardCharsets.UTF_8)))
		{
			pw.println("path\tsha256\ttriangles\tvolume_mm3\tarea_mm2\tmin_x\tmin_y\tmin_z\tmax_x\tmax_y\tmax_z\tclosed");
			for (String rel : committedStls())
			{
				Path p = FINAL.resolve(rel);
				Measure.Stats s = Measure.measure(p);
				pw.println(String.join("\t", rel, sha256(p), String.valueOf(s.triangles()),
						f4(s.volume()), f4(s.area()),
						f4(s.min()[0]), f4(s.min()[1]), f4(s.min()[2]), f4(s.max()[0]), f4(s.max()[1]), f4(s.max()[2]),
						String.valueOf(s.closed())));
				System.out.println(rel + "\t" + s);
			}
		}
		System.out.println("Wrote " + PARTS_TSV);
	}

	private static void writeCompare() throws IOException
	{
		Map<String, Generate.Part> byPath = new LinkedHashMap<>();
		for (Generate.Part part : Generate.parts())
		{
			byPath.put(part.path(), part);
		}
		int agree = 0, differ = 0, missing = 0, cannot = 0;
		Files.createDirectories(COMPARE_TSV.getParent());
		try (PrintWriter pw = new PrintWriter(Files.newBufferedWriter(COMPARE_TSV, StandardCharsets.UTF_8)))
		{
			pw.println("# Tolerances for \"agree\": volume " + VOLUME_TOL_PCT + " %, bbox " + BBOX_TOL_MM
					+ " mm per coordinate, area " + AREA_TOL_PCT + " %. Triangle counts are not judged.");
			pw.println("path\tverdict\tvolume_committed\tvolume_generated\tvolume_diff_pct\tbbox_max_diff_mm"
					+ "\tarea_committed\tarea_generated\tarea_diff_pct\ttriangles_committed\ttriangles_generated"
					+ "\tgenerated_closed\tsource");
			for (String rel : committedStls())
			{
				Generate.Part part = byPath.get(rel);
				Measure.Stats c = Measure.measure(FINAL.resolve(rel));
				if (part == null || !part.generable())
				{
					String why = part == null ? "no entry in Generate" : part.cannot();
					pw.println(String.join("\t", rel, "not-generable", f4(c.volume()), "", "", "", f4(c.area()), "", "",
							String.valueOf(c.triangles()), "", "", why));
					cannot++;
					continue;
				}
				Path g = GENERATED.resolve(rel);
				if (!Files.exists(g))
				{
					pw.println(String.join("\t", rel, "missing", f4(c.volume()), "", "", "", f4(c.area()), "", "",
							String.valueOf(c.triangles()), "", "", part.source() + " (run Generate)"));
					missing++;
					continue;
				}
				Measure.Stats s = Measure.measure(g);
				double dv = pct(s.volume(), c.volume());
				double da = pct(s.area(), c.area());
				double db = 0;
				for (int d = 0; d < 3; d++)
				{
					db = Math.max(db, Math.abs(s.min()[d] - c.min()[d]));
					db = Math.max(db, Math.abs(s.max()[d] - c.max()[d]));
				}
				boolean ok = Math.abs(dv) <= VOLUME_TOL_PCT && db <= BBOX_TOL_MM && Math.abs(da) <= AREA_TOL_PCT;
				String verdict = ok ? "agree" : "differ";
				if (ok)
				{
					agree++;
				}
				else
				{
					differ++;
				}
				pw.println(String.join("\t", rel, verdict, f4(c.volume()), f4(s.volume()), f3(dv), f4(db),
						f4(c.area()), f4(s.area()), f3(da), String.valueOf(c.triangles()), String.valueOf(s.triangles()),
						String.valueOf(s.closed()), part.source()));
				System.out.printf(Locale.ROOT, "%-7s %-45s vol %+8.3f %%  bbox %8.4f mm  area %+8.3f %%  tris %d/%d%n",
						verdict, rel, dv, db, da, c.triangles(), s.triangles());
			}
		}
		System.out.println("agree " + agree + ", differ " + differ + ", missing " + missing + ", not generable " + cannot
				+ "; wrote " + COMPARE_TSV);
	}

	private static double pct(double generated, double committed)
	{
		return committed == 0 ? (generated == 0 ? 0 : Double.POSITIVE_INFINITY) : 100.0 * (generated - committed) / committed;
	}

	private static String f4(double v)
	{
		return String.format(Locale.ROOT, "%.4f", v);
	}

	private static String f3(double v)
	{
		return String.format(Locale.ROOT, "%.3f", v);
	}

	private static String sha256(Path p) throws IOException, NoSuchAlgorithmException
	{
		MessageDigest md = MessageDigest.getInstance("SHA-256");
		return HexFormat.of().formatHex(md.digest(Files.readAllBytes(p)));
	}
}
