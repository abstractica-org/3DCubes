package org.abstractica.smartcubes.editor;

import org.abstractica.javacsg.JavaCSG;
import org.abstractica.javacsg.JavaCSGFactory;
import org.abstractica.smartcubes.base.bricks.BasicBricks;
import org.abstractica.smartcubes.base.connection.Direction;
import org.abstractica.smartcubes.structure.FlatPlate;
import org.abstractica.smartcubes.structure.Joint;
import org.abstractica.smartcubes.structure.JointKind;
import org.abstractica.smartcubes.structure.JointRecipes;
import org.abstractica.smartcubes.structure.PartCatalogue;
import org.abstractica.smartcubes.structure.PartsList;
import org.abstractica.smartcubes.structure.PlateChooser;
import org.abstractica.smartcubes.structure.Rotation;
import org.abstractica.smartcubes.structure.Stiffener;
import org.abstractica.smartcubes.structure.Structure;
import org.abstractica.smartcubes.structure.StructureFile;
import org.abstractica.smartcubes.structure.Vec3i;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Plates and print files (PLAN.md phase 9, step 4): choose a structure's plates, add a stiffening plate by hand, remove a
 * plate, and write the print files at angular resolution 128.
 */
class PlatesTest
{
	private static final JavaCSG CSG = JavaCSGFactory.createManifold();

	@TempDir
	Path dir;

	/** Two 3-long bars along x end to end, "a" in cell (0, 0, 0) and "b" in cell (4, 0, 0), joined FIXED at a's last cell. */
	private EditorStructure endToEnd() throws Exception
	{
		BasicBricks bricks = new BasicBricks(CSG, 1.0, EditorStructure.ANGULAR_RESOLUTION);
		Structure s = new Structure(1.0);
		s.place("a", bricks.bar(3, 1, 1), Vec3i.ZERO, Rotation.IDENTITY);
		s.place("b", bricks.bar(3, 1, 1), new Vec3i(4, 0, 0), Rotation.IDENTITY);
		s.join("a", "b", new Vec3i(2, 0, 0), Direction.X_PLUS, JointKind.FIXED);
		return load(s, "structure.txt");
	}

	private EditorStructure load(Structure s, String name) throws Exception
	{
		Path file = dir.resolve(name);
		StructureFile.save(s, file);
		return EditorStructure.load(file);
	}

	private static Set<String> keys(List<EditorStructure.PartView> parts)
	{
		return parts.stream().map(p -> p.name() + "|" + p.mesh() + "|" + java.util.Arrays.toString(p.matrix()) + "|" + p.placed())
				.collect(Collectors.toSet());
	}

	/** The change applied to the parts before, as the page does, gives the parts after. */
	private static void assertChangeIsExact(EditorStructure e, List<EditorStructure.PartView> before, EditorStructure.Change c)
	{
		Set<String> removed = new HashSet<>(c.removed());
		List<EditorStructure.PartView> after = new ArrayList<>(before.stream().filter(p -> !removed.contains(p.name())).toList());
		after.addAll(c.added());
		assertEquals(keys(e.view().parts()), keys(after));
		Set<String> inAnswer = c.meshes().stream().map(EditorStructure.MeshView::id).collect(Collectors.toSet());
		assertTrue(c.added().stream().allMatch(p -> inAnswer.contains(p.mesh())), "every added part's mesh is in the answer");
	}

	/** Every face a tile covers, counted once per tile: a face twice in it is covered twice. */
	private static List<Stiffener.Face> tileFaces(Structure s)
	{
		List<Stiffener.Face> faces = new ArrayList<>();
		for (Joint j : s.joints())
		{
			for (Stiffener st : j.stiffeners())
			{
				st.tiles(j).forEach(t -> faces.add(t.face()));
			}
		}
		for (FlatPlate f : s.plates())
		{
			f.tiles().forEach(t -> faces.add(t.face()));
		}
		return faces;
	}

	private static String partOf(EditorStructure e, String prefix)
	{
		return e.view().parts().stream().map(EditorStructure.PartView::name).filter(n -> n.startsWith(prefix)).findFirst().orElseThrow();
	}

