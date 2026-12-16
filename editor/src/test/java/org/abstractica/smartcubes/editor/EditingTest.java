package org.abstractica.smartcubes.editor;

import org.abstractica.javacsg.JavaCSG;
import org.abstractica.javacsg.JavaCSGFactory;
import org.abstractica.smartcubes.base.bricks.BasicBricks;
import org.abstractica.smartcubes.base.connection.Direction;
import org.abstractica.smartcubes.structure.JointKind;
import org.abstractica.smartcubes.structure.Placement;
import org.abstractica.smartcubes.structure.Rotation;
import org.abstractica.smartcubes.structure.Structure;
import org.abstractica.smartcubes.structure.StructureFile;
import org.abstractica.smartcubes.structure.Vec3i;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Path;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * The editor's first clicks (PLAN.md phase 9, step 2): add a bar next to a picked face, turn a part, remove it, undo.
 * Each answers with what changed, which applied to the parts before gives exactly the parts after, and with the quick
 * check's problems.
 */
class EditingTest
{
	private static final JavaCSG CSG = JavaCSGFactory.createManifold();

	@TempDir
	Path dir;

	/** A long bar "lower" along x, a cube "upper" on its first cell joined by a fixed joint, and a cube "far" apart. */
	private EditorStructure small() throws Exception
	{
		BasicBricks bricks = new BasicBricks(CSG, 1.0, EditorStructure.ANGULAR_RESOLUTION);
		Structure s = new Structure(1.0);
		s.place("lower", bricks.bar(3, 1, 1), Vec3i.ZERO, Rotation.IDENTITY);
		s.place("upper", bricks.bar(1, 1, 1), new Vec3i(0, 0, 2), Rotation.IDENTITY);
		s.place("far", bricks.bar(1, 1, 1), new Vec3i(10, 0, 0), Rotation.IDENTITY);
		s.join("lower", "upper", Vec3i.ZERO, Direction.Z_PLUS, JointKind.FIXED);
		return load(s);
	}

	private EditorStructure load(Structure s) throws Exception
	{
		Path file = dir.resolve("structure.txt");
		StructureFile.save(s, file);
		return EditorStructure.load(file);
	}

	/** The parts as the page knows them: name to (mesh, matrix). */
	private static Set<String> keys(List<EditorStructure.PartView> parts)
	{
		return parts.stream().map(EditingTest::key).collect(Collectors.toSet());
	}

	private static String key(EditorStructure.PartView p)
	{
		return p.name() + "|" + p.mesh() + "|" + java.util.Arrays.toString(p.matrix()) + "|" + p.placed();
	}

	/** Applies a change to the parts before, as the page does: the removed names go, the added parts come. */
	private static Set<String> apply(List<EditorStructure.PartView> before, EditorStructure.Change c)
	{
		Set<String> removed = new HashSet<>(c.removed());
		Set<String> after = before.stream().filter(p -> !removed.contains(p.name())).map(EditingTest::key)
				.collect(Collectors.toSet());
		for (EditorStructure.PartView p : c.added())
		{
			assertTrue(after.add(key(p)), "added once: " + p.name());
		}
		return after;
	}

	private static void assertChangeIsExact(EditorStructure e, List<EditorStructure.PartView> before, EditorStructure.Change c)
	{
		assertEquals(keys(e.view().parts()), apply(before, c));
		for (EditorStructure.MeshView m : c.meshes())
		{
			assertNotNull(e.glb(m.id()), "a mesh in the answer can be fetched: " + m.id());
		}
		Set<String> known = new HashSet<>(e.meshIds());
		Set<String> inAnswer = c.meshes().stream().map(EditorStructure.MeshView::id).collect(Collectors.toSet());
		for (EditorStructure.PartView p : c.added())
		{
			assertTrue(known.contains(p.mesh()), p.name() + "'s mesh is known");
			assertTrue(inAnswer.contains(p.mesh()), p.name() + "'s mesh is in the answer, for a page that has just been reloaded");
		}
	}

	@Test
	void onlyPlacedPartsAreMarkedPlaced() throws Exception
	{
		EditorStructure e = small();
		Set<String> placed = e.view().parts().stream().filter(EditorStructure.PartView::placed)
				.map(EditorStructure.PartView::name).collect(Collectors.toSet());
		assertEquals(Set.of("lower", "upper", "far"), placed);
		assertTrue(e.view().parts().size() > 3, "the joint has its own parts");
		assertFalse(e.view().canUndo());
	}

