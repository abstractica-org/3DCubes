package org.abstractica.smartcubes.editor;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.abstractica.javacsg.JavaCSGFactory;
import org.abstractica.smartcubes.base.bricks.BasicBricks;
import org.abstractica.smartcubes.base.connection.Direction;
import org.abstractica.smartcubes.structure.JointKind;
import org.abstractica.smartcubes.structure.Rotation;
import org.abstractica.smartcubes.structure.Structure;
import org.abstractica.smartcubes.structure.StructureFile;
import org.abstractica.smartcubes.structure.Vec3i;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** The clicks over HTTP, on the real server with a small structure: what the page sends and what it gets back. */
class ClickRoutesTest
{
	private static final HttpClient HTTP = HttpClient.newHttpClient();
	private static final ObjectMapper JSON = new ObjectMapper();

	@TempDir
	Path dir;
	private EditorServer server;

	@BeforeEach
	void start() throws Exception
	{
		BasicBricks bricks = new BasicBricks(JavaCSGFactory.createManifold(), 1.0, EditorStructure.ANGULAR_RESOLUTION);
		Structure s = new Structure(1.0);
		s.place("lower", bricks.bar(3, 1, 1), Vec3i.ZERO, Rotation.IDENTITY);
		s.place("upper", bricks.bar(1, 1, 1), new Vec3i(0, 0, 2), Rotation.IDENTITY);
		s.join("lower", "upper", Vec3i.ZERO, Direction.Z_PLUS, JointKind.FIXED);
		Path file = dir.resolve("two.txt");
		StructureFile.save(s, file);
		server = new EditorServer(EditorStructure.load(file)).start(0);
	}

	@AfterEach
	void stop()
	{
		server.stop();
	}

	private HttpResponse<byte[]> send(String method, String path, String body) throws Exception
	{
		HttpRequest.Builder b = HttpRequest.newBuilder(URI.create("http://localhost:" + server.port() + path));
		b = body == null ? b.method(method, HttpRequest.BodyPublishers.noBody())
				: b.method(method, HttpRequest.BodyPublishers.ofString(body)).header("Content-Type", "application/json");
		return HTTP.send(b.build(), HttpResponse.BodyHandlers.ofByteArray());
	}

	private JsonNode ok(String method, String path, String body) throws Exception
	{
		HttpResponse<byte[]> r = send(method, path, body);
		assertEquals(200, r.statusCode(), new String(r.body(), StandardCharsets.UTF_8));
		return JSON.readTree(r.body());
	}

	@Test
	void addTurnRemoveAndUndoAnswerWithWhatChanged() throws Exception
	{
		JsonNode start = ok("GET", "/api/structure", null);
		assertFalse(start.get("canUndo").asBoolean());
		int parts = start.get("parts").size();

		JsonNode add = ok("POST", "/api/add", "{\"nextTo\":\"upper\",\"point\":[12,12,56],\"ray\":[0,0,-1],\"length\":5}");
		assertEquals(0, add.get("removed").size());
		assertEquals(1, add.get("added").size());
		JsonNode bar = add.get("added").get(0);
		assertEquals("bar 1", bar.get("name").asText());
		assertTrue(bar.get("placed").asBoolean());
		assertEquals(16, bar.get("matrix").size());
		assertEquals(1, add.get("meshes").size(), "the one added bar's shape");
		String mesh = add.get("meshes").get(0).get("id").asText();
		assertEquals(mesh, bar.get("mesh").asText());
		HttpResponse<byte[]> glb = send("GET", "/api/mesh/" + URLEncoder.encode(mesh, StandardCharsets.UTF_8), null);
		assertEquals(200, glb.statusCode());
		assertEquals(0, add.get("problems").size());
		assertTrue(add.get("canUndo").asBoolean());
		assertEquals(parts + 1, ok("GET", "/api/structure", null).get("parts").size());

		JsonNode turn = ok("POST", "/api/turn", "{\"name\":\"bar 1\",\"axis\":\"X\"}");
		assertEquals("bar 1", turn.get("removed").get(0).asText());
		assertEquals("bar 1", turn.get("added").get(0).get("name").asText());

		JsonNode remove = ok("POST", "/api/remove", "{\"name\":\"lower\"}");
		assertTrue(remove.get("removed").size() > 1, "lower and its joint's parts");
		assertEquals(0, remove.get("added").size());

		ok("POST", "/api/undo", null);
		ok("POST", "/api/undo", null);
		JsonNode last = ok("POST", "/api/undo", null);
		assertFalse(last.get("canUndo").asBoolean());
		assertEquals(parts, ok("GET", "/api/structure", null).get("parts").size());

		HttpResponse<byte[]> nothing = send("POST", "/api/undo", null);
		assertEquals(409, nothing.statusCode());
		assertTrue(JSON.readTree(nothing.body()).get("error").asText().contains("Nothing to undo"));
	}

