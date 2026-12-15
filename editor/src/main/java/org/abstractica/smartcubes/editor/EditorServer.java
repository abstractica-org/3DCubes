package org.abstractica.smartcubes.editor;

import io.javalin.Javalin;
import io.javalin.http.HttpStatus;
import io.javalin.http.staticfiles.Location;

import java.nio.file.Path;

/**
 * The editor's web server (PLAN.md phase 9; decisions/2026-12-15-what-should-the-editor-s-server-be-built.md): it keeps
 * one structure and serves the page that shows it.
 * <ul>
 * <li>{@code GET /} the page, from {@code src/main/resources/web/} (three.js r128 under {@code /three/});</li>
 * <li>{@code GET /api/structure} the placed parts, as JSON ({@link EditorStructure.View});</li>
 * <li>{@code GET /api/mesh/{id}} one made part's shape, as a GLB file, made once when the structure was loaded.</li>
 * </ul>
 * Run from {@code editor/}: {@code EditorServer [structure file] [port]}, by default
 * {@code ../SmartCubes/structures/printer-stand.txt} on port 7070, then open http://localhost:7070/.
 */
public final class EditorServer
{
	public static final Path DEFAULT_STRUCTURE = Path.of("../SmartCubes/structures/printer-stand.txt");
	public static final int DEFAULT_PORT = 7070;

	private final EditorStructure structure;
	private final Javalin app;

	public EditorServer(EditorStructure structure)
	{
		this.structure = structure;
		this.app = Javalin.create(config ->
		{
			config.staticFiles.add("/web", Location.CLASSPATH);
			config.routes.get("/api/structure", ctx -> ctx.json(structure.view()));
			config.routes.get("/api/mesh/{id}", ctx ->
			{
				byte[] glb = structure.glb(ctx.pathParam("id"));
				if (glb == null)
				{
					ctx.status(HttpStatus.NOT_FOUND).result("No mesh " + ctx.pathParam("id"));
					return;
				}
				ctx.contentType("model/gltf-binary").result(glb);
			});
		});
	}

	/** Starts serving on localhost at {@code port} (0: any free port); {@link #port()} says which. */
	public EditorServer start(int port)
	{
		app.start("localhost", port);
		return this;
	}

	public int port()
	{
		return app.port();
	}

	public void stop()
	{
		app.stop();
	}

	public EditorStructure structure()
	{
		return structure;
	}

	public static void main(String[] args) throws Exception
	{
		Path file = args.length > 0 ? Path.of(args[0]) : DEFAULT_STRUCTURE;
		int port = args.length > 1 ? Integer.parseInt(args[1]) : DEFAULT_PORT;
		System.out.println("Loading " + file.toAbsolutePath().normalize() + " ...");
		EditorStructure structure = EditorStructure.load(file);
		System.out.println(structure.parts().size() + " parts, " + structure.meshIds().size() + " distinct meshes");
		EditorServer server = new EditorServer(structure).start(port);
		System.out.println("The editor is at http://localhost:" + server.port() + "/");
	}
}