	/**
	 * A bar added on the top face of "far" (a cube in cell (10, 0, 0), centred on (172, 12, 12) mm, top face at z = 24)
	 * stands up from cell (10, 0, 2): one cell of room for the joint's 8 mm, its length along +z.
	 */
	@Test
	void addPutsABarAgainstThePickedFacePointingOut() throws Exception
	{
		EditorStructure e = small();
		List<EditorStructure.PartView> before = e.view().parts();
		EditorStructure.Change c = e.add("far", new double[] {175, 9, 24}, new double[] {0, 0, -1}, 4);
		assertChangeIsExact(e, before, c);
		assertEquals(List.of(), c.removed());
		assertEquals(1, c.added().size());
		Placement p = e.structure().placement(c.added().get(0).name());
		assertEquals("Cube4x1x1", p.part().name());
		assertEquals(new Vec3i(10, 0, 2), p.cell());
		assertEquals(Direction.Z_PLUS, p.rotation().apply(Direction.X_PLUS), "the bar's length points out of the face");
		assertTrue(c.added().get(0).placed());
		assertEquals(List.of(), c.problems());
		assertTrue(c.canUndo());

		// on the end face of "lower" (its far end, x = 16 * 3 + 8 = 56 mm), the next bar continues along +x from cell 4
		EditorStructure.Change d = e.add("lower", new double[] {56, 14, 10}, new double[] {-1, 0, 0}, 2);
		Placement q = e.structure().placement(d.added().get(0).name());
		assertEquals(new Vec3i(4, 0, 0), q.cell());
		assertEquals(Direction.X_PLUS, q.rotation().apply(Direction.X_PLUS));
		assertFalse(q.name().equals(p.name()), "each new bar has its own name");
	}

	/** A bar added into a part that is there already is reported by the quick check. */
	@Test
	void anAddedBarThatOverlapsIsReported() throws Exception
	{
		EditorStructure e = small();
		// upper is the cube in cell (0, 0, 2), centred on (12, 12, 44) mm; a bar on its bottom face (z = 32) would start
		// in cell (0, 0, 0), which is lower's
		EditorStructure.Change c = e.add("upper", new double[] {12, 12, 32}, new double[] {0, 0, 1}, 1);
		assertTrue(c.problems().stream().anyMatch(s -> s.contains("overlap") && s.contains(c.added().get(0).name())),
				c.problems().toString());
	}

	/** A quarter turn about z keeps the part's first cell; its joints and their parts stay, and are checked. */
	@Test
	void turnTurnsAPartAboutItsFirstCell() throws Exception
	{
		EditorStructure e = small();
		List<EditorStructure.PartView> before = e.view().parts();
		int joints = e.structure().joints().size();
		EditorStructure.Change c = e.turn("lower", "Z");
		assertChangeIsExact(e, before, c);
		Placement p = e.structure().placement("lower");
		assertEquals(Vec3i.ZERO, p.cell());
		assertEquals(Direction.Y_PLUS, p.rotation().apply(Direction.X_PLUS));
		assertEquals(joints, e.structure().joints().size());
		assertEquals(List.of("lower"), c.removed());
		assertEquals(List.of("lower"), c.added().stream().map(EditorStructure.PartView::name).toList());
		assertEquals(List.of(), c.problems(), "the joint is at lower's first cell, which a turn about it keeps");

		// four quarter turns are back where it started
		e.turn("lower", "Z");
		e.turn("lower", "Z");
		e.turn("lower", "Z");
		assertEquals(keys(before), keys(e.view().parts()));
	}