	@Test
	void aClickThatCannotBeDoneAnswers400AndChangesNothing() throws Exception
	{
		String before = new String(send("GET", "/api/structure", null).body(), StandardCharsets.UTF_8);
		for (String[] bad : new String[][] {
				{"/api/remove", "{\"name\":\"nobody\"}"},
				{"/api/remove", "{\"name\":\"joint 0: clicker\"}"},
				{"/api/turn", "{\"name\":\"lower\",\"axis\":\"Q\"}"},
				{"/api/add", "{\"nextTo\":\"upper\",\"point\":[12,12,56],\"ray\":[0,0,0],\"length\":2}"},
				{"/api/add", "{\"nextTo\":\"upper\",\"point\":[12,12,56],\"ray\":[0,0,-1],\"length\":0}"},
				{"/api/add", "{\"nextTo\":\"upper\",\"ray\":[0,0,-1],\"length\":2}"},
				{"/api/add", "{\"nextTo\":\"upper\",\"point\":[12,12,56],\"ray\":[0,0,-1],\"length\":2.7}"},
				{"/api/add", "not json"},
				{"/api/remove", "null"}})
		{
			HttpResponse<byte[]> r = send("POST", bad[0], bad[1]);
			assertEquals(400, r.statusCode(), bad[0] + " " + bad[1] + ": " + new String(r.body(), StandardCharsets.UTF_8));
			assertTrue(JSON.readTree(r.body()).hasNonNull("error"), bad[1]);
		}
		assertEquals(before, new String(send("GET", "/api/structure", null).body(), StandardCharsets.UTF_8));
	}

	/**
	 * The add request's part: a foot on top of upper (its top face at z = 56; a foot's length is not used, so 2.5 is fine) stands in cell (0, 0, 4), joins FIXED to
	 * upper; a bar from below against the foot's hole at (44, 12, 64) starts in cell (2, 0, 2); no part is a bar.
	 */
	@Test
	void addTakesAPartAndAddsAgainstAFoot() throws Exception
	{
		JsonNode foot = ok("POST", "/api/add", "{\"nextTo\":\"upper\",\"point\":[12,12,56],\"ray\":[0,0,-1],\"length\":2.5,\"part\":\"foot\"}");
		assertEquals("foot 1", foot.get("added").get(0).get("name").asText());
		assertEquals("PrinterStand", foot.get("meshes").get(0).get("part").asText());
		assertEquals(new Vec3i(0, 0, 4), server.structure().structure().placement("foot 1").cell());
		JsonNode join = ok("POST", "/api/join", "{\"a\":\"upper\",\"b\":\"foot 1\",\"kind\":\"FIXED\"}");
		assertEquals(0, join.get("problems").size(), join.get("problems").toString());

		JsonNode bar = ok("POST", "/api/add", "{\"nextTo\":\"foot 1\",\"point\":[40,10,64],\"ray\":[0,0,1],\"length\":1,\"part\":\"bar\"}");
		assertEquals("bar 1", bar.get("added").get(0).get("name").asText());
		assertEquals(new Vec3i(2, 0, 2), server.structure().structure().placement("bar 1").cell());

		JsonNode brace = ok("POST", "/api/add", "{\"nextTo\":\"lower\",\"point\":[40,12,24],\"ray\":[0,0,-1],\"length\":2,\"part\":\"brace\"}");
		assertEquals("brace 1", brace.get("added").get(0).get("name").asText());
		assertEquals("CrossBrick2x1x1", server.structure().structure().placement("brace 1").part().name());

		JsonNode plain = ok("POST", "/api/add", "{\"nextTo\":\"lower\",\"point\":[56,12,12],\"ray\":[-1,0,0],\"length\":2}");
		assertEquals("Cube2x1x1", server.structure().structure().placement(plain.get("added").get(0).get("name").asText()).part().name());
	}

