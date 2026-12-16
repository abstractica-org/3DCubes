package org.abstractica.smartcubes.editor;

import org.abstractica.javacsg.JavaCSG;
import org.abstractica.javacsg.JavaCSGFactory;
import org.abstractica.smartcubes.base.bricks.BasicBricks;
import org.abstractica.smartcubes.base.connection.Direction;
import org.abstractica.smartcubes.structure.Joint;
import org.abstractica.smartcubes.structure.JointKind;
import org.abstractica.smartcubes.structure.JointRecipes;
import org.abstractica.smartcubes.structure.PartsList;
import org.abstractica.smartcubes.structure.Rotation;
import org.abstractica.smartcubes.structure.Structure;
import org.abstractica.smartcubes.structure.StructureFile;
import org.abstractica.smartcubes.structure.Vec3i;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Joining (PLAN.md phase 9, step 3): pick two parts and a joint's kind, and the editor puts the joint where their holes
 * face each other, with the recipe's clickers and plates; a joint is removed by picking one of its parts; the structure
 * is saved back to its file, and the parts list is asked for.
 */
class JoiningTest
{
	private static final JavaCSG CSG = JavaCSGFactory.createManifold();

	@TempDir
	Path dir;

	/**
	 * "lower", a 3-long bar along x in cell (0, 0, 0); "upper", a cube on its first cell, joined fixed along +z; "side",
	 * a cube in cell (0, 2, 0), 8 mm off lower's +y face, not joined; and "far", a cube in cell (10, 0, 0).
	 */
	private EditorStructure small() throws Exception
	{
		BasicBricks bricks = new BasicBricks(CSG, 1.0, EditorStructure.ANGULAR_RESOLUTION);
		Structure s = new Structure(1.0);
		s.place("lower", bricks.bar(3, 1, 1), Vec3i.ZERO, Rotation.IDENTITY);
		s.place("upper", bricks.bar(1, 1, 1), new Vec3i(0, 0, 2), Rotation.IDENTITY);
		s.place("side", bricks.bar(1, 1, 1), new Vec3i(0, 2, 0), Rotation.IDENTITY);
		s.place("far", bricks.bar(1, 1, 1), new Vec3i(10, 0, 0), Rotation.IDENTITY);
		s.join("lower", "upper", Vec3i.ZERO, Direction.Z_PLUS, JointKind.FIXED);
		return load(s);
	}

	/** Two 3-long bars along x, "a" in cell (0, 0, 0) and "b" two cells above: they meet at three places. */
	private EditorStructure twoBars() throws Exception
	{
		BasicBricks bricks = new BasicBricks(CSG, 1.0, EditorStructure.ANGULAR_RESOLUTION);
		Structure s = new Structure(1.0);
		s.place("a", bricks.bar(3, 1, 1), Vec3i.ZERO, Rotation.IDENTITY);
		s.place("b", bricks.bar(3, 1, 1), new Vec3i(0, 0, 2), Rotation.IDENTITY);
		return load(s);
	}

	private EditorStructure load(Structure s) throws Exception
	{
		Path file = dir.resolve("structure.txt");
		StructureFile.save(s, file);
		return EditorStructure.load(file);
	}

	private static Set<String> keys(List<EditorStructure.PartView> parts)
	{
		return parts.stream().map(JoiningTest::key).collect(Collectors.toSet());
	}

	private static String key(EditorStructure.PartView p)
	{
		return p.name() + "|" + p.mesh() + "|" + java.util.Arrays.toString(p.matrix()) + "|" + p.placed();
	}

	/** The change applied to the parts before, as the page does, gives the parts after; every added part's mesh is in it. */
	private static void assertChangeIsExact(EditorStructure e, List<EditorStructure.PartView> before, EditorStructure.Change c)
	{
		Set<String> removed = new HashSet<>(c.removed());
		Set<String> after = before.stream().filter(p -> !removed.contains(p.name())).map(JoiningTest::key).collect(Collectors.toSet());
		for (EditorStructure.PartView p : c.added())
		{
			assertTrue(after.add(key(p)), "added once: " + p.name());
		}
		assertEquals(keys(e.view().parts()), after);
		Set<String> inAnswer = c.meshes().stream().map(EditorStructure.MeshView::id).collect(Collectors.toSet());
		for (EditorStructure.PartView p : c.added())
		{
			assertTrue(inAnswer.contains(p.mesh()), p.name() + "'s mesh is in the answer");
			assertNotNull(e.glb(p.mesh()));
		}
	}

