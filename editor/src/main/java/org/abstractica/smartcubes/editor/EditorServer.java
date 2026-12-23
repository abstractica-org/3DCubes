package org.abstractica.smartcubes.editor;

import com.fasterxml.jackson.core.JacksonException;
import io.javalin.Javalin;
import io.javalin.http.BadRequestResponse;
import io.javalin.http.ForbiddenResponse;
import io.javalin.http.HttpStatus;
import io.javalin.http.staticfiles.Location;

import java.nio.file.Path;
import java.util.Map;

/**
 * The editor's web server (PLAN.md phase 9; decisions/2026-12-15-what-should-the-editor-s-server-be-built.md): it keeps
 * one structure and serves the page that shows it.
 * <ul>
 * <li>{@code GET /} the page, from {@code src/main/resources/web/} (three.js r128 under {@code /three/});</li>
 * <li>{@code GET /api/structure} the placed parts, as JSON ({@link EditorStructure.View});</li>
 * <li>{@code GET /api/mesh/{id}} one made part's shape, simplified for drawing ({@link DisplayShapes}), as a GLB file, made once;</li>
 * <li>{@code POST /api/add} {@code {"nextTo", "point", "ray", "length", "part"}} ({@code part}: {@code "bar"}, the
 * default, {@code "brace"} or {@code "foot"}), {@code POST /api/turn}
 * {@code {"name", "axis"}}, {@code POST /api/remove} {@code {"name"}} and {@code POST /api/undo}: the clicks, each
 * answered with what changed ({@link EditorStructure.Change}); a click that cannot be done answers 400 (409 for undo
 * with nothing to undo) with {@code {"error"}} and changes nothing;</li>
 * <li>{@code POST /api/join} {@code {"a", "b", "kind", "pointA", "pointB"}} and {@code POST /api/unjoin} {@code {"name"}}
 * (a joint's part): clicks like those above;</li>
 * <li>{@code POST /api/unplate} {@code {"name"}} (a flat plate's part) removes that plate, and {@code POST /api/stiffen}
 * {@code {"name"}} (a fixed joint's part) adds the next stiffening plate that fits: clicks like those above; Delete on a
 * part of a joint's stiffening plate ({@code /api/unjoin}) removes only that plate;</li>
 * <li>{@code POST /api/plates} chooses the plates ({@link EditorStructure.PlatesChange}: the change, how many were added,
 * the bare joints); slow on a big structure;</li>
 * <li>{@code POST /api/print} {@code {"folder"}} (optional; by default {@code print/<structure name>} under the working
 * directory) writes the print files at angular resolution 128 ({@link EditorStructure.PrintView}: also the STLs of an
 * earlier print into the folder that are no longer needed, removed); a folder in
 * {@code FinalParts} answers 400;</li>
 * <li>{@code GET /api/check} the full check, {@code {"problems"}} (about 10 s for the printer stand);</li>
 * <li>{@code POST /api/save} writes the structure to its file, {@code {"saved"}} (the file);</li>
 * <li>{@code GET /api/parts} the parts list ({@link EditorStructure.PartsListView});</li>
 * <li>{@code POST /api/practice/start} puts the structure aside and serves an empty practice one, for the page's tutorial;
 * {@code POST /api/practice/end} throws that away and serves the structure again, as it was. The practice one is never
 * saved or printed (400). A request whose {@code X-Practice} header ({@code 1} or {@code 0}) says the page shows the other
 * of the two answers 409.</li>
 * </ul>
 * Run from {@code editor/}: {@code EditorServer [structure file] [port]}, by default
 * {@code ../SmartCubes/structures/printer-stand.txt} on port 7070, then open http://localhost:7070/. A file not there yet
 * (or blank) is a new, empty structure, written there on the first save.
 */
public final class EditorServer
{
	public static final Path DEFAULT_STRUCTURE = Path.of("../SmartCubes/structures/printer-stand.txt");
	public static final int DEFAULT_PORT = 7070;

	private final EditorStructure structure;
	private final Javalin app;
	/** The tutorial's practice structure while it is shown instead of {@link #structure}, else null. */
	private volatile EditorStructure practice;