	/** An unknown part, a brace too short or not a whole number of cells, or a click on a foot facing away from its holes: 400, and nothing changed. */
	@Test
	void anAddThatCannotBeDoneAnswers400() throws Exception
	{
		ok("POST", "/api/add", "{\"nextTo\":\"upper\",\"point\":[12,12,56],\"ray\":[0,0,-1],\"part\":\"foot\"}");
		String before = new String(send("GET", "/api/structure", null).body(), StandardCharsets.UTF_8);
		for (String bad : new String[] {
				"{\"nextTo\":\"upper\",\"point\":[12,12,32],\"ray\":[0,0,1],\"length\":2,\"part\":\"wheel\"}",
				"{\"nextTo\":\"lower\",\"point\":[40,12,24],\"ray\":[0,0,-1],\"length\":1,\"part\":\"brace\"}",
				"{\"nextTo\":\"lower\",\"point\":[40,12,24],\"ray\":[0,0,-1],\"length\":2.5,\"part\":\"brace\"}",
				"{\"nextTo\":\"foot 1\",\"point\":[30,30,80],\"ray\":[0,0,-1],\"length\":2,\"part\":\"bar\"}",
				"{\"nextTo\":\"foot 1\",\"point\":[30,30,80],\"ray\":[0,0,-1],\"length\":2,\"part\":7}"})
		{
			HttpResponse<byte[]> r = send("POST", "/api/add", bad);
			assertEquals(400, r.statusCode(), bad + ": " + new String(r.body(), StandardCharsets.UTF_8));
			assertTrue(JSON.readTree(r.body()).hasNonNull("error"), bad);
		}
		assertEquals(before, new String(send("GET", "/api/structure", null).body(), StandardCharsets.UTF_8));
	}

	/** An unknown part is named as unknown, whatever its length (run 30's review: a fractional length got the length message). */
	@Test
	void anUnknownPartWithAFractionalLengthIsCalledUnknown() throws Exception
	{
		HttpResponse<byte[]> r = send("POST", "/api/add", "{\"nextTo\":\"upper\",\"point\":[12,12,32],\"ray\":[0,0,1],\"length\":2.5,\"part\":\"wheel\"}");
		assertEquals(400, r.statusCode());
		String error = JSON.readTree(r.body()).get("error").asText();
		assertTrue(error.contains("bar, brace or foot, not wheel"), error);
	}

	@Test
	void theFullCheckListsProblems() throws Exception
	{
		assertEquals(0, ok("GET", "/api/check", null).get("problems").size());
		ok("POST", "/api/add", "{\"nextTo\":\"upper\",\"point\":[12,12,32],\"ray\":[0,0,1],\"length\":1}"); // into lower
		JsonNode check = ok("GET", "/api/check", null);
		assertTrue(check.get("problems").size() > 0);
		assertTrue(check.get("problems").get(0).asText().contains("overlap"), check.toString());
	}

