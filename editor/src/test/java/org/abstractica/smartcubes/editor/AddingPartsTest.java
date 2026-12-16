package org.abstractica.smartcubes.editor;

import org.abstractica.javacsg.JavaCSG;
import org.abstractica.javacsg.JavaCSGFactory;
import org.abstractica.smartcubes.base.bricks.BasicBricks;
import org.abstractica.smartcubes.base.connection.ConnectionPoint;
import org.abstractica.smartcubes.base.connection.Direction;
import org.abstractica.smartcubes.base.connection.Kind;
import org.abstractica.smartcubes.structure.Placement;
import org.abstractica.smartcubes.structure.Rotation;
import org.abstractica.smartcubes.structure.Structure;
import org.abstractica.smartcubes.structure.StructureFile;
import org.abstractica.smartcubes.structure.Vec3i;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Path;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Adding a chosen part (a bar, a brace, a foot) against a picked part, and adding against a brace or a foot: the new part's
 * first cell two cells out from the clicked cell, a brace or a foot turned so a hole of its first cell looks back at the
 * clicked part; against a brace or a foot, the clicked cell and the way out found from that part's own holes.
 */
class AddingPartsTest
{
	private static final JavaCSG CSG = JavaCSGFactory.createManifold();
	private static final double[] DOWN = {0, 0, -1}, UP = {0, 0, 1};

	@TempDir
	Path dir;

	/**
	 * An upright bar "upright", three cells from cell (0, 0, 0) up along +z: its top face at z = 16 · 2 + 24 = 56 mm, its
	 * top cell (0, 0, 2) centred on (12, 12, 44).
	 */
	private EditorStructure upright() throws Exception
	{
		Structure s = new Structure(1.0);
		s.place("upright", new BasicBricks(CSG, 1.0, EditorStructure.ANGULAR_RESOLUTION).bar(3, 1, 1), Vec3i.ZERO, turnTo(Direction.Z_PLUS));
		Path file = dir.resolve("upright.txt");
		StructureFile.save(s, file);
		return EditorStructure.load(file);
	}

	private static Rotation turnTo(Direction d)
	{
		return Rotation.all().stream().filter(r -> r.apply(Direction.X_PLUS) == d).findFirst().orElseThrow();
	}

	private static boolean hasHole(EditorStructure e, String name, double x, double y, double z, Direction facing)
	{
		for (ConnectionPoint p : e.structure().placement(name).placed().points(e.structure().quarter()))
		{
			if (p.kind() == Kind.HOLE && p.direction() == facing && Math.abs(p.x() - x) < 1e-6 && Math.abs(p.y() - y) < 1e-6
					&& Math.abs(p.z() - z) < 1e-6)
			{
				return true;
			}
		}
		return false;
	}

	/** The one placed part a change added. */
	private static Placement added(EditorStructure e, EditorStructure.Change c)
	{
		List<EditorStructure.PartView> placed = c.added().stream().filter(EditorStructure.PartView::placed).toList();
		assertEquals(1, placed.size(), c.added().toString());
		return e.structure().placement(placed.get(0).name());
	}

	/**
	 * A foot clicked onto the top of the upright stands in cell (0, 0, 4) (one cell of room for the joint), unturned: its
	 * hole at (12, 12, 0) of its own looks down at the upright, at (12, 12, 64). Joined FIXED to the upright as the
	 * printer stand's feet are, the quick check and the full check find nothing wrong.
	 */
	@Test
	void aFootOnTopOfAnUprightLooksBackAtItAndJoinsFixed() throws Exception
	{
		EditorStructure e = upright();
		EditorStructure.Change c = e.add("upright", new double[] {12, 12, 56}, DOWN, 3, "foot");
		Placement foot = added(e, c);
		assertEquals("foot 1", foot.name());
		assertEquals("PrinterStand", foot.part().name());
		assertEquals(new Vec3i(0, 0, 4), foot.cell());
		assertEquals(Rotation.IDENTITY, foot.rotation(), "the first of the rotations whose first cell has a hole looking down");
		assertTrue(hasHole(e, foot.name(), 12, 12, 64, Direction.Z_MINUS), "a hole looks back at the upright");
		assertEquals(List.of(), c.problems());
		assertTrue(e.structure().joints().isEmpty(), "not joined");

		EditorStructure.Change j = e.join("upright", foot.name(), "FIXED", null, null);
		assertEquals(1, e.structure().joints().size());
		assertEquals(new Vec3i(0, 0, 2), e.structure().joints().get(0).cell());
		assertEquals(Direction.Z_PLUS, e.structure().joints().get(0).toward());
		assertEquals(List.of(), j.problems());
		assertEquals(List.of(), e.checkAll());
	}