	@Test
	void choosePlatesAddsTheChoiceAsOneUndoStep() throws Exception
	{
		EditorStructure e = endToEnd();
		List<EditorStructure.PartView> before = e.view().parts();
		EditorStructure.PlatesChange p = e.choosePlates();

		// two bars end to end: a LongPlate2_el on each of the four sides (knowledge/structures/stiffening-plates/plate-chooser)
		assertEquals(4, p.added());
		assertEquals(0, p.leftOut());
		assertEquals(List.of(), p.bare());
		assertEquals(4, e.structure().plates().size());
		assertTrue(e.structure().plates().stream().allMatch(f -> f.shape() == FlatPlate.Shape.LONG_EL));
		assertEquals(Set.of(Direction.Y_MINUS, Direction.Y_PLUS, Direction.Z_MINUS, Direction.Z_PLUS),
				e.structure().plates().stream().map(FlatPlate::facing).collect(Collectors.toSet()));
		assertChangeIsExact(e, before, p.change());
		assertTrue(p.change().added().stream().allMatch(v -> v.name().startsWith("plate ") || v.name().startsWith("joint 0: ")),
				"only plates come (and the joint's own plates go where a tile stands in)");
		assertEquals(List.of(), p.change().problems());
		assertTrue(p.change().canUndo());
		e.undo();
		assertEquals(keys(before), keys(e.view().parts()));
		assertFalse(e.view().canUndo(), "one undo step");
	}

	/**
	 * On a structure that has plates, the chooser offers only plates that fit beside them: one on a face a plate covers adds a
	 * joint problem, one through a plate overlaps it. So a second choice adds nothing, and after a plate is removed it plates
	 * only that side again.
	 */
	@Test
	void onAStructureWithPlatesItAddsOnlyWhereThereIsRoom() throws Exception
	{
		EditorStructure e = endToEnd();
		e.choosePlates();
		String plated = StructureFile.text(e.structure());
		EditorStructure.PlatesChange again = e.choosePlates();
		assertEquals(0, again.added());
		assertEquals(0, again.leftOut(), "the chooser itself offered nothing on a covered face");
		assertEquals(List.of(), again.bare(), "a joint plated before is not bare");
		assertEquals(List.of(), again.change().added());
		assertEquals(List.of(), again.change().removed());
		assertEquals(plated, StructureFile.text(e.structure()));
		e.undo();
		assertFalse(e.view().canUndo(), "a choice that adds nothing pushes no undo step");

		e.choosePlates();
		FlatPlate top = e.structure().plates().stream().filter(f -> f.facing() == Direction.Z_PLUS).findFirst().orElseThrow();
		int k = e.structure().plates().indexOf(top);
		e.removePlate(partOf(e, "plate " + k + ": "));
		assertEquals(3, e.structure().plates().size());
		EditorStructure.PlatesChange refill = e.choosePlates();
		assertEquals(1, refill.added());
		List<Stiffener.Face> faces = tileFaces(e.structure());
		assertEquals(new HashSet<>(faces).size(), faces.size(), "no face is covered twice");
		assertEquals(Direction.Z_PLUS, e.structure().plates().get(3).facing());
		assertEquals(List.of(), e.structure().jointProblems());

		// stiffening plates by hand on every side, then the chooser: nothing more
		EditorStructure s = endToEnd();
		for (int n = 0; n < 4; n++)
		{
			s.stiffen("joint 0: double clicker");
		}
		EditorStructure.PlatesChange none = s.choosePlates();
		assertEquals(0, none.added());
		assertEquals(List.of(), none.bare());
	}

