package org.abstractica.smartcubes.editor;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.abstractica.smartcubes.structure.Placement;
import org.abstractica.smartcubes.structure.Rotation;
import org.abstractica.smartcubes.structure.Vec3i;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Starting a structure from nothing, so the printer stand can be built from scratch: a file not there yet, or blank, is a
 * new structure with no parts; on it the first part goes in cell (0, 0, 0) with nothing picked; the first save writes the
 * file.
 */
class NewStructureTest
{
	@TempDir
	Path dir;

	@Test
	void aFileNotThereYetIsANewStructureSavedThereOnTheFirstSave() throws Exception
	{
		Path file = dir.resolve("stand.txt");
		EditorStructure e = EditorStructure.load(file);
		assertEquals(List.of(), e.view().parts());
		assertEquals("stand", e.view().name());
		assertFalse(Files.exists(file), "loading writes nothing");

		EditorStructure.Change c = e.add(null, null, null, 3, "bar");
		assertEquals(1, c.added().size());
		assertEquals(List.of(), c.problems());
		Placement p = e.structure().placements().get(0);
		assertEquals("bar 1", p.name());
		assertEquals("Cube3x1x1", p.part().name());
		assertEquals(Vec3i.ZERO, p.cell());
		assertEquals(Rotation.IDENTITY, p.rotation());

		// the next part goes against the first, as on any structure
		IllegalArgumentException noPick = assertThrows(IllegalArgumentException.class, () -> e.add(null, null, null, 3, "bar"));
		assertTrue(noPick.getMessage().contains("Pick a part"), noPick.getMessage());
		assertEquals(1, e.structure().placements().size());

		e.save();
		assertTrue(Files.isRegularFile(file));
		EditorStructure again = EditorStructure.load(file);
		assertEquals(1, again.structure().placements().size());
		assertEquals("Cube3x1x1", again.structure().placements().get(0).part().name());

		e.undo();
		assertEquals(List.of(), e.view().parts(), "undo takes the structure back to empty");
		assertFalse(e.view().canUndo());
	}

	@Test
	void aBlankFileIsANewStructureAndTheFirstPartMayBeABraceOrAFoot() throws Exception
	{
		Path file = dir.resolve("blank.txt");
		Files.writeString(file, "  \n\n");
		EditorStructure e = EditorStructure.load(file);
		assertEquals(List.of(), e.view().parts());
		e.add(null, null, null, 4, "brace");
		assertEquals("CrossBrick4x1x1", e.structure().placements().get(0).part().name());
		e.undo();
		e.add(null, null, null, 0, "foot");
		assertEquals("PrinterStand", e.structure().placements().get(0).part().name());
		assertEquals("foot 1", e.structure().placements().get(0).name());
		assertThrows(IllegalArgumentException.class, () -> EditorStructure.load(dir.resolve("blank.txt")).add(null, null, null, 41, "bar"),
				"the first bar's length is checked as any bar's");
	}

	@Test
	void aNewStructureNeedsItsFolder()
	{
		IOException x = assertThrows(IOException.class, () -> EditorStructure.load(dir.resolve("no-such-folder").resolve("s.txt")));
		assertTrue(x.getMessage().contains("no-such-folder"), x.getMessage());
	}

	@Test
	void aLinkThatLeadsNowhereIsRefused() throws Exception
	{
		Path link = dir.resolve("link.txt");
		Files.createSymbolicLink(link, dir.resolve("gone.txt"));
		IOException x = assertThrows(IOException.class, () -> EditorStructure.load(link));
		assertTrue(x.getMessage().contains("leads nowhere"), x.getMessage());
		assertTrue(Files.isSymbolicLink(link));
	}

	@Test
	void aFileThatCannotBeCheckedIsRefusedNotOpenedEmpty() throws Exception
	{
		// a folder that may not be searched: whether stand.txt is there cannot be told (POSIX permissions, not as root)
		Path locked = Files.createDirectory(dir.resolve("locked"));
		Path file = locked.resolve("stand.txt");
		Files.writeString(file, "");
		Files.setPosixFilePermissions(locked, java.nio.file.attribute.PosixFilePermissions.fromString("---------"));
		try
		{
			assertFalse(Files.exists(file) || Files.notExists(file), "the test needs a file whose existence cannot be told");
			assertThrows(IOException.class, () -> EditorStructure.load(file));
		}
		finally
		{
			Files.setPosixFilePermissions(locked, java.nio.file.attribute.PosixFilePermissions.fromString("rwx------"));
		}
	}

	@Test
	void theFirstPartOverHttp() throws Exception
	{
		EditorServer server = new EditorServer(EditorStructure.load(dir.resolve("new.txt"))).start(0);
		try
		{
			HttpResponse<String> r = HttpClient.newHttpClient().send(HttpRequest.newBuilder(URI.create("http://localhost:" + server.port() + "/api/add"))
					.POST(HttpRequest.BodyPublishers.ofString("{\"nextTo\":null,\"length\":2,\"part\":\"bar\"}"))
					.header("Content-Type", "application/json").build(), HttpResponse.BodyHandlers.ofString());
			assertEquals(200, r.statusCode(), r.body());
			JsonNode change = new ObjectMapper().readTree(r.body());
			assertEquals("bar 1", change.get("added").get(0).get("name").asText());
			assertEquals(1, change.get("meshes").size(), "the new bar's mesh comes with it");
		}
		finally
		{
			server.stop();
		}
	}
}