	@Test
	void joinPutsTheJointWhereTheHolesFaceEachOther() throws Exception
	{
		EditorStructure e = small();
		List<EditorStructure.PartView> before = e.view().parts();
		EditorStructure.Change c = e.join("lower", "side", "FIXED", null, null);

		List<Joint> joints = e.structure().joints();
		assertEquals(2, joints.size());
		assertEquals(new Joint("lower", "side", Vec3i.ZERO, Direction.Y_PLUS, JointKind.FIXED), joints.get(1));
		assertChangeIsExact(e, before, c);
		assertEquals(List.of(), c.removed(), "a new joint moves nothing");
		assertFalse(c.added().isEmpty());
		assertTrue(c.added().stream().allMatch(p -> p.name().startsWith("joint 1: ") && !p.placed()), "only the joint's own parts come");
		JointRecipes recipes = new JointRecipes(CSG, 1.0, EditorStructure.ANGULAR_RESOLUTION);
		assertEquals(recipes.parts(joints.get(1)).size(), c.added().size(), "every part of the recipe");
		assertEquals(List.of(), c.problems());
		assertTrue(c.canUndo());
	}

	/**
	 * Joining moves no part: the part that turns is the one the recipe gives the turn plate (its round pocket lets the
	 * double clicker spin), the other a square plate that holds it. Either way round, the shift-clicked part is the one.
	 */
	@Test
	void theSecondPartIsTheOneThatTurns() throws Exception
	{
		EditorStructure e = small();
		List<EditorStructure.PartView> before = e.view().parts();
		EditorStructure.Change c = e.join("side", "lower", "ROTATING_PLAIN", null, null);
		Set<String> added = c.added().stream().map(EditorStructure.PartView::name).collect(Collectors.toSet());
		assertEquals(Set.of("joint 1: double clicker", "joint 1: square plate on side", "joint 1: turn plate on lower"), added,
				"lower, picked second, turns");
		Joint j = e.structure().joints().get(1);
		assertEquals(new Joint("side", "lower", new Vec3i(0, 2, 0), Direction.Y_MINUS, JointKind.ROTATING_PLAIN), j);
		assertEquals(List.of(), e.structure().check(new JointRecipes(CSG, 1.0, EditorStructure.ANGULAR_RESOLUTION)));
		assertEquals(List.of(), c.removed(), "no placed part moved");
		assertEquals(keys(before.stream().filter(EditorStructure.PartView::placed).toList()),
				keys(e.view().parts().stream().filter(EditorStructure.PartView::placed).toList()));

		EditorStructure other = small();
		Set<String> swapped = other.join("lower", "side", "ROTATING_PLAIN", null, null).added().stream()
				.map(EditorStructure.PartView::name).collect(Collectors.toSet());
		assertTrue(swapped.contains("joint 1: turn plate on side") && !swapped.contains("joint 1: turn plate on lower"), swapped.toString());
	}

	@Test
	void whereTheyMeetAtSeveralPlacesThePointsClickedChoose() throws Exception
	{
		EditorStructure e = twoBars();
		// near the far end (cell 2, x = 44 mm): on a's top and b's bottom
		EditorStructure.Change far = e.join("a", "b", "FIXED", new double[] {42, 12, 24}, new double[] {46, 10, 32});
		assertEquals(new Vec3i(2, 0, 0), e.structure().joints().get(0).cell());
		// near the first cell, b's point alone
		EditorStructure.Change near = e.join("a", "b", "FIXED", null, new double[] {10, 12, 32});
		assertEquals(new Vec3i(0, 0, 0), e.structure().joints().get(1).cell());
		assertEquals(List.of(), far.problems());
		assertEquals(List.of(), near.problems(), "joints two cells apart leave each other room");
		// the one place left, wherever the clicks were
		EditorStructure.Change middle = e.join("a", "b", "FIXED", new double[] {44, 12, 24}, new double[] {44, 12, 32});
		assertEquals(new Vec3i(1, 0, 0), e.structure().joints().get(2).cell());
		for (Joint j : e.structure().joints())
		{
			assertEquals(Direction.Z_PLUS, j.toward());
		}
		// a square plate is wider than a cell, so joints in cells side by side overlap: the quick check says so
		assertFalse(middle.problems().isEmpty());
		assertTrue(middle.problems().stream().allMatch(p -> p.contains("joint 2: ") && p.contains("overlap")), middle.problems().toString());
		IllegalArgumentException full = assertThrows(IllegalArgumentException.class, () -> e.join("b", "a", "FIXED", null, null));
		assertTrue(full.getMessage().contains("has a joint already"), full.getMessage());
	}