	@Test
	void joinUnjoinSaveAndThePartsList() throws Exception
	{
		ok("POST", "/api/add", "{\"nextTo\":\"upper\",\"point\":[12,12,56],\"ray\":[0,0,-1],\"length\":2}");
		JsonNode join = ok("POST", "/api/join", "{\"a\":\"upper\",\"b\":\"bar 1\",\"kind\":\"ROTATING_PLAIN\",\"pointA\":[12,12,24],\"pointB\":null}");
		assertEquals(0, join.get("removed").size());
		assertTrue(join.get("added").size() > 1, "the joint's clicker and plates");
		String jointPart = join.get("added").get(0).get("name").asText();
		assertTrue(jointPart.startsWith("joint 1: "), jointPart);
		assertEquals(0, join.get("problems").size(), join.toString());

		JsonNode parts = ok("GET", "/api/parts", null);
		assertTrue(parts.get("text").asText().contains("Cube2x1x1"), parts.toString());
		assertTrue(parts.get("rows").size() > 2);

		JsonNode saved = ok("POST", "/api/save", null);
		Path file = Path.of(saved.get("saved").asText());
		assertTrue(java.nio.file.Files.readString(file).contains("ROTATING_PLAIN"));

		JsonNode unjoin = ok("POST", "/api/unjoin", "{\"name\":\"" + jointPart + "\"}");
		assertEquals(join.get("added").size(), unjoin.get("removed").size());

		for (String[] bad : new String[][] {
				{"/api/join", "{\"a\":\"upper\",\"b\":\"bar 1\",\"kind\":\"WELDED\"}"},
				{"/api/join", "{\"a\":\"upper\",\"b\":\"lower\",\"kind\":\"FIXED\"}"},
				{"/api/join", "null"},
				{"/api/unjoin", "{\"name\":\"lower\"}"}})
		{
			HttpResponse<byte[]> r = send("POST", bad[0], bad[1]);
			assertEquals(400, r.statusCode(), bad[1] + ": " + new String(r.body(), StandardCharsets.UTF_8));
		}
	}

	@Test
	void stiffenChoosePlatesRemoveAPlateAndPrint() throws Exception
	{
		JsonNode stiffen = ok("POST", "/api/stiffen", "{\"name\":\"joint 0: double clicker\"}");
		assertTrue(stiffen.get("added").size() > 0);
		assertTrue(stiffen.get("added").get(0).get("name").asText().startsWith("joint 0: "), stiffen.toString());
		ok("POST", "/api/undo", null);

		JsonNode plates = ok("POST", "/api/plates", null);
		assertTrue(plates.get("added").asInt() > 0, plates.toString());
		assertEquals(0, plates.get("leftOut").asInt());
		assertEquals(0, plates.get("bare").size(), plates.toString());
		JsonNode change = plates.get("change");
		assertTrue(change.get("canUndo").asBoolean());
		assertEquals(0, change.get("problems").size(), change.toString());
		String platePart = null;
		for (JsonNode p : change.get("added"))
		{
			if (p.get("name").asText().startsWith("plate 0: "))
			{
				platePart = p.get("name").asText();
			}
		}
		assertTrue(platePart != null, change.toString());

		JsonNode unplate = ok("POST", "/api/unplate", "{\"name\":\"" + platePart + "\"}");
		assertTrue(unplate.get("removed").size() > 0);

		Path folder = dir.resolve("print");
		JsonNode print = ok("POST", "/api/print", "{\"folder\":\"" + folder.toString().replace("\\", "\\\\") + "\"}");
		assertEquals(folder.toAbsolutePath().normalize().toString(), print.get("folder").asText());
		assertEquals(print.get("files").size(), print.get("stls").asInt());
		assertEquals(0, print.get("oldFilesRemoved").size(), "a first print removes nothing");
		assertFalse(print.has("removed"), "the page reads an answer with \"removed\" as an edit");
		for (JsonNode f : print.get("files"))
		{
			assertTrue(java.nio.file.Files.isRegularFile(folder.resolve(f.asText())), f.asText());
		}
		assertTrue(java.nio.file.Files.isRegularFile(folder.resolve("parts.txt")));

		for (String[] bad : new String[][] {
				{"/api/print", "{\"folder\":\"" + dir.resolve("FinalParts") + "\"}"},
				{"/api/stiffen", "{\"name\":\"lower\"}"},
				{"/api/unplate", "{\"name\":\"joint 0: double clicker\"}"},
				{"/api/unplate", "null"}})
		{
			HttpResponse<byte[]> r = send("POST", bad[0], bad[1]);
			assertEquals(400, r.statusCode(), bad[1] + ": " + new String(r.body(), StandardCharsets.UTF_8));
			assertTrue(JSON.readTree(r.body()).hasNonNull("error"), bad[1]);
		}
		assertFalse(java.nio.file.Files.exists(dir.resolve("FinalParts")));
	}

