package org.abstractica.smartcubes.baseline;

import org.abstractica.smartcubes.Generate;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Named;
import org.junit.jupiter.api.Timeout;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;

import java.nio.file.Path;
import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.TimeUnit;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Pins every committed part that today's code reproduces (PLAN.md, phase 2): makes it
 * with {@link Generate} into {@code target/test-parts/} and checks it against its row in
 * {@code baseline/parts.tsv} with {@link Baseline#judge}, the same rule and tolerances as
 * {@code Baseline compare} (volume 0.5 %, bounding box 0.01 mm, area 1 %).
 * <p>
 * A part with a row in {@code baseline/code-pins.tsv} is checked against that row instead: Tog ruled
 * those (the five bearing parts) are pinned to what today's code makes, not to the committed STL.
 * <p>
 * The numbers come from the table, not from the STL files, so the tests keep working once
 * the STLs leave git (phase 5). The parts are made with the Manifold backend (phase 6), so
 * nothing needs to be installed ({@code NoOpenSCADTest} checks the default path makes a part with
 * OpenSCAD hidden; the whole build passed with OpenSCAD removed, run 6). Runs from
 * {@code SmartCubes/}, which is where Maven runs tests.
 */
class PinnedPartsTest
{
	private static final Path OUT = Path.of("target/test-parts");
	private static Map<String, Measure.Stats> baseline;

	@BeforeAll
	static void setUp() throws Exception
	{
		baseline = new HashMap<>(Baseline.readParts(Baseline.PARTS_TSV));
		baseline.putAll(Baseline.readParts(Baseline.CODE_PINS_TSV));
	}

	static Stream<Named<Generate.Part>> pinnedParts()
	{
		return Generate.parts().stream().filter(p -> !NotPinned.PARTS.containsKey(p.path())).map(p -> Named.of(p.path(), p));
	}

	@ParameterizedTest(name = "{0}")
	@MethodSource("pinnedParts")
	@Timeout(value = 300, unit = TimeUnit.SECONDS)
	void generatedPart_matchesBaseline(Generate.Part part) throws Exception
	{
		Measure.Stats committed = baseline.get(part.path());
		assertNotNull(committed, part.path() + " has no row in " + Baseline.PARTS_TSV);
		Path out = OUT.resolve(part.path());
		Generate.make(part, out);
		Measure.Stats generated = Measure.measure(out);
		assertTrue(generated.closed(), part.path() + " is not a closed mesh: " + generated);
		Baseline.Verdict v = Baseline.judge(committed, generated);
		assertTrue(v.agrees(), part.path() + " (" + part.source() + ") " + v
				+ "\n  baseline:  " + committed + "\n  generated: " + generated);
	}
}