	@Test
	void aJoinThatCannotBeMadeChangesNothing() throws Exception
	{
		EditorStructure e = small();
		String before = StructureFile.text(e.structure());
		List<EditorStructure.PartView> parts = e.view().parts();
		for (String[] bad : new String[][] {
				{"lower", "far", "FIXED", "no holes facing"},
				{"lower", "upper", "FIXED", "has a joint already"},
				{"lower", "lower", "FIXED", "two parts"},
				{"lower", "side", "GLUED", "FIXED, ROTATING_PLAIN or ROTATING_BEARING"},
				{"lower", "nobody", "FIXED", "No placed part named nobody"},
				{"lower", "joint 0: clicker", "FIXED", "follow from the placed parts"}})
		{
			IllegalArgumentException x = assertThrows(IllegalArgumentException.class, () -> e.join(bad[0], bad[1], bad[2], null, null));
			assertTrue(x.getMessage().contains(bad[3]), x.getMessage());
		}
		assertThrows(IllegalArgumentException.class, () -> e.join("lower", "side", "FIXED", new double[] {1, 2}, null));
		assertEquals(before, StructureFile.text(e.structure()));
		assertEquals(keys(parts), keys(e.view().parts()));
		assertFalse(e.view().canUndo(), "nothing to undo");
	}

	@Test
	void aJoinIsUndone() throws Exception
	{
		EditorStructure e = small();
		List<EditorStructure.PartView> start = e.view().parts();
		e.join("lower", "side", "ROTATING_PLAIN", null, null);
		List<EditorStructure.PartView> joined = e.view().parts();
		EditorStructure.Change c = e.undo();
		assertChangeIsExact(e, joined, c);
		assertEquals(keys(start), keys(e.view().parts()));
		assertEquals(1, e.structure().joints().size());
	}

	@Test
	void unjoinRemovesTheJointOfThePickedPart() throws Exception
	{
		EditorStructure e = small();
		e.join("lower", "side", "FIXED", null, null);
		List<EditorStructure.PartView> before = e.view().parts();
		String jointZeroPart = before.stream().map(EditorStructure.PartView::name).filter(n -> n.startsWith("joint 0: ")).findFirst().orElseThrow();
		EditorStructure.Change c = e.unjoin(jointZeroPart);
		assertChangeIsExact(e, before, c);
		assertEquals(List.of(new Joint("lower", "side", Vec3i.ZERO, Direction.Y_PLUS, JointKind.FIXED)), e.structure().joints(),
				"joint 0 is gone; the other is joint 0 now");
		assertTrue(c.removed().stream().anyMatch(n -> n.startsWith("joint 1: ")), "the old joint 1's parts go under their old names");
		assertTrue(c.added().stream().allMatch(p -> p.name().startsWith("joint 0: ")), "and come back as joint 0's");
		e.undo();
		assertEquals(keys(before), keys(e.view().parts()));
	}

	@Test
	void unjoinWantsAJointsPart() throws Exception
	{
		EditorStructure e = small();
		String before = StructureFile.text(e.structure());
		for (String name : new String[] {"lower", "joint 7: clicker", "joint 0: nothing of the sort", "plate 0: x", null})
		{
			assertThrows(IllegalArgumentException.class, () -> e.unjoin(name), String.valueOf(name));
		}
		// a number too large for an int: a plain answer, not a NumberFormatException
		IllegalArgumentException big = assertThrows(IllegalArgumentException.class, () -> e.unjoin("joint 99999999999: x"));
		assertEquals("joint 99999999999: x is not a part of a joint", big.getMessage());
		assertEquals(before, StructureFile.text(e.structure()));
		assertFalse(e.view().canUndo());
	}

	@Test
	void aBearingJointBringsItsBearingAndUnjoiningTakesItsAxle() throws Exception
	{
		EditorStructure e = twoBars();
		e.join("a", "b", "ROTATING_BEARING", null, new double[] {12, 12, 32});
		assertEquals(JointKind.ROTATING_BEARING, e.structure().joints().get(0).kind());
		assertTrue(e.partsList().rows().stream().anyMatch(EditorStructure.PartsListView.Row::bought), "the bought thrust bearing");
		assertEquals(1, e.structure().axles().size(), "the axle through both bars' holes");
		String axlePart = e.view().parts().stream().map(EditorStructure.PartView::name).filter(n -> n.startsWith("axle 0: ")).findFirst().orElseThrow();
		IllegalArgumentException x = assertThrows(IllegalArgumentException.class, () -> e.unjoin(axlePart));
		assertTrue(x.getMessage().contains("comes with its bearing joints"), x.getMessage());
		assertEquals(List.of(), e.checkAll());
		String jointPart = e.view().parts().stream().map(EditorStructure.PartView::name).filter(n -> n.startsWith("joint 0: ")).findFirst().orElseThrow();
		e.unjoin(jointPart);
		assertTrue(e.view().parts().stream().noneMatch(p -> p.name().startsWith("axle ") || p.name().startsWith("joint ")));
	}