	@Test
	void anotherSitesPageCannotClickOrWriteFiles() throws Exception
	{
		Path folder = dir.resolve("from-elsewhere");
		String body = "{\"folder\":\"" + folder + "\"}";
		for (String origin : new String[] {"http://evil.example", "http://localhost:1", "null"})
		{
			HttpRequest r = HttpRequest.newBuilder(URI.create("http://localhost:" + server.port() + "/api/print"))
					.header("Origin", origin).header("Content-Type", "text/plain")
					.POST(HttpRequest.BodyPublishers.ofString(body)).build();
			HttpResponse<String> answer = HTTP.send(r, HttpResponse.BodyHandlers.ofString());
			assertEquals(403, answer.statusCode(), origin + ": " + answer.body());
		}
		assertFalse(java.nio.file.Files.exists(folder));
		// the editor's own page names its own origin, and is let through
		HttpRequest own = HttpRequest.newBuilder(URI.create("http://localhost:" + server.port() + "/api/undo"))
				.header("Origin", "http://localhost:" + server.port()).POST(HttpRequest.BodyPublishers.noBody()).build();
		assertEquals(409, HTTP.send(own, HttpResponse.BodyHandlers.ofString()).statusCode());

		for (String local : new String[] {"localhost", "localhost:7070", "127.0.0.1:80", "[::1]:7070"})
		{
			assertTrue(EditorServer.isLocal(local), local);
		}
		for (String other : new String[] {"evil.example", "localhost.evil.example:7070", "127.0.0.1.evil.example", "", "[::2]:7070"})
		{
			assertFalse(EditorServer.isLocal(other), other);
		}
		assertFalse(EditorServer.isLocal(null));
	}

	/**
	 * The Host check over the wire (a page from another site that rebinds its own name to this machine sends its own name
	 * as Host). Java's HttpClient will not set Host, so the request is written on a plain socket.
	 */
	@Test
	void aRequestNamingAnotherHostIsRefusedOverHttp() throws Exception
	{
		assertEquals(403, statusWithHost("evil.example:" + server.port()));
		assertEquals(409, statusWithHost("localhost:" + server.port())); // nothing to undo: let through
		assertEquals(409, statusWithHost("127.0.0.1:" + server.port()));
		assertEquals(403, statusWithHost("localhost.evil.example:" + server.port()));
	}

	private int statusWithHost(String host) throws Exception
	{
		try (java.net.Socket socket = new java.net.Socket("localhost", server.port()))
		{
			socket.getOutputStream().write(("POST /api/undo HTTP/1.1\r\nHost: " + host
					+ "\r\nContent-Length: 0\r\nConnection: close\r\n\r\n").getBytes(StandardCharsets.US_ASCII));
			String statusLine = new java.io.BufferedReader(new java.io.InputStreamReader(socket.getInputStream(), StandardCharsets.US_ASCII)).readLine();
			return Integer.parseInt(statusLine.split(" ")[1]);
		}
	}
}
