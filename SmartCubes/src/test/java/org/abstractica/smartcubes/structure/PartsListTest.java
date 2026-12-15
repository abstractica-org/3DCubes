package org.abstractica.smartcubes.structure;

import org.abstractica.javacsg.JavaCSG;
import org.abstractica.javacsg.JavaCSGFactory;
import org.abstractica.smartcubes.Generate;
import org.abstractica.smartcubes.base.MadePart;
import org.abstractica.smartcubes.base.bricks.BasicBricks;
import org.abstractica.smartcubes.base.connection.Direction;
import org.abstractica.smartcubes.baseline.ShapeCheck;
import org.abstractica.smartcubes.scale1.ballbearings.BBAxlesAndPlates;
import org.abstractica.smartcubes.scale1.ballbearings.BBAxlesAndPlatesOld;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

/** The parts list and the print files of a structure (PLAN.md, phase 8). */
class PartsListTest
{
	/** Fine enough to compare the files with the catalogue's, which are made at 128. */
	private static final int FINE = 128;
	private static final JavaCSG CSG = JavaCSGFactory.createManifold();
	private static final JointRecipes RECIPES = new JointRecipes(CSG, 1.0, FINE);

	/** Two 3-long bars and a cube: one fixed joint, one plain turning joint, one bearing joint. */
	private static Structure three()
	{
		BasicBricks bricks = new BasicBricks(CSG, 1.0, FINE);
		Structure s = new Structure(1.0);
		s.place("lower", bricks.bar(3, 1, 1), Vec3i.ZERO, Rotation.IDENTITY);
		s.place("upper", bricks.bar(3, 1, 1), new Vec3i(0, 0, 2), Rotation.IDENTITY); // made again: alike, not the same object
		s.place("cube", bricks.bar(1, 1, 1), new Vec3i(2, 0, 4), Rotation.IDENTITY);
		s.place("last", bricks.bar(1, 1, 1), new Vec3i(0, 0, 4), Rotation.IDENTITY);
		s.join("lower", "upper", Vec3i.ZERO, Direction.Z_PLUS, JointKind.FIXED);
		s.join("upper", "cube", new Vec3i(2, 0, 2), Direction.Z_PLUS, JointKind.ROTATING_PLAIN);
		s.join("upper", "last", new Vec3i(0, 0, 2), Direction.Z_PLUS, JointKind.ROTATING_BEARING);
		return s;
	}

	@Test
	void countsPlacedPartsAndTheJointsParts()
	{
		// fixed: 1 clicker, 2 square plates; plain: 1 clicker, 1 square plate, 1 turn plate; bearing: 2 plates, 2 inserts, 1 bearing,
		// but no axle: it would leave upper where the fixed joint is (AxleTest has bearing joints with their axles)
		assertEquals("""
				2 x BBPlate
				2 x BBPlateAxelFree
				2 x Cube1x1x1
				2 x Cube3x1x1
				2 x DoubleBaseClicker
				3 x SinglePlate
				1 x TurnPlate
				1 x 16 mm thrust ball bearing (bought)
				Not in the list: the axle of each bearing joint that cannot have one (1)
				""", PartsList.of(three(), RECIPES).text());
	}

	/** Each file is the print file of the catalogue's part of that name: the same bytes, where both are made at 128 and in the same place. */
	@Test
	void savesOneFilePerPrintedPart(@TempDir Path dir) throws Exception
	{
		PartsList list = PartsList.of(three(), RECIPES);
		List<Path> files = list.save(CSG, dir);
		assertEquals(List.of("BBPlate.stl", "BBPlateAxelFree.stl", "Cube1x1x1.stl", "Cube3x1x1.stl", "DoubleBaseClicker.stl", "SinglePlate.stl",
				"TurnPlate.stl"), files.stream().map(f -> f.getFileName().toString()).toList());
		try (Stream<Path> there = Files.list(dir))
		{
			assertEquals(8, there.count(), "the seven files and parts.txt");
		}
		assertEquals(list.text(), Files.readString(dir.resolve("parts.txt")));
		for (String path : new String[] {"Cubes/Cube3x1x1.stl", "Clickers/DoubleBaseClicker.stl", "Plates/TurnPlate.stl"})
		{
			Generate.Part part = Generate.parts().stream().filter(p -> p.path().equals(path)).findFirst().orElseThrow();
			Path catalogue = dir.resolve("catalogue.stl");
			Generate.make(part, catalogue);
			assertArrayEquals(Files.readAllBytes(catalogue), Files.readAllBytes(dir.resolve(path.substring(path.indexOf('/') + 1))), path);
		}
	}

	/** The recipe's square plate is the catalogue's SinglePlate, which lies centred on the origin instead. */
	@Test
	void theSquarePlateIsTheCataloguesSinglePlate()
	{
		MadePart plate = PartsList.of(three(), RECIPES).rows().stream().map(PartsList.Row::part).filter(p -> p.name().equals("SinglePlate"))
				.findFirst().orElseThrow();
		Generate.Part catalogue = Generate.parts().stream().filter(p -> p.path().equals("Plates/SinglePlate.stl")).findFirst().orElseThrow();
		assertEquals(0, ShapeCheck.symmetricDifference(CSG, CSG.translate3D(-12, -12, 0).transform(plate.printShape()), catalogue.make().apply(CSG)), 1e-9);
	}

	/** The older and the newer axle 7 have one name and two lengths: one file could not serve both. */
	@Test
	void twoDifferentPartsOfOneNameAreRefused()
	{
		MadePart older = new BBAxlesAndPlatesOld(CSG, 32).axlePart(7), newer = new BBAxlesAndPlates(CSG, 32).axlePart(7, false);
		assertEquals(older.name(), newer.name());
		Structure s = new Structure(1.0);
		s.place("one", older, Vec3i.ZERO, Rotation.IDENTITY);
		s.place("two", newer, new Vec3i(5, 0, 0), Rotation.IDENTITY);
		assertThrows(IllegalArgumentException.class, () -> PartsList.of(s, RECIPES));
	}

	/** Either difference is enough: the same points on another shape, or the same shape with other points. */
	@Test
	void aDifferenceInShapeOrInPointsAloneIsRefused()
	{
		MadePart cube = new BasicBricks(CSG, 1.0, 32).bar(1, 1, 1);
		MadePart otherShape = new MadePart(cube.name(), CSG.box3D(20, 20, 20, true), cube.points(), cube.printTurn());
		MadePart otherPoints = new MadePart(cube.name(), cube.shape(), cube.points().subList(1, cube.points().size()), cube.printTurn());
		for (MadePart other : new MadePart[] {otherShape, otherPoints})
		{
			Structure s = new Structure(1.0);
			s.place("one", cube, Vec3i.ZERO, Rotation.IDENTITY);
			s.place("two", other, new Vec3i(5, 0, 0), Rotation.IDENTITY);
			assertThrows(IllegalArgumentException.class, () -> PartsList.of(s, RECIPES));
		}
	}
}