	/** A foot against the upright's side (+x) is turned so its bottom looks back along -x, a hole on its first cell's face there. */
	@Test
	void aFootAgainstASideIsTurnedToLookBack() throws Exception
	{
		EditorStructure e = upright();
		Placement foot = added(e, e.add("upright", new double[] {24, 12, 28}, new double[] {-1, 0, 0}, 0, "foot"));
		assertEquals(new Vec3i(2, 0, 1), foot.cell());
		assertEquals(Direction.X_MINUS, foot.rotation().apply(Direction.Z_MINUS));
		assertTrue(hasHole(e, foot.name(), 32, 12, 28, Direction.X_MINUS), "on the face of cell (2, 0, 1) toward the upright");
		e.join("upright", foot.name(), "FIXED", null, null);
		assertEquals(List.of(), e.checkAll());
	}

	/** A brace on the top of the upright lies flat from cell (0, 0, 4), the bottom opening of its first hole on the upright's. */
	@Test
	void aBraceOnTopLiesFlatWithItsFirstHoleOverTheUpright() throws Exception
	{
		EditorStructure e = upright();
		EditorStructure.Change c = e.add("upright", new double[] {10, 13, 56}, DOWN, 4, "brace");
		Placement brace = added(e, c);
		assertEquals("brace 1", brace.name());
		assertEquals("CrossBrick4x1x1", brace.part().name());
		assertEquals(new Vec3i(0, 0, 4), brace.cell());
		assertEquals(Rotation.IDENTITY, brace.rotation());
		assertTrue(hasHole(e, brace.name(), 12, 12, 64, Direction.Z_MINUS));
		assertEquals(List.of(), c.problems());
		e.join("upright", brace.name(), "FIXED", null, null);
		assertEquals(List.of(), e.checkAll());
		// a second brace is brace 2; a brace is 2 to 12 cells long, as printed
		assertEquals("brace 2", added(e, e.add("upright", new double[] {24, 12, 12}, new double[] {-1, 0, 0}, 2, "brace")).name());
		// against the -x side: unturned, a brace's only holes facing +x are on its far end, not its first cell, so it is
		// turned; its first cell (-2, 0, 1) is centred on x = -20, the hole on its face toward the upright at x = -8
		Placement west = added(e, e.add("upright", new double[] {0, 12, 28}, new double[] {1, 0, 0}, 3, "brace"));
		assertEquals(new Vec3i(-2, 0, 1), west.cell());
		assertFalse(west.rotation().equals(Rotation.IDENTITY));
		assertTrue(hasHole(e, west.name(), -8, 12, 28, Direction.X_PLUS), "a hole of the first cell looks back at the upright");
		for (int length : new int[] {1, 13})
		{
			IllegalArgumentException x = assertThrows(IllegalArgumentException.class,
					() -> e.add("upright", new double[] {12, 12, 56}, DOWN, length, "brace"));
			assertTrue(x.getMessage().contains("2 to 12"), x.getMessage());
		}
	}

	/**
	 * A bar added from below against the foot on the upright: the foot's holes all open at z = 64 facing -z, at (12, 12),
	 * (44, 12), (12, 44) and (44, 44); a click at (40, 10, 64) is nearest (44, 12), whose cell is (2, 0, 4) (the hole 12 mm
	 * below its centre). The bar starts two cells below, at (2, 0, 2), and runs down.
	 */
	@Test
	void aBarAgainstAFootStartsBelowTheHoleNearestTheClick() throws Exception
	{
		EditorStructure e = upright();
		Placement foot = added(e, e.add("upright", new double[] {12, 12, 56}, DOWN, 3, "foot"));
		EditorStructure.Change c = e.add(foot.name(), new double[] {40, 10, 64}, UP, 1, "bar");
		Placement bar = added(e, c);
		assertEquals("bar 1", bar.name());
		assertEquals("Cube1x1x1", bar.part().name());
		assertEquals(new Vec3i(2, 0, 2), bar.cell());
		assertEquals(Direction.Z_MINUS, bar.rotation().apply(Direction.X_PLUS));
		assertEquals(List.of(), c.problems());
		e.join(foot.name(), bar.name(), "FIXED", null, null);
		assertEquals(List.of(), e.checkAll());
	}