	@Test
	void saveWritesTheStructureAsItStands() throws Exception
	{
		EditorStructure e = small();
		e.join("lower", "side", "ROTATING_PLAIN", null, null);
		e.add("far", new double[] {175, 9, 24}, new double[] {0, 0, -1}, 2);
		Path file = e.save();
		assertEquals(dir.resolve("structure.txt"), file);
		assertEquals(StructureFile.text(e.structure()), Files.readString(file));
		Structure back = StructureFile.load(file, CSG, EditorStructure.ANGULAR_RESOLUTION);
		assertEquals(e.structure().joints(), back.joints());
		assertEquals(e.structure().placements().size(), back.placements().size());
		EditorStructure again = EditorStructure.load(file);
		assertEquals(keys(e.view().parts()), keys(again.view().parts()), "loaded again, the editor shows the same");
	}

	@Test
	void saveKeepsTheFilesLeadingCommentsAndReplacesTheFileWhole() throws Exception
	{
		BasicBricks bricks = new BasicBricks(CSG, 1.0, EditorStructure.ANGULAR_RESOLUTION);
		Structure s = new Structure(1.0);
		s.place("lower", bricks.bar(3, 1, 1), Vec3i.ZERO, Rotation.IDENTITY);
		s.place("upper", bricks.bar(1, 1, 1), new Vec3i(0, 0, 2), Rotation.IDENTITY);
		Path file = dir.resolve("commented.txt");
		String comments = "# The test's structure\n#   made by hand\n\n# third line\n";
		Files.writeString(file, comments + StructureFile.text(s) + "# a comment further down is not kept\n");
		EditorStructure e = EditorStructure.load(file);
		e.join("lower", "upper", "FIXED", null, null);
		e.save();
		assertEquals(comments + StructureFile.text(e.structure()), Files.readString(file));
		e.save();
		assertEquals(comments + StructureFile.text(e.structure()), Files.readString(file), "saved twice, the comments once");
		try (java.util.stream.Stream<Path> files = Files.list(dir))
		{
			assertEquals(List.of("commented.txt"), files.map(p -> p.getFileName().toString()).sorted().toList(), "no temporary file left");
		}
		assertEquals("", EditorStructure.leadingComments(StructureFile.text(s)), "no comments, nothing added");
		assertEquals("# a\n", EditorStructure.leadingComments("# a\r\nSmartCubes structure 1\n"));
	}

	@Test
	void saveKeepsTheFilesPermissionsAndALinkStaysALink() throws Exception
	{
		EditorStructure first = small();
		Path file = dir.resolve("structure.txt");
		java.util.Set<java.nio.file.attribute.PosixFilePermission> readable = java.nio.file.attribute.PosixFilePermissions.fromString("rw-r--r--");
		Files.setPosixFilePermissions(file, readable);
		first.join("lower", "side", "FIXED", null, null);
		first.save();
		assertEquals(readable, Files.getPosixFilePermissions(file), "saving keeps who may read the file");

		Path link = Files.createSymbolicLink(dir.resolve("link.txt"), file);
		EditorStructure e = EditorStructure.load(link);
		e.unjoin(e.view().parts().stream().map(EditorStructure.PartView::name).filter(n -> n.startsWith("joint 0: ")).findFirst().orElseThrow());
		e.save();
		assertTrue(Files.isSymbolicLink(link), "the link is still a link");
		assertEquals(StructureFile.text(e.structure()), Files.readString(file), "and the file it leads to was written");
		assertEquals(readable, Files.getPosixFilePermissions(file));
	}

	@Test
	void thePartsListCountsEveryPartShown() throws Exception
	{
		EditorStructure e = small();
		e.join("lower", "side", "FIXED", null, null);
		EditorStructure.PartsListView list = e.partsList();
		assertEquals(e.view().parts().size(), list.rows().stream().mapToInt(EditorStructure.PartsListView.Row::count).sum());
		PartsList library = PartsList.of(e.structure(), new JointRecipes(CSG, 1.0, EditorStructure.ANGULAR_RESOLUTION));
		assertEquals(library.text(), list.text());
		assertEquals(3, list.rows().stream().filter(r -> r.part().equals("Cube1x1x1")).findFirst().orElseThrow().count(), "upper, side, far");
	}
}