	/**
	 * The editor's own guard, which the chooser never needs (it offers nothing on a covered face): handed a choice with every
	 * plate twice, it adds each once and leaves the second out; handed the same choice again, it adds nothing, pushes no undo
	 * step and changes nothing.
	 */
	@Test
	void theGuardLeavesOutAPlateOnAFaceAlreadyCovered() throws Exception
	{
		EditorStructure e = endToEnd();
		JointRecipes recipes = new JointRecipes(CSG, 1.0, EditorStructure.ANGULAR_RESOLUTION);
		PlateChooser.Choice choice = new PlateChooser(e.structure(), recipes).choose();
		assertEquals(4, choice.chosen().size());
		List<PlateChooser.Candidate> twice = new ArrayList<>(choice.chosen());
		twice.addAll(choice.chosen());

		EditorStructure.PlatesChange p = e.addChoice(new PlateChooser.Choice(twice, List.of(), 0, 0, 0));
		assertEquals(4, p.added());
		assertEquals(4, p.leftOut(), "each plate's second copy lies on its own first copy's faces");
		assertEquals(List.of(), p.bare());
		assertEquals(4, e.structure().plates().size());
		List<Stiffener.Face> faces = tileFaces(e.structure());
		assertEquals(new HashSet<>(faces).size(), faces.size(), "no face is covered twice");

		String plated = StructureFile.text(e.structure());
		EditorStructure.PlatesChange again = e.addChoice(choice);
		assertEquals(0, again.added());
		assertEquals(4, again.leftOut(), "every plate lies on a plate already there");
		assertEquals(List.of(), again.bare(), "the joint is plated by the plates already there");
		assertEquals(List.of(), again.change().added());
		assertEquals(plated, StructureFile.text(e.structure()));
		e.undo();
		assertFalse(e.view().canUndo(), "the second choice pushed no undo step");
	}

	/**
	 * A corner the joint has already (added by the guard's own first pass), handed to it again, is left out; the joint keeps
	 * its one corner. Its tiles lie on faces the first copy covers, so the face check catches it: the guard's second clause
	 * (a corner the joint has already) is subsumed by the face check and this test does not tell it apart.
	 */
	@Test
	void theGuardLeavesOutACornerTheJointHasAlready() throws Exception
	{
		// a 4-long bar and a 4-long upright on its end: the chooser offers corners there (PlateChooserTest)
		BasicBricks bricks = new BasicBricks(CSG, 1.0, EditorStructure.ANGULAR_RESOLUTION);
		Structure s = new Structure(1.0);
		s.place("bar", bricks.bar(4, 1, 1), Vec3i.ZERO, Rotation.IDENTITY);
		s.place("up", bricks.bar(1, 1, 4), new Vec3i(0, 0, 2), Rotation.IDENTITY);
		s.join("bar", "up", Vec3i.ZERO, Direction.Z_PLUS, JointKind.FIXED);
		EditorStructure e = load(s, "corner.txt");
		JointRecipes recipes = new JointRecipes(CSG, 1.0, EditorStructure.ANGULAR_RESOLUTION);
		PlateChooser.Candidate corner = new PlateChooser(e.structure(), recipes).candidates().stream()
				.filter(c -> c.plate() == null && c.joint() == 0).findFirst().orElseThrow();
		PlateChooser.Choice one = new PlateChooser.Choice(List.of(corner), List.of(), 0, 0, 0);

		assertEquals(1, e.addChoice(one).added());
		List<Stiffener> had = e.structure().joints().get(0).stiffeners();
		assertEquals(List.of(corner.stiffener()), had);

		EditorStructure.PlatesChange p = e.addChoice(one);
		assertEquals(0, p.added());
		assertEquals(1, p.leftOut());
		assertEquals(had, e.structure().joints().get(0).stiffeners());
	}

	/**
	 * A foot on four cubes: no plate fits beside it, but one square plate on its own faces takes the place of the four joints'
	 * small plates there, and counts (Tog's ruling of 2026-12-23). So none is bare, and a second choice adds nothing.
	 */
	@Test
	void aSquareUnderAFootLeavesNoJointBare() throws Exception
	{
		PartCatalogue catalogue = new PartCatalogue(CSG, 1.0, EditorStructure.ANGULAR_RESOLUTION);
		Structure s = new Structure(1.0);
		s.place("foot", catalogue.part("PrinterStand"), new Vec3i(0, 0, 2), Rotation.IDENTITY);
		for (int i = 0; i < 4; i++)
		{
			Vec3i cell = new Vec3i(2 * (i % 2), 2 * (i / 2), 0);
			s.place("c" + i, catalogue.part("Cube1x1x1"), cell, Rotation.IDENTITY);
			s.join("c" + i, "foot", cell, Direction.Z_PLUS, JointKind.FIXED);
		}
		EditorStructure e = load(s, "foot.txt");
		EditorStructure.PlatesChange p = e.choosePlates();
		assertEquals(1, p.added());
		assertEquals(FlatPlate.Shape.SQUARE, e.structure().plates().get(0).shape());
		assertEquals(List.of(), p.bare());
		assertEquals(List.of(), p.change().problems());
		EditorStructure.PlatesChange again = e.choosePlates();
		assertEquals(0, again.added());
		assertEquals(List.of(), again.bare());
	}

