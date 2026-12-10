package org.abstractica.smartcubes.baseline;

import org.abstractica.smartcubes.Generate;
import org.junit.jupiter.api.Test;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Set;
import java.util.TreeSet;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Every committed part is either pinned or left out with a reason: the paths in
 * {@code baseline/parts.tsv}, the parts {@link Generate} makes and the two lists agree.
 */
class PinCoverageTest
{
	@Test
	void generate_coversExactlyTheBaselineParts() throws Exception
	{
		Set<String> inTable = new TreeSet<>(Baseline.readParts(Baseline.PARTS_TSV).keySet());
		List<String> generated = Generate.parts().stream().map(Generate.Part::path).toList();
		assertEquals(generated.size(), new TreeSet<>(generated).size(), "Generate lists a part twice");
		Set<String> missing = new TreeSet<>(inTable);
		missing.removeAll(generated);
		Set<String> extra = new TreeSet<>(generated);
		extra.removeAll(inTable);
		assertTrue(missing.isEmpty() && extra.isEmpty(),
				"in " + Baseline.PARTS_TSV + " but not in Generate: " + missing + "; in Generate but not in the table: " + extra);
		assertTrue(Generate.parts().stream().allMatch(Generate.Part::generable), "every committed part is generable");
	}

	@Test
	void notPinned_namesBaselinePartsAndExistingRecords() throws Exception
	{
		Set<String> inTable = Baseline.readParts(Baseline.PARTS_TSV).keySet();
		for (var e : NotPinned.PARTS.entrySet())
		{
			assertTrue(inTable.contains(e.getKey()), e.getKey() + " is not in " + Baseline.PARTS_TSV);
			assertTrue(Files.isRegularFile(Path.of("..").resolve(e.getValue())), e.getValue() + " does not exist");
		}
	}

	@Test
	void pinnedCount_is75Of91() throws Exception
	{
		int total = Baseline.readParts(Baseline.PARTS_TSV).size();
		assertEquals(91, total);
		assertEquals(16, NotPinned.PARTS.size());
	}
}
