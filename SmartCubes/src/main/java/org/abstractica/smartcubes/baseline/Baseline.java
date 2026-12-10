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
import java.util.TreeMap;
import java.util.stream.Stream;

/**
 * Writes the baseline numbers. Run from {@code SmartCubes/}.
 * <ul>
 * <li>{@code Baseline parts}: measures every printed STL under
 *     {@code FinalParts/} and writes {@code baseline/parts.tsv}. The printed STLs are
 *     no longer in git (PLAN.md, phase 5): unzip the asset of the GitHub release
 *     {@value #RELEASE} at the repository root first.</li>
 * <li>{@code Baseline compare}: measures every part in {@code build/parts/}
 *     (made by {@link Generate}) and compares it with the printed STL's numbers in
 *     {@code baseline/parts.tsv}, writing {@code baseline/compare.tsv}.</li>
 * <li>{@code Baseline pin-code <path>...}: measures each named part in {@code build/parts/}
 *     and writes its row into {@code baseline/code-pins.tsv}, for parts Tog ruled are to be
 *     pinned to what today's code makes rather than to the committed STL.</li>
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
	/** The GitHub release that keeps the printed STLs, byte for byte, since they left git. */
	public static final String RELEASE = "printed-baseline-2026-12";
	private static final Path GENERATED = Path.of(Generate.OUT_DIR);
	public static final Path PARTS_TSV = Path.of("baseline/parts.tsv");
	private static final Path COMPARE_TSV = Path.of("baseline/compare.tsv");
	/**
	 * Numbers that pin a part to today's code instead of its committed STL (same shape as {@link #PARTS_TSV};
	 * the sha256 is of the generated file). Only for parts with a ruling that says so: the five bearing parts,
	 * {@code decisions/2026-12-10-five-bearing-parts-should-the-code-be.md}. {@code parts.tsv} keeps the
	 * printed files' numbers.
	 */
	public static final Path CODE_PINS_TSV = Path.of("baseline/code-pins.tsv");
	private static final String HEADER = "path\tsha256\ttriangles\tvolume_mm3\tarea_mm2\tmin_x\tmin_y\tmin_z\tmax_x\tmax_y\tmax_z\tclosed";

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
			case "pin-code" -> writeCodePins(List.of(args).subList(1, args.length));
			default ->
			{
				System.err.println("Usage: Baseline parts|compare|pin-code <path>...  (run from SmartCubes/)");
				System.exit(2);
			}
		}
	}

	/** The printed STLs under FinalParts/, which are there only once the release asset is unzipped. */
	private static List<String> printedStls() throws IOException
	{
		List<String> stls;
		try (Stream<Path> s = Files.walk(FINAL))
		{
			stls = s.filter(p -> p.toString().endsWith(".stl"))
					.map(p -> FINAL.relativize(p).toString().replace('\\', '/'))
					.sorted()
					.toList();
		}
		if (stls.isEmpty())
		{
			throw new IllegalStateException("No STL under " + FINAL + "/: the printed STLs are not in git. Download "
					+ "smartcubes-printed-baseline-2026-12.zip from the GitHub release " + RELEASE
					+ " and unzip it at the repository root.");
		}
		return stls;
	}

	private static void writeParts() throws IOException, NoSuchAlgorithmException
	{
		Files.createDirectories(PARTS_TSV.getParent());
		try (PrintWriter pw = new PrintWriter(Files.newBufferedWriter(PARTS_TSV, StandardCharsets.UTF_8)))
		{
			pw.println(HEADER);
			for (String rel : printedStls())
			{
				Path p = FINAL.resolve(rel);
				Measure.Stats s = Measure.measure(p);
				pw.println(row(rel, p, s));
				System.out.println(rel + "\t" + s);
			}
		}
		System.out.println("Wrote " + PARTS_TSV);
	}

	private static String row(String rel, Path file, Measure.Stats s) throws IOException, NoSuchAlgorithmException
	{
		return String.join("\t", rel, sha256(file), String.valueOf(s.triangles()),
				f4(s.volume()), f4(s.area()),
				f4(s.min()[0]), f4(s.min()[1]), f4(s.min()[2]), f4(s.max()[0]), f4(s.max()[1]), f4(s.max()[2]),
				String.valueOf(s.closed()));
	}

	/**
	 * Measures each named part in {@code build/parts/} (run Generate first) and writes or replaces its row
	 * in {@link #CODE_PINS_TSV}, keeping the other rows. Each path must be a row of {@link #PARTS_TSV}.
	 */
	private static void writeCodePins(List<String> paths) throws IOException, NoSuchAlgorithmException
	{
		if (paths.isEmpty())
		{
			throw new IllegalArgumentException("pin-code needs at least one path under FinalParts/");
		}
		Map<String, Measure.Stats> committed = readParts(PARTS_TSV);
		Map<String, String> rows = new TreeMap<>();
		if (Files.exists(CODE_PINS_TSV))
		{
			List<String> lines = Files.readAllLines(CODE_PINS_TSV, StandardCharsets.UTF_8);
			for (String line : lines.subList(1, lines.size()))
			{
				if (!line.isBlank())
				{
					rows.put(line.substring(0, line.indexOf('\t')), line);
				}
			}
		}
		for (String rel : paths)
		{
			if (!committed.containsKey(rel))
			{
				throw new IllegalArgumentException(rel + " is not a row of " + PARTS_TSV);
			}
			Path g = GENERATED.resolve(rel);
			if (!Files.exists(g))
			{
				throw new IllegalArgumentException(g + " does not exist; run Generate first");
			}
			Measure.Stats s = Measure.measure(g);
			rows.put(rel, row(rel, g, s));
			System.out.println(rel + "\t" + s);
		}
		try (PrintWriter pw = new PrintWriter(Files.newBufferedWriter(CODE_PINS_TSV, StandardCharsets.UTF_8)))
		{
			pw.println(HEADER);
			rows.values().forEach(pw::println);
		}
		readParts(CODE_PINS_TSV);
		System.out.println("Wrote " + CODE_PINS_TSV);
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
			for (Map.Entry<String, Measure.Stats> e : readParts(PARTS_TSV).entrySet())
			{
				String rel = e.getKey();
				Generate.Part part = byPath.get(rel);
				Measure.Stats c = e.getValue();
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
				Verdict v = judge(c, s);
				double dv = v.volumeDiffPct(), da = v.areaDiffPct(), db = v.bboxMaxDiffMm();
				boolean ok = v.agrees();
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

	/** How far a generated part is from its committed STL, and whether that is within the tolerances. */
	public record Verdict(double volumeDiffPct, double bboxMaxDiffMm, double areaDiffPct, boolean agrees)
	{
		@Override
		public String toString()
		{
			return String.format(Locale.ROOT, "%s: volume %+.3f %% (tolerance %.1f %%), bbox %.4f mm (tolerance %.2f mm), "
					+ "area %+.3f %% (tolerance %.1f %%)", agrees ? "agrees" : "differs",
					volumeDiffPct, VOLUME_TOL_PCT, bboxMaxDiffMm, BBOX_TOL_MM, areaDiffPct, AREA_TOL_PCT);
		}
	}

	/** The one rule for "agree", used by {@code compare} and by the tests. */
	public static Verdict judge(Measure.Stats committed, Measure.Stats generated)
	{
		double dv = pct(generated.volume(), committed.volume());
		double da = pct(generated.area(), committed.area());
		double db = 0;
		for (int d = 0; d < 3; d++)
		{
			db = Math.max(db, Math.abs(generated.min()[d] - committed.min()[d]));
			db = Math.max(db, Math.abs(generated.max()[d] - committed.max()[d]));
		}
		boolean ok = Math.abs(dv) <= VOLUME_TOL_PCT && db <= BBOX_TOL_MM && Math.abs(da) <= AREA_TOL_PCT;
		return new Verdict(dv, db, da, ok);
	}

	/**
	 * Reads {@code baseline/parts.tsv} (or another file in its shape): the committed numbers of each part,
	 * by path relative to {@code FinalParts/}, in file order.
	 */
	public static Map<String, Measure.Stats> readParts(Path tsv) throws IOException
	{
		List<String> lines = Files.readAllLines(tsv, StandardCharsets.UTF_8);
		if (lines.isEmpty() || !lines.get(0).equals(HEADER))
		{
			throw new IOException(tsv + " does not start with the expected header: " + HEADER);
		}
		Map<String, Measure.Stats> parts = new LinkedHashMap<>();
		for (String line : lines.subList(1, lines.size()))
		{
			if (line.isBlank())
			{
				continue;
			}
			String[] f = line.split("\t");
			if (f.length != 12)
			{
				throw new IOException(tsv + ": expected 12 columns, got " + f.length + ": " + line);
			}
			double[] min = {Double.parseDouble(f[5]), Double.parseDouble(f[6]), Double.parseDouble(f[7])};
			double[] max = {Double.parseDouble(f[8]), Double.parseDouble(f[9]), Double.parseDouble(f[10])};
			if (parts.put(f[0], new Measure.Stats(Long.parseLong(f[2]), Double.parseDouble(f[3]), Double.parseDouble(f[4]),
					min, max, Boolean.parseBoolean(f[11]))) != null)
			{
				throw new IOException(tsv + ": " + f[0] + " appears twice");
			}
		}
		return parts;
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