	@Test
	void aTurningJointGetsNoPlateAndIsNotBare_aJointNothingFitsIsBare() throws Exception
	{
		BasicBricks bricks = new BasicBricks(CSG, 1.0, EditorStructure.ANGULAR_RESOLUTION);
		Structure s = new Structure(1.0);
		s.place("a", bricks.bar(3, 1, 1), Vec3i.ZERO, Rotation.IDENTITY);
		s.place("b", bricks.bar(3, 1, 1), new Vec3i(4, 0, 0), Rotation.IDENTITY);
		s.join("a", "b", new Vec3i(2, 0, 0), Direction.X_PLUS, JointKind.ROTATING_PLAIN);
		EditorStructure e = load(s, "turning.txt");
		EditorStructure.PlatesChange p = e.choosePlates();
		assertEquals(0, p.added());
		assertEquals(List.of(), p.bare());
		assertTrue(e.structure().plates().isEmpty());

		// on the 8 mm grid the chooser has no flat plates, and two cubes leave no corner room: joint 0 stays bare
		BasicBricks half = new BasicBricks(CSG, 0.5, EditorStructure.ANGULAR_RESOLUTION);
		Structure h = new Structure(0.5);
		h.place("a", half.bar(1, 1, 1), Vec3i.ZERO, Rotation.IDENTITY);
		h.place("b", half.bar(1, 1, 1), new Vec3i(0, 0, 2), Rotation.IDENTITY);
		h.join("a", "b", Vec3i.ZERO, Direction.Z_PLUS, JointKind.FIXED);
		EditorStructure small = load(h, "half.txt");
		EditorStructure.PlatesChange bare = small.choosePlates();
		assertEquals(List.of(new EditorStructure.BareJoint(0, "a", "b", "no candidate at all: no plate fits there alone")), bare.bare());
	}

	@Test
	void pAddsTheNextStiffenerThatFitsUntilNoneDoes() throws Exception
	{
		EditorStructure e = endToEnd();
		Structure start = e.structure();
		List<Stiffener> fit = start.stiffenersThatFit(0, new JointRecipes(CSG, 1.0, EditorStructure.ANGULAR_RESOLUTION));
		assertFalse(fit.isEmpty());
		List<EditorStructure.PartView> before = e.view().parts();
		EditorStructure.Change c = e.stiffen("joint 0: square plate on a");
		assertEquals(List.of(fit.get(0)), e.structure().joints().get(0).stiffeners(), "the first that fits");
		assertChangeIsExact(e, before, c);
		assertTrue(c.added().stream().allMatch(v -> v.name().startsWith("joint 0: ")));
		assertEquals(List.of(), c.problems());
		Set<Stiffener> seen = new HashSet<>(e.structure().joints().get(0).stiffeners());
		IllegalArgumentException full = null;
		for (int n = 0; n < 40 && full == null; n++)
		{
			try
			{
				e.stiffen("joint 0: double clicker");
				List<Stiffener> now = e.structure().joints().get(0).stiffeners();
				assertTrue(seen.add(now.get(now.size() - 1)), "each press adds one not there yet");
			}
			catch (IllegalArgumentException x)
			{
				full = x;
			}
		}
		assertTrue(full != null && full.getMessage().contains("No more stiffening plates fit at joint 0"), String.valueOf(full));
		assertEquals(4, seen.size(), "a long plate on each side of two bars end to end");
		assertEquals(List.of(), e.checkAll());
		for (int n = 0; n < 4; n++)
		{
			e.undo();
		}
		assertEquals(keys(before), keys(e.view().parts()), "one undo step each");
	}