	/** A turn that moves the cell a joint sits on breaks that joint, and the quick check says so. */
	@Test
	void turningAPartAwayFromItsJointIsReported() throws Exception
	{
		BasicBricks bricks = new BasicBricks(CSG, 1.0, EditorStructure.ANGULAR_RESOLUTION);
		Structure s = new Structure(1.0);
		s.place("lower", bricks.bar(3, 1, 1), Vec3i.ZERO, Rotation.IDENTITY);
		s.place("upper", bricks.bar(1, 1, 1), new Vec3i(2, 0, 2), Rotation.IDENTITY);
		s.join("lower", "upper", new Vec3i(2, 0, 0), Direction.Z_PLUS, JointKind.FIXED); // on lower's third cell
		EditorStructure e = load(s);
		assertEquals(List.of(), e.checkAll());
		EditorStructure.Change c = e.turn("lower", "Z"); // lower now lies along +y: nothing of it in cell (2, 0, 0)
		assertFalse(c.problems().isEmpty());
		assertTrue(c.problems().stream().anyMatch(p -> p.startsWith("joint 0: lower has no hole")), c.problems().toString());
		assertEquals(List.of(), e.undo().problems());
	}

	/** Removing a part takes its joints (and their parts) with it; the rest stays. */
	@Test
	void removeTakesThePartAndItsJoints() throws Exception
	{
		EditorStructure e = small();
		List<EditorStructure.PartView> before = e.view().parts();
		EditorStructure.Change c = e.remove("upper");
		assertChangeIsExact(e, before, c);
		assertEquals(List.of("lower", "far"), e.structure().placements().stream().map(Placement::name).toList());
		assertEquals(List.of(), e.structure().joints());
		assertTrue(c.removed().contains("upper"));
		assertTrue(c.removed().stream().anyMatch(n -> n.startsWith("joint 0: ")), "the joint's parts go: " + c.removed());
		assertEquals(2, e.view().parts().size(), "lower and far left, nothing else");
		assertEquals(List.of(), c.problems());
	}

	/** Undo goes back one click at a time, to exactly the parts before; with nothing to undo it says so. */
	@Test
	void undoGoesBackOneClickAtATime() throws Exception
	{
		EditorStructure e = small();
		Set<String> start = keys(e.view().parts());
		e.add("far", new double[] {172, 12, 24}, new double[] {0, 0, -1}, 2);
		Set<String> afterAdd = keys(e.view().parts());
		e.turn("lower", "Y");
		Set<String> afterTurn = keys(e.view().parts());
		e.remove("upper");

		List<EditorStructure.PartView> before = e.view().parts();
		EditorStructure.Change u = e.undo();
		assertChangeIsExact(e, before, u);
		assertEquals(afterTurn, keys(e.view().parts()));
		e.undo();
		assertEquals(afterAdd, keys(e.view().parts()));
		EditorStructure.Change last = e.undo();
		assertEquals(start, keys(e.view().parts()));
		assertFalse(last.canUndo());
		assertThrows(IllegalStateException.class, e::undo);
	}

	/** A click the editor cannot do changes nothing and says why. */
	@Test
	void badClicksChangeNothing() throws Exception
	{
		EditorStructure e = small();
		Set<String> start = keys(e.view().parts());
		assertThrows(IllegalArgumentException.class, () -> e.remove("nobody"));
		assertThrows(IllegalArgumentException.class, () -> e.remove("joint 0: clicker"), "a joint's own part is not removed by hand");
		assertThrows(IllegalArgumentException.class, () -> e.turn("lower", "W"));
		assertThrows(IllegalArgumentException.class, () -> e.add("far", new double[] {172, 12, 24}, new double[] {0, 0, 0}, 2),
				"no ray, no face");
		assertThrows(IllegalArgumentException.class, () -> e.add("far", new double[] {172, 12, 24}, new double[] {0, 0, -1}, 0));
		assertThrows(IllegalArgumentException.class, () -> e.add("far", new double[] {172, 12, 24}, new double[] {0, 0, -1}, 41));
		assertEquals(start, keys(e.view().parts()));
		assertFalse(e.view().canUndo());
	}

	/**
	 * On the printer stand: removing an upright takes its joints and the flat plates lying on it, and the quick check
	 * still finds nothing wrong; undo brings back the very same 624 parts.
	 */
	@Test
	void removingFromTheStandTakesThePlatesOnThePart() throws Exception
	{
		EditorStructure e = EditorStructure.load(EditorServer.DEFAULT_STRUCTURE);
		List<EditorStructure.PartView> before = e.view().parts();
		int plates = e.structure().plates().size();
		EditorStructure.Change c = e.remove("bar z000");
		assertChangeIsExact(e, before, c);
		assertTrue(e.structure().plates().size() < plates, "plates on the upright went with it");
		assertTrue(e.structure().plates().stream().allMatch(p -> p.tiles().stream().noneMatch(t -> t.part().equals("bar z000"))));
		assertTrue(e.structure().joints().stream().noneMatch(j -> j.a().equals("bar z000") || j.b().equals("bar z000")));
		assertEquals(List.of(), c.problems());
		e.undo();
		assertEquals(keys(before), keys(e.view().parts()));
		assertEquals(before.size(), e.view().parts().size());
	}

