package org.abstractica.smartcubes.structure;

import org.abstractica.javacsg.JavaCSG;
import org.abstractica.javacsg.JavaCSGFactory;
import org.abstractica.smartcubes.base.MadePart;
import org.abstractica.smartcubes.base.bricks.BasicBricks;
import org.abstractica.smartcubes.base.connection.Direction;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Path;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** A structure saved as a file and read back ({@link StructureFile}): the same parts, joints and plates, so the same checks and parts list. */
class StructureFileTest
{
	private static final JavaCSG CSG = JavaCSGFactory.createManifold();
	private static final int RES = 32;
	private static final BasicBricks BRICKS = new BasicBricks(CSG, 1, RES);
	private static final JointRecipes RECIPES = new JointRecipes(CSG, 1, RES);

	/** Two 3-long bars and two cubes, turned: one joint of each kind. */
	private static Structure three()
	{
		Structure s = new Structure(1);
		s.place("lower", BRICKS.bar(3, 1, 1), Vec3i.ZERO, Rotation.IDENTITY);
		s.place("upper bar", BRICKS.bar(1, 3, 1), new Vec3i(2, 0, 2), Rotation.about(Direction.Z_PLUS, 1)); // y-bar turned onto -x
		s.place("cube", BRICKS.bar(1, 1, 1), new Vec3i(2, 0, 4), Rotation.zTo(Direction.X_PLUS));
		s.place("last", BRICKS.bar(1, 1, 1), new Vec3i(0, 0, 4), Rotation.IDENTITY);
		s.join("lower", "upper bar", new Vec3i(2, 0, 0), Direction.Z_PLUS, JointKind.FIXED);
		s.join("upper bar", "cube", new Vec3i(2, 0, 2), Direction.Z_PLUS, JointKind.ROTATING_PLAIN);
		s.join("upper bar", "last", new Vec3i(0, 0, 2), Direction.Z_PLUS, JointKind.ROTATING_BEARING);
		return s;
	}

	/** The format, written out: what a saved file looks like. */
	@Test
	void theTextSaysEachPartAndJoint()
	{
		Structure s = three();
		s.stiffen(0, Stiffener.longPlate(Direction.Y_MINUS));
		assertEquals("""
				SmartCubes structure 1
				scale 1.0
				part "lower" Cube3x1x1 at 0 0 0 turn X_PLUS Y_PLUS
				part "upper bar" Cube1x3x1 at 2 0 2 turn Y_PLUS X_MINUS
				part "cube" Cube1x1x1 at 2 0 4 turn Z_MINUS Y_PLUS
				part "last" Cube1x1x1 at 0 0 4 turn X_PLUS Y_PLUS
				joint "lower" "upper bar" at 2 0 0 toward Z_PLUS FIXED
				stiffener LONG corner a along - side Y_MINUS
				joint "upper bar" "cube" at 2 0 2 toward Z_PLUS ROTATING_PLAIN
				joint "upper bar" "last" at 0 0 2 toward Z_PLUS ROTATING_BEARING
				""", StructureFile.text(s));
	}

	/** Read back, a structure says the same, checks the same and lists the same parts: on three joint kinds, a stiffener and flat plates. */
	@Test
	void whatIsReadBackIsTheSameStructure(@TempDir Path dir) throws Exception
	{
		Structure s = cubesInARow();
		PlateChooser.Choice choice = new PlateChooser(s, RECIPES).choose();
		choice.applyTo(s);
		assertFalse(s.plates().isEmpty(), "the chooser put flat plates on the row");
		Path file = dir.resolve("row.txt");
		StructureFile.save(s, file);
		Structure back = StructureFile.load(file, CSG, RES);
		assertEquals(StructureFile.text(s), StructureFile.text(back));
		assertEquals(s.joints(), back.joints());
		assertEquals(s.plates(), back.plates());
		assertEquals(s.check(RECIPES), back.check(RECIPES));
		assertEquals(PartsList.of(s, RECIPES).text(), PartsList.of(back, RECIPES).text());
		for (int i = 0; i < s.placements().size(); i++)
		{
			Placement p = s.placements().get(i), q = back.placements().get(i);
			assertEquals(List.of(p.name(), p.part().name(), p.cell(), p.rotation()), List.of(q.name(), q.part().name(), q.cell(), q.rotation()));
			assertEquals(p.part().points(), q.part().points());
		}

		Structure kinds = three(); // with a stiffener of each sort: a flat one, and a bent corner on b
		kinds.stiffen(0, Stiffener.longPlate(Direction.Y_MINUS));
		kinds.stiffen(0, Stiffener.insideCorner(true, Direction.X_MINUS));
		Structure kindsBack = StructureFile.read(StructureFile.text(kinds), CSG, RES);
		assertEquals(StructureFile.text(kinds), StructureFile.text(kindsBack));
		assertEquals(kinds.joints(), kindsBack.joints());
		assertEquals(kinds.check(RECIPES), kindsBack.check(RECIPES));
		assertEquals(PartsList.of(kinds, RECIPES).text(), PartsList.of(kindsBack, RECIPES).text());
	}