	@Test
	void pIsRefusedOnATurningJointAndOnAPartNotAJoints() throws Exception
	{
		EditorStructure e = endToEnd();
		String before = StructureFile.text(e.structure());
		IllegalArgumentException notJoint = assertThrows(IllegalArgumentException.class, () -> e.stiffen("a"));
		assertTrue(notJoint.getMessage().contains("Pick a part of a fixed joint"), notJoint.getMessage());
		assertThrows(IllegalArgumentException.class, () -> e.stiffen("joint 3: double clicker"));
		assertThrows(IllegalArgumentException.class, () -> e.stiffen(null));
		e.unjoin("joint 0: double clicker");
		e.join("a", "b", "ROTATING_PLAIN", null, null);
		String turning = StructureFile.text(e.structure());
		IllegalArgumentException turns = assertThrows(IllegalArgumentException.class, () -> e.stiffen("joint 0: double clicker"));
		assertTrue(turns.getMessage().contains("turns") && turns.getMessage().contains("hold it still"), turns.getMessage());
		assertEquals(turning, StructureFile.text(e.structure()));
		assertNotEquals(before, turning);
	}

	@Test
	void deleteOnAPlateRemovesThatPlateOnly() throws Exception
	{
		EditorStructure e = endToEnd();
		e.choosePlates();
		List<FlatPlate> plates = e.structure().plates();
		List<EditorStructure.PartView> before = e.view().parts();
		EditorStructure.Change c = e.removePlate(partOf(e, "plate 1: base clicker"));
		List<FlatPlate> left = new ArrayList<>(plates);
		left.remove(1);
		assertEquals(left, e.structure().plates());
		assertEquals(1, e.structure().joints().size(), "the joint stays");
		assertChangeIsExact(e, before, c);
		assertTrue(c.removed().stream().anyMatch(n -> n.startsWith("plate 3: ")), "later plates are renumbered");
		for (String bad : new String[] {"plate 9: x", "a", "joint 0: double clicker", "plate 99999999999: x", null})
		{
			assertThrows(IllegalArgumentException.class, () -> e.removePlate(bad), String.valueOf(bad));
		}
	}

	@Test
	void deleteOnAStiffenersPartRemovesOnlyThatStiffener() throws Exception
	{
		EditorStructure e = endToEnd();
		e.stiffen("joint 0: double clicker");
		e.stiffen("joint 0: double clicker");
		List<Stiffener> both = e.structure().joints().get(0).stiffeners();
		assertEquals(2, both.size());
		// the second stiffener's own parts: the joint's parts less those it has with only the first
		Set<String> withBoth = e.parts().stream().map(p -> p.name()).filter(n -> n.startsWith("joint 0: ")).collect(Collectors.toSet());
		e.undo();
		Set<String> withFirst = e.parts().stream().map(p -> p.name()).filter(n -> n.startsWith("joint 0: ")).collect(Collectors.toSet());
		e.stiffen("joint 0: double clicker");
		List<String> second = withBoth.stream().filter(n -> !withFirst.contains(n)).sorted().toList();
		assertEquals(3, second.size(), "a long plate and two base clickers: " + second);
		for (String part : second)
		{
			List<EditorStructure.PartView> before = e.view().parts();
			EditorStructure.Change c = e.unjoin(part);
			assertEquals(1, e.structure().joints().size(), "the joint stays: " + part);
			assertEquals(List.of(both.get(0)), e.structure().joints().get(0).stiffeners(), "only the second stiffener goes: " + part);
			assertChangeIsExact(e, before, c);
			e.undo();
		}
		// the first stiffener's base clicker: only the first goes
		String firstPart = withFirst.stream().filter(n -> n.contains("base clicker")).findFirst().orElseThrow();
		e.unjoin(firstPart);
		assertEquals(List.of(both.get(1)), e.structure().joints().get(0).stiffeners());
		e.undo();
		// the joint's own part: the whole joint goes, stiffeners and all
		e.unjoin("joint 0: double clicker");
		assertTrue(e.structure().joints().isEmpty());
		assertTrue(e.view().parts().stream().noneMatch(p -> p.name().startsWith("joint ")));
	}

