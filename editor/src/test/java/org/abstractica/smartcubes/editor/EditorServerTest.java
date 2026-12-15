package org.abstractica.smartcubes.editor;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.abstractica.javacsg.JavaCSG;
import org.abstractica.javacsg.JavaCSGFactory;
import org.abstractica.smartcubes.structure.JointRecipes;
import org.abstractica.smartcubes.structure.Structure;
import org.abstractica.smartcubes.structure.StructureFile;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.util.HashSet;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** The real server on a free port with the printer stand, asked over HTTP. */
class EditorServerTest
{
	private static EditorServer server;
	private static final HttpClient HTTP = HttpClient.newHttpClient();
	private static final ObjectMapper JSON = new ObjectMapper();

	@BeforeAll
	static void start() throws Exception
	{
		server = new EditorServer(EditorStructure.load(EditorServer.DEFAULT_STRUCTURE)).start(0);
	}

	@AfterAll
	static void stop()
	{
		server.stop();
	}

	private static HttpResponse<byte[]> get(String path) throws Exception
	{
		return HTTP.send(HttpRequest.newBuilder(URI.create("http://localhost:" + server.port() + path)).build(),
				HttpResponse.BodyHandlers.ofByteArray());
	}

	private static String text(HttpResponse<byte[]> r)
	{
		return new String(r.body(), StandardCharsets.UTF_8);
	}

	/** Every part the parts library lists for the stand, each with a mesh the answer names and a 4 by 4 matrix. */
	@Test
	void theStructureHasEveryPartOfTheStand() throws Exception
	{
		JavaCSG csg = JavaCSGFactory.createManifold();
		Structure stand = StructureFile.load(EditorServer.DEFAULT_STRUCTURE, csg, EditorStructure.ANGULAR_RESOLUTION);
		int expected = stand.parts(new JointRecipes(csg, stand.scale(), EditorStructure.ANGULAR_RESOLUTION)).size();

		HttpResponse<byte[]> r = get("/api/structure");
		assertEquals(200, r.statusCode());
		assertTrue(r.headers().firstValue("Content-Type").orElse("").startsWith("application/json"));
		JsonNode s = JSON.readTree(r.body());
		assertEquals("printer-stand", s.get("name").asText());
		assertEquals(4.0, s.get("quarter").asDouble());
		assertEquals(expected, s.get("parts").size());
		Set<String> meshIds = new HashSet<>();
		for (JsonNode m : s.get("meshes"))
		{
			assertTrue(meshIds.add(m.get("id").asText()), "mesh ids are unique");
		}
		Set<String> used = new HashSet<>();
		for (JsonNode p : s.get("parts"))
		{
			assertTrue(meshIds.contains(p.get("mesh").asText()), p.get("name") + " names a mesh in the list");
			used.add(p.get("mesh").asText());
			assertEquals(16, p.get("matrix").size());
			assertEquals(1.0, p.get("matrix").get(15).asDouble());
		}
		assertEquals(meshIds, used, "every mesh is used");
		assertTrue(s.get("parts").get(0).get("name").asText().startsWith("bar "));
	}

	/** Each mesh id answers with a valid GLB, the same bytes the structure made; an unknown id is not found. */
	@Test
	void everyMeshIsAGlb() throws Exception
	{
		JsonNode s = JSON.readTree(get("/api/structure").body());
		assertTrue(s.get("meshes").size() >= 5);
		for (JsonNode m : s.get("meshes"))
		{
			String id = m.get("id").asText();
			HttpResponse<byte[]> r = get("/api/mesh/" + URLEncoder.encode(id, StandardCharsets.UTF_8).replace("+", "%20"));
			assertEquals(200, r.statusCode(), id);
			assertEquals("model/gltf-binary", r.headers().firstValue("Content-Type").orElse(""));
			GlbFiles f = GlbFiles.read(r.body());
			assertTrue(f.accessor(0).get("count").asInt() >= 8, id + " has corners");
			assertTrue(f.accessor(1).get("count").asInt() >= 36, id + " has triangles");
			assertArrayEquals(server.structure().glb(id), r.body());
		}
		assertEquals(404, get("/api/mesh/NoSuchPart").statusCode());
	}

	@Test
	void thePageAndThreeJsAreServed() throws Exception
	{
		HttpResponse<byte[]> page = get("/");
		assertEquals(200, page.statusCode());
		assertTrue(page.headers().firstValue("Content-Type").orElse("").startsWith("text/html"));
		String html = text(page);
		for (String script : new String[] {"three/three.min.js", "three/OrbitControls.js", "three/GLTFLoader.js", "app.js"})
		{
			assertTrue(html.contains("src=\"" + script + "\""), "the page loads " + script);
		}
		HttpResponse<byte[]> three = get("/three/three.min.js");
		assertEquals(200, three.statusCode());
		assertTrue(text(three).contains("const e=\"128\""), "three.js release 128");
		assertTrue(text(get("/three/OrbitControls.js")).contains("THREE.OrbitControls"));
		assertTrue(text(get("/three/GLTFLoader.js")).contains("THREE.GLTFLoader"));
		assertTrue(text(get("/three/LICENSE")).contains("The MIT License"));
		HttpResponse<byte[]> app = get("/app.js");
		assertEquals(200, app.statusCode());
		assertTrue(text(app).contains("/api/structure"));
	}
}