	/**
	 * Against a brace CrossBrick4x1x1 in cell (0, 0, 4), unturned: its vertical holes open on top at (12 + 16 i, 12 + 16 i,
	 * 88), so a click from above near (60, 60) is its last cell (3, 3, 4), and the bar goes up from (3, 3, 6). Its far end's
	 * right face is at x = 24 + 3 · 16 = 72, a hole there at (72, 60, 76) facing +x: a click on that face starts a bar at
	 * (5, 3, 4) along +x.
	 */
	@Test
	void aBarAgainstABraceStartsOutFromTheHoleNearestTheClick() throws Exception
	{
		EditorStructure e = upright();
		Placement brace = added(e, e.add("upright", new double[] {12, 12, 56}, DOWN, 4, "brace"));
		assertTrue(hasHole(e, brace.name(), 60, 60, 88, Direction.Z_PLUS));
		assertTrue(hasHole(e, brace.name(), 72, 60, 76, Direction.X_PLUS));
		Placement up = added(e, e.add(brace.name(), new double[] {58, 61, 88}, DOWN, 2, null));
		assertEquals(new Vec3i(3, 3, 6), up.cell());
		assertEquals(Direction.Z_PLUS, up.rotation().apply(Direction.X_PLUS));
		assertEquals("Cube2x1x1", up.part().name());
		Placement side = added(e, e.add(brace.name(), new double[] {72, 63, 73}, new double[] {-1, 0.1, -0.2}, 1, "bar"));
		assertEquals(new Vec3i(5, 3, 4), side.cell());
		assertEquals(Direction.X_PLUS, side.rotation().apply(Direction.X_PLUS));
		// and a foot against a brace, on the brace's top over its first cell
		Placement foot = added(e, e.add(brace.name(), new double[] {12, 12, 88}, DOWN, 0, "foot"));
		assertEquals(new Vec3i(0, 0, 6), foot.cell());
		assertTrue(hasHole(e, foot.name(), 12, 12, 96, Direction.Z_MINUS));
	}

	/** A foot's holes all face down: a click on it from above faces away from every one, and is refused; nothing changes. */
	@Test
	void aClickFacingAwayFromEveryHoleIsRefused() throws Exception
	{
		EditorStructure e = upright();
		Placement foot = added(e, e.add("upright", new double[] {12, 12, 56}, DOWN, 3, "foot"));
		List<EditorStructure.PartView> before = e.view().parts();
		IllegalArgumentException x = assertThrows(IllegalArgumentException.class,
				() -> e.add(foot.name(), new double[] {30, 30, 80}, DOWN, 2, "bar"));
		assertTrue(x.getMessage().contains("hole"), x.getMessage());
		assertEquals(before, e.view().parts());
		// from the side too: no hole faces +x or -x
		assertThrows(IllegalArgumentException.class, () -> e.add(foot.name(), new double[] {56, 30, 72}, new double[] {-1, 0, 0}, 2, "bar"));
		assertThrows(IllegalArgumentException.class, () -> e.add(foot.name(), new double[] {30, 30, 64}, null, 2, "bar"));
	}

	/** No part named is a bar, exactly as before; a part the editor does not add is refused. */
	@Test
	void noPartIsABarAndAnUnknownPartIsRefused() throws Exception
	{
		EditorStructure e = upright();
		Placement a = added(e, e.add("upright", new double[] {12, 12, 56}, DOWN, 3, null));
		e.undo();
		Placement b = added(e, e.add("upright", new double[] {12, 12, 56}, DOWN, 3));
		e.undo();
		Placement c = added(e, e.add("upright", new double[] {12, 12, 56}, DOWN, 3, "bar"));
		for (Placement p : List.of(a, b, c))
		{
			assertEquals("bar 1", p.name());
			assertEquals("Cube3x1x1", p.part().name());
			assertEquals(new Vec3i(0, 0, 4), p.cell());
			assertEquals(turnTo(Direction.Z_PLUS), p.rotation());
		}
		List<EditorStructure.PartView> before = e.view().parts();
		for (String part : new String[] {"wheel", "Bar", "", "CrossBrick4x1x1"})
		{
			IllegalArgumentException x = assertThrows(IllegalArgumentException.class,
					() -> e.add("upright", new double[] {12, 12, 56}, DOWN, 3, part));
			assertTrue(x.getMessage().contains("bar, brace or foot"), x.getMessage());
		}
		assertEquals(before, e.view().parts());
		assertFalse(e.structure().placements().stream().anyMatch(p -> p.name().startsWith("foot")));
	}
}
