package org.abstractica.smartcubes.structure;

import org.abstractica.javacsg.JavaCSG;
import org.abstractica.javacsg.JavaCSGFactory;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;
import java.util.TreeMap;

import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * Tog's printer stand ({@link PrinterStandStructure}) and its saved file, {@code structures/printer-stand.txt}: the file
 * holds the stand the builder makes, and it passes every check.
 */
class PrinterStandStructureTest
{
	private static final JavaCSG CSG = JavaCSGFactory.createManifold();
	private static final int RES = 32;
	private static final JointRecipes RECIPES = new JointRecipes(CSG, 1, RES);

	/** The counts Tog's layout gives (knowledge/structures/printer-stand/): 8 + 16 bars, 20 braces, 4 feet, 104 joints. */
	@Test
	void theStandHasTogsParts()
	{
		Structure s = PrinterStandStructure.build(new PartCatalogue(CSG, 1, RES));
		Map<String, Integer> count = new TreeMap<>();
		s.placements().forEach(p -> count.merge(p.part().name(), 1, Integer::sum));
		assertEquals(Map.of("Cube12x1x1", 8, "Cube10x1x1", 16, "CrossBrick10x1x1", 20, "PrinterStand", 4), count);
		assertEquals(104, s.joints().size());
		assertEquals(List.of(), s.jointProblems());
	}

	/** The saved file is the builder's stand, with the plates the chooser gave it; it passes every check and is one rigid body. */
	@Test
	void theSavedStandPassesEveryCheck() throws Exception
	{
		Structure built = PrinterStandStructure.build(new PartCatalogue(CSG, 1, RES));
		Structure saved = StructureFile.load(PrinterStandStructure.FILE, CSG, RES);
		assertEquals(built.placements().stream().map(p -> List.of(p.name(), p.part().name(), p.cell(), p.rotation())).toList(),
				saved.placements().stream().map(p -> List.of(p.name(), p.part().name(), p.cell(), p.rotation())).toList());
		assertEquals(built.joints().stream().map(j -> List.of(j.a(), j.b(), j.cell(), j.toward(), j.kind())).toList(),
				saved.joints().stream().map(j -> List.of(j.a(), j.b(), j.cell(), j.toward(), j.kind())).toList());
		assertEquals(List.of(), saved.check(RECIPES));
		JointRule rule = saved.rule(RECIPES);
		int[] body = rule.bodies();
		int frame = body[rule.index("bar x000")];
		for (Placement p : saved.placements())
		{
			assertEquals(frame, body[rule.index(p.name())], p.name() + " is not held to the frame:\n" + rule.describe());
		}
	}
}