	/**
	 * The face is where the view ray enters the part, wherever the click landed. A click into the top hole of "far"
	 * (the cube in cell (10, 0, 0): x 160..184, y and z 0..24) hits the hole's wall, which faces sideways; looking down
	 * and a little along +y, the ray went in through the top face, and the bar stands on top.
	 */
	@Test
	void aClickIntoAHoleCountsAsTheFaceItWentInThrough() throws Exception
	{
		EditorStructure e = small();
		double[] wall = {172, 17.5, 20}; // on the top hole's wall (radius 5.5 round x = 172, y = 12), 4 mm down
		EditorStructure.Change c = e.add("far", wall, new double[] {0, 0.3, -0.95}, 2);
		Placement p = e.structure().placement(c.added().get(0).name());
		assertEquals(new Vec3i(10, 0, 2), p.cell());
		assertEquals(Direction.Z_PLUS, p.rotation().apply(Direction.X_PLUS));
		// a point on the front face, seen looking along +y and a little down
		EditorStructure.Change d = e.add("far", new double[] {172, 0, 12}, new double[] {0.1, 0.95, -0.3}, 2);
		Placement q = e.structure().placement(d.added().get(0).name());
		assertEquals(new Vec3i(10, -2, 0), q.cell());
		assertEquals(Direction.Y_MINUS, q.rotation().apply(Direction.X_PLUS));
	}

	/**
	 * A click near a face's edge, or on its chamfer, is the cell under it, not the one beside: a cell's 24 mm overlap its
	 * neighbours' by 8 mm. Clicks 1 mm in from each edge of "far"'s top face, on its chamfer, and near the far end of
	 * "lower" (x 0..56) all put the bar over the part's own cell.
	 */
	@Test
	void aClickNearAnEdgeIsTheCellUnderIt() throws Exception
	{
		EditorStructure e = small();
		double[][] nearEdges = {{161, 12, 24}, {183, 12, 24}, {172, 1, 24}, {172, 23, 24}, {160.3, 0.3, 23.7}};
		for (double[] at : nearEdges)
		{
			EditorStructure.Change c = e.add("far", at, new double[] {0, 0, -1}, 1);
			assertEquals(new Vec3i(10, 0, 2), e.structure().placement(c.added().get(0).name()).cell(), java.util.Arrays.toString(at));
			e.undo();
		}
		EditorStructure.Change c = e.add("lower", new double[] {55, 23, 24}, new double[] {0, 0, -1}, 1);
		assertEquals(new Vec3i(2, 0, 2), e.structure().placement(c.added().get(0).name()).cell());
		EditorStructure.Change d = e.add("lower", new double[] {1, 1, 24}, new double[] {0, 0, -1}, 1);
		assertEquals(new Vec3i(0, 0, 2), e.structure().placement(d.added().get(0).name()).cell());
		// the end face, near its corner: the end cell, two cells on
		EditorStructure.Change f = e.add("lower", new double[] {56, 23, 1}, new double[] {-1, 0, 0}, 1);
		assertEquals(new Vec3i(4, 0, 0), e.structure().placement(f.added().get(0).name()).cell());
	}