	public EditorServer(EditorStructure structure)
	{
		this.structure = structure;
		this.app = Javalin.create(config ->
		{
			config.staticFiles.add("/web", Location.CLASSPATH);
			// Only this machine's page: a request named for another host (DNS rebinding) or sent from another site's page
			// (a browser names that site in Origin) is refused, so no web page open beside the editor can click or write files.
			config.routes.before("/api/*", ctx ->
			{
				String host = ctx.header("Host");
				String origin = ctx.header("Origin");
				if (!isLocal(host) || origin != null && !(origin.startsWith("http://") && origin.substring(7).equals(host)))
				{
					throw new ForbiddenResponse("Only the editor's own page, on this machine, may use the editor");
				}
			});
			// A page says whether it shows the practice structure: one that is out of step (another tab began or ended the
			// tutorial) must not change the structure it does not show.
			config.routes.before("/api/*", ctx ->
			{
				EditorStructure p = practice; // read once: the request stays with this structure, whatever another tab does meanwhile
				String page = ctx.header("X-Practice");
				if (page != null && page.equals("1") != (p != null))
				{
					throw new OutOfStep();
				}
				ctx.attribute("shown", p != null ? p : structure);
			});
			config.routes.post("/api/practice/start", ctx ->
			{
				practice = EditorStructure.practice();
				ctx.json(Map.of("practice", true));
			});
			config.routes.post("/api/practice/end", ctx ->
			{
				practice = null;
				ctx.json(Map.of("practice", false));
			});
			config.routes.get("/api/structure", ctx -> ctx.json(shown(ctx).view()));
			config.routes.get("/api/mesh/{id}", ctx ->
			{
				byte[] glb = shown(ctx).glb(ctx.pathParam("id"));
				if (glb == null)
				{
					ctx.status(HttpStatus.NOT_FOUND).result("No mesh " + ctx.pathParam("id"));
					return;
				}
				ctx.contentType("model/gltf-binary").result(glb);
			});
			config.routes.post("/api/add", ctx ->
			{
				AddClick c = body(ctx, AddClick.class);
				boolean hasLength = c.part() == null || "bar".equals(c.part()) || "brace".equals(c.part()); // a foot's length is not used; an unknown part gets the unknown-part message
				if (hasLength && c.length() != Math.rint(c.length()))
				{
					throw new IllegalArgumentException("A " + (c.part() == null ? "bar" : c.part()) + " is a whole number of cells long, not " + c.length());
				}
				ctx.json(shown(ctx).add(c.nextTo(), c.point(), c.ray(), (int) Math.max(Integer.MIN_VALUE, Math.min(Integer.MAX_VALUE, c.length())), c.part()));
			});
			config.routes.post("/api/turn", ctx ->
			{
				TurnClick c = body(ctx, TurnClick.class);
				ctx.json(shown(ctx).turn(c.name(), c.axis()));
			});
			config.routes.post("/api/remove", ctx -> ctx.json(shown(ctx).remove(body(ctx, RemoveClick.class).name())));
			config.routes.post("/api/undo", ctx -> ctx.json(shown(ctx).undo()));
			config.routes.post("/api/join", ctx ->
			{
				JoinClick c = body(ctx, JoinClick.class);
				ctx.json(shown(ctx).join(c.a(), c.b(), c.kind(), c.pointA(), c.pointB()));
			});
			config.routes.post("/api/unjoin", ctx -> ctx.json(shown(ctx).unjoin(body(ctx, RemoveClick.class).name())));
			config.routes.post("/api/unplate", ctx -> ctx.json(shown(ctx).removePlate(body(ctx, RemoveClick.class).name())));
			config.routes.post("/api/stiffen", ctx -> ctx.json(shown(ctx).stiffen(body(ctx, RemoveClick.class).name())));
			config.routes.post("/api/plates", ctx -> ctx.json(shown(ctx).choosePlates()));
			config.routes.post("/api/print", ctx ->
			{
				String folder = ctx.body().isBlank() ? null : body(ctx, PrintClick.class).folder();
				ctx.json(shown(ctx).printFiles(folder == null || folder.isBlank() ? shown(ctx).defaultPrintFolder() : Path.of(folder)));
			});
			config.routes.post("/api/save", ctx -> ctx.json(Map.of("saved", shown(ctx).save().toString())));
			config.routes.get("/api/parts", ctx -> ctx.json(shown(ctx).partsList()));
			config.routes.get("/api/check", ctx -> ctx.json(Map.of("problems", shown(ctx).checkAll())));
			config.routes.exception(IllegalArgumentException.class,
					(e, ctx) -> ctx.status(HttpStatus.BAD_REQUEST).json(Map.of("error", String.valueOf(e.getMessage()))));
			config.routes.exception(EditorStructure.NothingToUndo.class,
					(e, ctx) -> ctx.status(HttpStatus.CONFLICT).json(Map.of("error", String.valueOf(e.getMessage()))));
			config.routes.exception(OutOfStep.class,
					(e, ctx) -> ctx.status(HttpStatus.CONFLICT).json(Map.of("error", String.valueOf(e.getMessage()))));
			config.routes.exception(JacksonException.class, // a click's body that is not the JSON it should be
					(e, ctx) -> ctx.status(HttpStatus.BAD_REQUEST).json(Map.of("error", "Not a click: " + e.getOriginalMessage())));
			config.routes.exception(ForbiddenResponse.class,
					(e, ctx) -> ctx.status(HttpStatus.FORBIDDEN).json(Map.of("error", String.valueOf(e.getMessage()))));
			config.routes.exception(BadRequestResponse.class,
					(e, ctx) -> ctx.status(HttpStatus.BAD_REQUEST).json(Map.of("error", String.valueOf(e.getMessage()))));
			config.routes.exception(Exception.class, (e, ctx) ->
			{
				e.printStackTrace();
				ctx.status(HttpStatus.INTERNAL_SERVER_ERROR).json(Map.of("error", "The server failed: " + e));
			});
		});
	}