	@Test
	void printFilesWritesEveryPrintedPartAt128() throws Exception
	{
		EditorStructure e = endToEnd();
		e.choosePlates();
		Path folder = dir.resolve("print").resolve("structure");
		EditorStructure.PrintView v = e.printFiles(folder);

		Structure fine = StructureFile.read(StructureFile.text(e.structure()), CSG, EditorStructure.PRINT_RESOLUTION);
		PartsList list = PartsList.of(fine, new JointRecipes(CSG, 1.0, EditorStructure.PRINT_RESOLUTION));
		List<String> printed = list.rows().stream().filter(r -> !r.bought()).map(r -> r.part().name() + ".stl").toList();
		assertEquals(folder.toAbsolutePath().normalize().toString(), v.folder());
		assertEquals(printed.size(), v.stls());
		assertEquals(printed, v.files());
		try (Stream<Path> files = Files.list(folder))
		{
			assertEquals(new HashSet<>(printed), files.map(p -> p.getFileName().toString()).filter(n -> n.endsWith(".stl")).collect(Collectors.toSet()));
		}
		for (String stl : printed)
		{
			assertTrue(Files.size(folder.resolve(stl)) > 84, stl + " has triangles");
		}
		assertEquals(list.text(), Files.readString(folder.resolve("parts.txt")));
		assertTrue(Files.readString(folder.resolve("parts.txt")).contains("4 x LongPlate2_el"));

		// made at 128, not at the editor's 32: a part with round holes has more triangles than made at 32, both the placed
		// bars (made by the catalogue the structure is read with) and the recipes' clickers and plates
		Path coarse = dir.resolve("coarse");
		PartsList.of(e.structure(), new JointRecipes(CSG, 1.0, EditorStructure.ANGULAR_RESOLUTION)).save(CSG, coarse);
		for (String stl : List.of("Cube3x1x1.stl", "BaseClicker.stl", "LongPlate2_el.stl"))
		{
			assertTrue(Files.size(folder.resolve(stl)) > Files.size(coarse.resolve(stl)), stl + " is finer than at 32");
		}
	}

	/**
	 * Printing again into the same folder removes the STLs of the earlier print (those its parts.txt names) that this print
	 * no longer writes, and nothing else: not the user's own files, not a file parts.txt names outside the folder, not a link.
	 */
	@Test
	void printingAgainRemovesOnlyTheEarlierPrintsFilesNoLongerNeeded() throws Exception
	{
		EditorStructure e = endToEnd();
		e.choosePlates();
		Path folder = dir.resolve("print");
		EditorStructure.PrintView first = e.printFiles(folder);
		assertTrue(first.files().contains("LongPlate2_el.stl"));
		assertEquals(List.of(), first.oldFilesRemoved());
		Files.writeString(folder.resolve("mine.stl"), "the user's own");
		Files.writeString(folder.resolve("notes.txt"), "the user's own");

		e.undo(); // the plates go
		EditorStructure.PrintView second = e.printFiles(folder);
		assertFalse(second.files().contains("LongPlate2_el.stl"));
		List<String> gone = first.files().stream().filter(f -> !second.files().contains(f)).toList();
		assertTrue(gone.contains("LongPlate2_el.stl"), gone.toString());
		assertEquals(gone, second.oldFilesRemoved());
		Set<String> expected = new HashSet<>(second.files());
		expected.add("mine.stl");
		expected.add("notes.txt");
		expected.add("parts.txt");
		try (Stream<Path> files = Files.list(folder))
		{
			assertEquals(expected, files.map(p -> p.getFileName().toString()).collect(Collectors.toSet()));
		}

		// a parts.txt that names files outside the folder, a link and a folder: none of them goes
		Path outside = dir.resolve("outside.stl");
		Files.writeString(outside, "outside");
		Path target = dir.resolve("target.stl");
		Files.writeString(target, "target");
		Files.createSymbolicLink(folder.resolve("linked.stl"), target);
		Files.createDirectories(folder.resolve("sub.stl"));
		Files.writeString(folder.resolve("parts.txt"), Files.readString(folder.resolve("parts.txt"))
				+ "1 x ../outside\n1 x " + outside.toAbsolutePath().toString().replace(".stl", "") + "\n1 x linked\n1 x sub\n");
		EditorStructure.PrintView third = e.printFiles(folder);
		assertEquals(List.of(), third.oldFilesRemoved());
		assertTrue(Files.isRegularFile(outside));
		assertTrue(Files.isSymbolicLink(folder.resolve("linked.stl")));
		assertTrue(Files.isRegularFile(target));
		assertTrue(Files.isDirectory(folder.resolve("sub.stl")));
		assertTrue(Files.isRegularFile(folder.resolve("mine.stl")));

		// a parts.txt not in UTF-8 does not stop printing
		Files.write(folder.resolve("parts.txt"), new byte[] {(byte) 0xff, (byte) 0xfe, '\n'});
		assertEquals(second.files(), e.printFiles(folder).files());
	}