	/** Four cubes in a row along x, fixed, and a 3-long bar fixed on top of the second: room for flat plates and stiffeners. */
	private static Structure cubesInARow()
	{
		Structure s = new Structure(1);
		MadePart cube = BRICKS.bar(1, 1, 1);
		for (int i = 0; i < 4; i++)
		{
			s.place("c" + i, cube, new Vec3i(2 * i, 0, 0), Rotation.IDENTITY);
		}
		for (int i = 0; i + 1 < 4; i++)
		{
			s.join("c" + i, "c" + (i + 1), new Vec3i(2 * i, 0, 0), Direction.X_PLUS, JointKind.FIXED);
		}
		s.place("post", BRICKS.bar(1, 1, 3), new Vec3i(2, 0, 2), Rotation.IDENTITY);
		s.join("c1", "post", new Vec3i(2, 0, 0), Direction.Z_PLUS, JointKind.FIXED);
		return s;
	}

	/** Every one of the 24 turns is written as where it sends +x and +y, and read back as itself. */
	@Test
	void everyTurnReadsBack()
	{
		for (Rotation r : Rotation.all())
		{
			assertEquals(r, StructureFile.rotation(r.apply(Direction.X_PLUS), r.apply(Direction.Y_PLUS)));
		}
	}

	/** The catalogue makes a part again from its name, once for each name. */
	@Test
	void theCatalogueMakesEachNameAgain()
	{
		PartCatalogue c = new PartCatalogue(CSG, 1, RES);
		for (String name : List.of("Cube2x1x3", "CrossBrick10x1x1", "PrinterStand"))
		{
			assertTrue(PartCatalogue.knows(name));
			assertEquals(name, c.part(name).name());
			assertSame(c.part(name), c.part(name));
		}
		assertFalse(PartCatalogue.knows("BBPlate"));
		assertThrows(IllegalArgumentException.class, () -> c.part("BBPlate"));
	}

	/** A part the catalogue cannot make again is not saved, and a file it cannot read is refused at its line. */
	@Test
	void whatCannotBeSavedOrReadIsRefused()
	{
		Structure s = new Structure(1);
		MadePart cube = BRICKS.bar(1, 1, 1);
		s.place("odd", new MadePart("Odd", cube.shape(), cube.points(), cube.printTurn()), Vec3i.ZERO, Rotation.IDENTITY);
		assertThrows(IllegalArgumentException.class, () -> StructureFile.text(s));
		Structure quoted = new Structure(1);
		quoted.place("a \"b\"", cube, Vec3i.ZERO, Rotation.IDENTITY);
		assertThrows(IllegalArgumentException.class, () -> StructureFile.text(quoted));

		String good = StructureFile.text(three());
		assertEquals("Not a structure: no \"SmartCubes structure 1\" line", message(""));
		assertEquals("Line 3 (part \"lower\" Odd at 0 0 0 turn X_PLUS Y_PLUS): No part named Odd in the catalogue: bars (Cube<x>x<y>x<z>),"
				+ " braces (CrossBrick<l>x<w>x<h>) and PrinterStand only", message(good.replace("Cube3x1x1", "Odd")));
		assertEquals("Line 7 (joint \"lower\" \"upper bar\" at 2 0 0 toward Z_PLUS FIXED spare): expected 10 words, found 11",
				message(good.replace("Z_PLUS FIXED", "Z_PLUS FIXED spare")));
		assertEquals("Line 7 (joint \"lower\" \"nobody\" at 2 0 0 toward Z_PLUS FIXED): No part named nobody",
				message(good.replace("\"lower\" \"upper bar\"", "\"lower\" \"nobody\"")));
		assertEquals("Line 4 (part \"upper bar\" Cube1x3x1 at 2 0 2 turn Y_PLUS Y_MINUS): No turn sends +x to Y_PLUS and +y to Y_MINUS",
				message(good.replace("Y_PLUS X_MINUS", "Y_PLUS Y_MINUS")));
	}

	/**
	 * A plate's shape is written and read back: the stand's file keeps its 48 {@code LongPlate2_el} and 4
	 * {@code SideCornerPlate2x2}, which have the same tiles as {@code LongPlate2} and the new L (run 25's review). A line
	 * written before shapes were saved reads as the first shape with its tiles.
	 */
	@Test
	void aPlatesShapeIsWrittenAndReadBack() throws Exception
	{
		String file = java.nio.file.Files.readString(PrinterStandStructure.FILE);
		Structure s = StructureFile.read(file, CSG, RES);
		assertEquals(48, s.plates().stream().filter(p -> p.shape() == FlatPlate.Shape.LONG_EL).count());
		assertEquals(4, s.plates().stream().filter(p -> p.shape() == FlatPlate.Shape.SIDE_CORNER).count());
		assertEquals(file, StructureFile.text(s));

		String longEl = file.lines().filter(l -> l.startsWith("plate LONG_EL ")).findFirst().orElseThrow();
		String header = file.lines().filter(l -> !l.startsWith("plate ")).collect(java.util.stream.Collectors.joining("\n"));
		Structure old = StructureFile.read(header + "\n" + longEl.replace("plate LONG_EL ", "plate ") + "\n", CSG, RES);
		assertEquals(List.of(FlatPlate.Shape.TWO), old.plates().stream().map(FlatPlate::shape).toList());
	}

	private static String message(String text)
	{
		return assertThrows(IllegalArgumentException.class, () -> StructureFile.read(text, CSG, RES)).getMessage();
	}
}