	/** Whether a Host header names this machine: localhost, 127.0.0.1 or [::1], with or without a port. */
	static boolean isLocal(String host)
	{
		if (host == null)
		{
			return false;
		}
		String name = host.startsWith("[") ? host.substring(0, host.indexOf(']') + 1) : host.replaceFirst(":\\d+$", "");
		return name.equals("localhost") || name.equals("127.0.0.1") || name.equals("[::1]");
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

	/** The user's own structure, also while the tutorial shows its practice one. */
	public EditorStructure structure()
	{
		return structure;
	}

	/** What the page is shown and its clicks change: the practice structure during the tutorial, else the user's own. */
	private static EditorStructure shown(io.javalin.http.Context ctx)
	{
		return ctx.attribute("shown");
	}

	/** A page that shows one of the user's structure and the practice one, when the server shows the other. */
	private static final class OutOfStep extends RuntimeException
	{
		private OutOfStep()
		{
			super("This page does not show the structure the editor has now (the tutorial was started or ended elsewhere, or did not end cleanly): load this page again");
		}
	}

	/** A click's body; JSON {@code null} is no click. */
	private static <T> T body(io.javalin.http.Context ctx, Class<T> type)
	{
		T body;
		try
		{
			body = ctx.bodyAsClass(type);
		}
		catch (NullPointerException e) // Javalin's own check on a body of JSON null
		{
			body = null;
		}
		if (body == null)
		{
			throw new IllegalArgumentException("No click in the request");
		}
		return body;
	}

	/** A part ({@code "bar"}, the default, {@code "brace"} or {@code "foot"}) to add against a face of {@code nextTo}: see {@link EditorStructure#add}. */
	public record AddClick(String nextTo, double[] point, double[] ray, double length, String part)
	{
	}

	public record TurnClick(String name, String axis)
	{
	}

	public record RemoveClick(String name)
	{
	}

	/** Where to write the print files; null or empty for the default folder. */
	public record PrintClick(String folder)
	{
	}

	/** Two placed parts to join: see {@link EditorStructure#join}. */
	public record JoinClick(String a, String b, String kind, double[] pointA, double[] pointB)
	{
	}

	public static void main(String[] args) throws Exception
	{
		Path file = args.length > 0 ? Path.of(args[0]) : DEFAULT_STRUCTURE;
		int port = args.length > 1 ? Integer.parseInt(args[1]) : DEFAULT_PORT;
		System.out.println("Loading " + file.toAbsolutePath().normalize() + " ...");
		EditorStructure structure = EditorStructure.load(file);
		System.out.println(structure.parts().size() + " parts, " + structure.meshIds().size() + " distinct meshes");
		System.out.println("Measuring the parts once, so the first click is quick ...");
		structure.measure();
		EditorServer server = new EditorServer(structure).start(port);
		System.out.println("The editor is at http://localhost:" + server.port() + "/");
	}
}
