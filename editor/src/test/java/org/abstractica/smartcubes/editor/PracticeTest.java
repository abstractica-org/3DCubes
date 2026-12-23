package org.abstractica.smartcubes.editor;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** The tutorial's practice structure, over HTTP: beside the user's own, which nothing done meanwhile touches. */
class PracticeTest
{
	private static final HttpClient HTTP = HttpClient.newHttpClient();
	private static final ObjectMapper JSON = new ObjectMapper();
	private static final String FIRST_BAR = "{\"nextTo\":null,\"length\":5,\"part\":\"bar\"}";

	@TempDir
	Path dir;
	private Path file;
	private EditorServer server;

	@BeforeEach
	void start() throws Exception
	{
		file = dir.resolve("mine.txt");
		server = new EditorServer(EditorStructure.load(file)).start(0);
		assertEquals(200, post("/api/add", "{\"nextTo\":null,\"length\":3,\"part\":\"bar\"}", "0").statusCode());
	}

	@AfterEach
	void stop()
	{
		server.stop();
	}

	private HttpResponse<String> send(String method, String path, String body, String practice) throws Exception
	{
		HttpRequest.Builder b = HttpRequest.newBuilder(URI.create("http://localhost:" + server.port() + path))
				.method(method, HttpRequest.BodyPublishers.ofString(body == null ? "" : body));
		if (practice != null)
		{
			b.header("X-Practice", practice);
		}
		return HTTP.send(b.build(), HttpResponse.BodyHandlers.ofString());
	}

	private HttpResponse<String> post(String path, String body, String practice) throws Exception
	{
		return send("POST", path, body, practice);
	}

	private JsonNode shown() throws Exception
	{
		return JSON.readTree(send("GET", "/api/structure", null, null).body());
	}

	@Test
	void theOwnStructureIsPutAsideAndComesBackAsItWas() throws Exception
	{
		JsonNode before = shown();
		assertEquals(200, post("/api/practice/start", null, null).statusCode());
		assertEquals(0, shown().get("parts").size(), "an empty structure to practise on");
		assertFalse(shown().get("canUndo").asBoolean());
		JsonNode added = JSON.readTree(post("/api/add", FIRST_BAR, "1").body());
		assertEquals("Cube5x1x1", added.get("added").get(0).get("mesh").asText());
		assertEquals(200, send("GET", "/api/mesh/Cube5x1x1", null, null).statusCode(), "its shape is served");
		assertEquals(200, post("/api/remove", "{\"name\":\"bar 1\"}", "1").statusCode());

		assertEquals(200, post("/api/practice/end", null, null).statusCode());
		assertEquals(before, shown(), "the user's own, its undo too");
		assertEquals(200, post("/api/practice/end", null, null).statusCode(), "ending twice (each page load does) changes nothing");
		assertEquals(before, shown());

		post("/api/practice/start", null, null);
		assertEquals(0, shown().get("parts").size(), "each start is a new one");
	}

	@Test
	void aPracticeStructureIsNeitherSavedNorPrinted() throws Exception
	{
		post("/api/practice/start", null, null);
		post("/api/add", FIRST_BAR, "1");
		HttpResponse<String> save = post("/api/save", null, "1");
		assertEquals(400, save.statusCode());
		assertTrue(save.body().contains("practice structure is not saved"), save.body());
		String folder = JSON.writeValueAsString(java.util.Map.of("folder", dir.resolve("print").toString()));
		for (String body : new String[] {null, folder})
		{
			HttpResponse<String> print = post("/api/print", body, "1");
			assertEquals(400, print.statusCode());
			assertTrue(print.body().contains("practice structure is not printed"), print.body());
		}
		try (Stream<Path> files = Files.list(dir))
		{
			assertEquals(0, files.count(), "nothing was written");
		}
		post("/api/practice/end", null, null);
		assertEquals(200, post("/api/save", null, "0").statusCode());
		assertTrue(Files.readString(file).contains("Cube3x1x1"), "the user's own can be saved again");
	}

	/** A page left open while another tab starts or ends the tutorial changes neither structure. */
	@Test
	void aPageOutOfStepIsRefused() throws Exception
	{
		JsonNode own = shown();
		assertEquals(409, post("/api/remove", "{\"name\":\"bar 1\"}", "1").statusCode(), "it shows a practice structure that is gone");
		assertEquals(own, shown());
		post("/api/practice/start", null, null);
		HttpResponse<String> r = post("/api/add", FIRST_BAR, "0");
		assertEquals(409, r.statusCode(), "it shows the user's own, put aside");
		assertTrue(r.body().contains("load this page again"), r.body());
		assertEquals(409, send("GET", "/api/structure", null, "0").statusCode(), "nor is it sent the practice parts as its own");
		assertEquals(0, shown().get("parts").size());
	}
}
