package org.abstractica.smartcubes.baseline;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * The committed parts the pin tests leave out, each with the decision record that
 * says why and what would pin it (PLAN.md, phase 2). Every other committed part is
 * pinned by {@link PinnedPartsTest}; {@link PinCoverageTest} checks that the two
 * lists together cover every row of {@code baseline/parts.tsv}.
 * <p>
 * Leaving a part out of the pin is not a test change to make lightly: adding a path
 * here takes a test away, which DELEGATION.md keeps for Tog. Removing one (because
 * a ruling or a fix lets it be pinned) is always fine.
 */
final class NotPinned
{
	static final String BEARINGS = "decisions/2026-12-10-five-bearing-parts-should-the-code-be.md";
	static final String FONT = "decisions/2026-12-10-the-printer-name-plate-text-comes-out-in.md";

	/** Path under {@code FinalParts/} to the decision record that keeps it out of the pin. */
	static final Map<String, String> PARTS = parts();

	private NotPinned()
	{
	}

	private static Map<String, String> parts()
	{
		Map<String, String> m = new LinkedHashMap<>();
		// Exported from code states that were never committed (baseline/README.md, "Parts that differ").
		m.put("BBAndAxles/Axle5.stl", BEARINGS);
		m.put("BBAndAxles/Axle9.stl", BEARINGS);
		m.put("BBAndAxles/Axle13.stl", BEARINGS);
		m.put("BBAndAxles/BBDummy.stl", BEARINGS);
		m.put("BBAndAxles/BBSpacer.stl", BEARINGS);
		// The inset text needs the Windows font Consolas; the plate bodies are pinned.
		for (int i = 1; i <= 11; i++)
		{
			m.put("NamePlates/P1S_" + i + "/TextP1S_" + i + ".stl", FONT);
		}
		return Map.copyOf(m);
	}
}