	/**
	 * A folder whose parts.txt is a link is refused before anything is written (the list would go through it); an STL that
	 * is a link is replaced by the file, and the link's target is left as it was.
	 */
	@Test
	void printFilesWriteNothingThroughALink() throws Exception
	{
		EditorStructure e = endToEnd();
		Path elsewhere = dir.resolve("elsewhere.txt");
		Files.writeString(elsewhere, "not a parts list");
		Path folder = dir.resolve("linked");
		Files.createDirectories(folder);
		Files.createSymbolicLink(folder.resolve("parts.txt"), elsewhere);
		IllegalArgumentException x = assertThrows(IllegalArgumentException.class, () -> e.printFiles(folder));
		assertTrue(x.getMessage().contains("parts.txt is a link"), x.getMessage());
		assertEquals("not a parts list", Files.readString(elsewhere));
		try (Stream<Path> files = Files.list(folder))
		{
			assertEquals(1, files.count(), "nothing written");
		}

		Path target = dir.resolve("target.stl");
		Files.writeString(target, "the user's");
		Path other = dir.resolve("other");
		Files.createDirectories(other);
		Files.createSymbolicLink(other.resolve("Cube3x1x1.stl"), target);
		e.printFiles(other);
		assertFalse(Files.isSymbolicLink(other.resolve("Cube3x1x1.stl")));
		assertTrue(Files.size(other.resolve("Cube3x1x1.stl")) > 84);
		assertEquals("the user's", Files.readString(target));
	}

	@Test
	void printFilesNeverGoIntoFinalParts() throws Exception
	{
		EditorStructure e = endToEnd();
		for (Path bad : new Path[] {dir.resolve("FinalParts"), dir.resolve("FinalParts").resolve("new"), dir.resolve("x/../finalparts/y")})
		{
			IllegalArgumentException x = assertThrows(IllegalArgumentException.class, () -> e.printFiles(bad), bad.toString());
			assertTrue(x.getMessage().contains("FinalParts"), x.getMessage());
		}
		assertFalse(Files.exists(dir.resolve("FinalParts")));
		assertFalse(Files.exists(dir.resolve("finalparts")));
		// a link that leads into a FinalParts folder: refused, and nothing written there
		Path finalParts = Files.createDirectories(dir.resolve("real/FinalParts"));
		Path link = Files.createSymbolicLink(dir.resolve("innocent"), finalParts);
		for (Path bad : new Path[] {link, link.resolve("stand")})
		{
			IllegalArgumentException x = assertThrows(IllegalArgumentException.class, () -> e.printFiles(bad), bad.toString());
			assertTrue(x.getMessage().contains("FinalParts"), x.getMessage());
		}
		try (var inside = Files.list(finalParts))
		{
			assertEquals(0, inside.count());
		}
		// a link to a FinalParts folder not there yet, and a link to that link (run 29's review: answered 500): refused
		Path dangling = Files.createSymbolicLink(dir.resolve("later"), dir.resolve("gone/FinalParts"));
		Path twice = Files.createSymbolicLink(dir.resolve("later2"), Path.of("later"));
		for (Path bad : new Path[] {dangling, dangling.resolve("stand"), twice.resolve("stand")})
		{
			IllegalArgumentException x = assertThrows(IllegalArgumentException.class, () -> e.printFiles(bad), bad.toString());
			assertTrue(x.getMessage().contains("FinalParts"), x.getMessage());
		}
		assertFalse(Files.exists(dir.resolve("gone")));
		assertEquals(Path.of("print", "structure"), e.defaultPrintFolder());
	}
}