	/**
	 * Braces and feet stick out past their cells: adding against them was refused until run 30. Now the cell is found
	 * from the brace's own holes (AddingPartsTest): the bar starts two cells out from a cell of the brace that has a hole
	 * opening 12 mm above its centre, facing up at the viewer.
	 */
	@Test
	void aBarIsAddedAgainstABraceFromItsHoles() throws Exception
	{
		EditorStructure e = EditorStructure.load(EditorServer.DEFAULT_STRUCTURE);
		var brace = e.structure().placements().stream().filter(p -> p.part().name().startsWith("CrossBrick")).findFirst().orElseThrow();
		double[] middle = {0, 0, 0};
		EditorStructure.Change c = e.add(brace.name(), middle, new double[] {0, 0, -1}, 2);
		Placement bar = e.structure().placement(c.added().get(0).name());
		assertEquals(Direction.Z_PLUS, bar.rotation().apply(Direction.X_PLUS));
		Vec3i cell = bar.cell().minus(new Vec3i(0, 0, 2));
		assertTrue(brace.placed().points(e.structure().quarter()).stream().anyMatch(p -> p.kind() == org.abstractica.smartcubes.base.connection.Kind.HOLE
				&& p.direction() == Direction.Z_PLUS && p.x() == 16 * cell.x() + 12 && p.y() == 16 * cell.y() + 12 && p.z() == 16 * cell.z() + 24),
				"a hole of the brace opens up from cell " + cell);
	}

	@Test
	void theEntryFaceIsTheSlabEnteredLast()
	{
		double[] box = {0, 0, 0, 24, 56, 24};
		EditorStructure.Entry top = EditorStructure.entryFace(box, new double[] {12, 30, 20}, new double[] {0.2, 0.3, -0.9});
		assertEquals(Direction.Z_PLUS, top.face());
		assertEquals(24, top.point()[2], 1e-9);
		assertEquals(Direction.X_MINUS, EditorStructure.entryFace(box, new double[] {0, 30, 12}, new double[] {1, 0, 0}).face());
		assertEquals(Direction.Y_PLUS, EditorStructure.entryFace(box, new double[] {12, 56, 12}, new double[] {0, -2, 0.1}).face());
		assertThrows(IllegalArgumentException.class, () -> EditorStructure.entryFace(box, new double[] {1, 2, 3}, new double[] {0, 0, 0}));
		assertThrows(IllegalArgumentException.class, () -> EditorStructure.entryFace(box, new double[] {1, 2, 3}, new double[] {Double.NaN, 0, 1}));
	}

	/** The full check on demand: the small structure has nothing wrong; two bars put into each other are named. */
	@Test
	void checkAllReportsEveryProblem() throws Exception
	{
		EditorStructure e = small();
		assertEquals(List.of(), e.checkAll());
		e.add("upper", new double[] {12, 12, 32}, new double[] {0, 0, 1}, 1);
		assertFalse(e.checkAll().isEmpty());
	}

	/**
	 * The new bar's mesh is the catalogue part already in the structure, not a second copy of the same shape; and every
	 * answer names the meshes of all the parts it adds, so a page that has just been loaded again (it has only the
	 * meshes {@code view()} named) still gets a mesh it lacks: here a 5-long bar added, removed, the page reloaded, and
	 * the bar brought back by undo.
	 */
	@Test
	void everyAnswerNamesTheMeshesOfThePartsItAdds() throws Exception
	{
		EditorStructure e = small();
		int meshes = e.meshIds().size();
		EditorStructure.Change c = e.add("far", new double[] {172, 12, 24}, new double[] {0, 0, -1}, 3);
		assertEquals(meshes, e.meshIds().size(), "Cube3x1x1 is lower's shape already");
		assertEquals(List.of(c.added().get(0).mesh()), c.meshes().stream().map(EditorStructure.MeshView::id).toList());
		EditorStructure.Change d = e.add("far", new double[] {172, 0, 12}, new double[] {0, 1, 0}, 5);
		assertEquals(meshes + 1, e.meshIds().size(), "Cube5x1x1 is new");
		assertArrayEquals(e.glb(d.meshes().get(0).id()), e.glb(d.added().get(0).mesh()));
		String five = d.added().get(0).mesh();

		e.remove(d.added().get(0).name());
		Set<String> reloaded = e.view().meshes().stream().map(EditorStructure.MeshView::id).collect(Collectors.toSet());
		assertFalse(reloaded.contains(five), "a reloaded page is not sent the mesh of a part that is gone");
		EditorStructure.Change back = e.undo();
		assertTrue(back.meshes().stream().anyMatch(m -> m.id().equals(five)), "undo brings the bar back with its mesh: " + back.meshes());
		for (EditorStructure.PartView p : back.added())
		{
			assertTrue(reloaded.contains(p.mesh()) || back.meshes().stream().anyMatch(m -> m.id().equals(p.mesh())),
					"the page has or is sent the mesh of " + p.name());
		}
	}
}
