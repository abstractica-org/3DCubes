---
type: project-node
summary: "Open when working on the editor (phase 9) — the editor/ module, build, test and run, its routes, mesh and matrix conventions, driving the page headless, versions, gotchas. One child, clicks — add, turn, remove, join, unjoin, stiffen, choose plates, remove a plate, undo, save, the parts list, print files and the quick check."
verified: 2026-12-16
---

# The editor (phase 9)

Tog's ruling: `decisions/2026-12-15-what-should-the-editor-s-server-be-built.md` (Javalin with Jackson; own module; three.js r128 in the repo; no npm, no build step; localhost). Run 26 built the first step: the server keeps a structure loaded from a file and the page shows it (`docs/pictures/editor/first-view.png`). Run 27 added the first clicks: pick a part, add a bar against the picked face, turn a part, remove it, undo, and the check (`docs/pictures/editor/clicks-*.png`). Run 28 added joining, unjoining, saving and the parts list (`join-*.png`). Run 29 (step 4) added plates and print files: choose plates for the whole structure, a stiffening plate by hand, remove a plate or a stiffener, write the print files at resolution 128 (`plates-*.png`). Run 30 added a chosen part: Add puts a bar, a brace or a foot, and adds against a brace or a foot too (`add-foot.png`, `add-against-foot.png`). Not yet: moving a part other than by a quarter turn, several tabs at once, Tog's own use of it on a real build (PLAN phase 9's "done").

## Layout

- `pom.xml` at the root: an aggregator only (packaging `pom`, modules `SmartCubes` and `editor`). `SmartCubes/pom.xml` has no parent and is unchanged, so `mvn verify` from `SmartCubes/` works as before.
- `editor/pom.xml`: `org.example:editor`, Java 22, depends on `org.example:SmartCubes:1.0-SNAPSHOT` (from `~/.m2`), Javalin, Jackson databind, slf4j-simple; JUnit 5 and Surefire as SmartCubes (with `--enable-native-access=ALL-UNNAMED`). It repeats the JitPack repository, since SmartCubes' JavaCSG comes from there.
- `editor/src/main/java/org/abstractica/smartcubes/editor/`: `EditorServer` (routes, `main`, `start(port)` / `port()` / `stop()`; port 0 is any free port), `EditorStructure` (loads the file at resolution 32; keeps the structure and an undo stack of earlier `Structure`s, 200 deep; the clicks; mesh ids, a GLB made the first time a shape is shown; the JSON records), `PartMatrix`, `TriangleMesh`, `GlbWriter`.
- `editor/src/main/resources/web/`: `index.html`, `app.js`, `three/` (`three.min.js`, `OrbitControls.js`, `GLTFLoader.js` from the r128 tag's `build/` and `examples/js/`, and `LICENSE`).

## Build, test, run

From the repo root: `mvn -q -o install -pl SmartCubes -DskipTests` (the library into `~/.m2`; again after any change under `SmartCubes/src`), then `mvn -o verify -pl editor` (the editor's 74 tests only, a few minutes; `EditingTest` loads the stand twice; `PlatesTest` runs the chooser on two bars only; `NewStructureTest` starts from a missing or blank file). `mvn verify` from the root would also run SmartCubes' 20-minute suite. Run: from `editor/`, `mvn -q -o dependency:build-classpath -Dmdep.outputFile=target/classpath.txt`, then `java --enable-native-access=ALL-UNNAMED -cp target/classes:$(cat target/classpath.txt) org.abstractica.smartcubes.editor.EditorServer [file] [port]`; defaults `../SmartCubes/structures/printer-stand.txt` and 7070; it listens on `localhost` only. Loading the stand takes about 2 s. A file not there yet, or blank, opens as an empty structure at scale 1, written on the first save (its folder must exist; a link leading nowhere is refused; a file whose existence cannot be checked, for example in a folder that may not be searched, is refused with the reading's error, never opened empty — `Files.notExists`, run 33). With nothing picked, add puts the first part in cell (0,0,0); driver: `tools/pictures/editor-new.mjs`.

## Routes

- `GET /`: the page (Javalin static files from the classpath folder `/web`).
- `GET /api/structure`: `{name, file, quarter, meshes: [{id, part}], parts: [{name, mesh, matrix, placed}], canUndo}`. `parts` is `structure.parts(recipes)` in its order (624 for the stand); `placed` marks the placements (the parts the clicks act on).
- `GET /api/mesh/{id}`: the GLB of one made part, `model/gltf-binary`; 404 for an unknown id. Every mesh ever made stays fetchable.
- `POST /api/add {nextTo, point, ray, length, part}` (`part`: `bar`, the default when absent, `brace` or `foot`; an unknown one 400), `POST /api/turn {name, axis}`, `POST /api/remove {name}`, `POST /api/undo`: each answers a `Change` `{removed: [names], added: [parts], meshes: [the added parts' meshes], problems, canUndo}`. A part that moved (same name, other matrix) is in both lists; the page drops the removed names, then sets the added. A click that cannot be done: 400 `{error}` (409 for undo with nothing to undo), nothing changed; any other failure 500 `{error}`.
- `GET /api/check`: `{problems}`, the full `Structure.check` (about 10 s on the stand; overlaps are 9 of them).
- `POST /api/join {a, b, kind, pointA, pointB}` and `POST /api/unjoin {name}` (a `joint i: …` part): `Change`s like the clicks above (run 28).
- `POST /api/save`: writes the structure to the file it was loaded from (atomically, its leading `#` lines kept), answers `{saved: <file>}`. `GET /api/parts`: `{rows: [{part, count, bought}], jointsWithoutAxle, text}`.
- `POST /api/stiffen {name}` (a fixed joint's part) and `POST /api/unplate {name}` (a `plate k: …` part): `Change`s (run 29). `/api/unjoin` on a part of one of a joint's stiffening plates removes only that plate.
- `POST /api/plates`: `{change: Change, added, leftOut, bare: [{joint, a, b, why}]}`; a wrapper, not a `Change` with more fields, so every other click's answer stays as it was. With nothing to add, `change` has empty lists and no undo step is pushed.
- `POST /api/print {folder?}` (body optional): `{folder, stls, files, oldFilesRemoved}` (since run 32: an earlier print's STLs no longer needed, removed; a folder whose `parts.txt` is a link is 400); default folder `print/<name>` under the server's working directory (`editor/print/`, git-ignored); a folder with a component named `FinalParts` (any case) is 400.

How each click works and what it answers: `clicks/`.

Every `/api/*` request must name this machine in `Host` (localhost, 127.0.0.1, [::1]) and, when it carries an `Origin`, that origin must be the same host and port: another site's page open in the browser cannot click or write print files (run 29's review; `ClickRoutesTest.anotherSitesPageCannotClickOrWriteFiles`; the Host check over a plain socket since run 31, `aRequestNamingAnotherHostIsRefusedOverHttp`, as Java's HttpClient will not set Host).

## Conventions

- **Mesh id** = the `MadePart`'s name. A second `MadePart` object with the same name and a different shape object would get `name~2`, and so on. In the stand every name is one object: 12 meshes (`Cube10x1x1`, `Cube12x1x1`, `CrossBrick10x1x1`, `PrinterStand`, `BaseClicker`, `DoubleBaseClicker`, five plates, `FlatPlateL`).
- **Mesh** = `part.shape()` in the part's own frame, in mm. GLB: positions (float) and indices (uint32), no normals, so GLTFLoader flat-shades it; padded chunks, POSITION min/max.
- **Matrix** = 16 numbers, column-major (three.js `Matrix4.fromArray`), mm: T(quarter · offset) · R · T(0, 0, lift), exactly what `PlacedPart.solid` does. `PartMatrixTest` checks it against JavaCSG's own placed solid, corner by corner, on every turned part kind of the stand and on lifted clickers (the stand has no lift).
- The page: per-instance colours (`setColorAt`, material white), the picked part yellow; a click is a pointer press and release less than 4 px apart (otherwise the view turns); it sends the hit point and the ray, not the hit face's normal (`clicks/`). It keeps the parts by name and draws them again after each change (fast enough at 624). `window.editorTest` (`screenPoint`, `box`, `picked`, `busy`, `parts`, `problems`) is for the headless driver.
- The page: Z up (`THREE.Object3D.DefaultUp` set before the camera), one `InstancedMesh` per mesh, colour by the made part's name (bars blue, clickers orange, plates green, axles red, anything else purple; `PrinterStand` is purple).

## Versions (checked 2026-12-16)

Javalin 7.3.0, the newest on Maven Central; it works on Java 22 (it needs 17). Its default JSON mapper is `JavalinJackson`, which is Jackson 2 (`com.fasterxml`); Javalin 7 also has `JavalinJackson3` for Jackson 3 (`tools.jackson`), not used. Jackson databind 2.23.0 and slf4j-simple 2.0.20 are the versions Javalin 7.3.0 is built against. Javalin brings Jetty 12.1 and Kotlin's standard library. JUnit 5.11.4 and Surefire 3.5.2, as SmartCubes.

## Gotchas

- Javalin 7 puts routes in the config: `Javalin.create(config -> config.routes.get(...))`, not `app.get(...)` as in 6.
- JavaCSG's public interface gives a solid's triangles only as a file: `TriangleMesh.of` writes a binary STL to a temporary file and reads it back, merging corners at the same position.
- Comparing meshes corner by corner needs a tolerance (0.001 mm), not rounding: float corners at 300 mm fall on both sides of a rounding boundary.
- Driving the page: `node tools/pictures/editor-clicks.mjs [url] [dir]` against a running server: Chrome's DevTools protocol over Node 22's built-in `WebSocket`, real `Input.dispatchMouseEvent`/`dispatchKeyEvent`, checks each step and saves pictures; `editor-add-parts.mjs` does the same for adding a foot and a bar against it, on a copy of `tools/pictures/editor-add-parts-upright.txt` (port 7072; it zooms out with wheel events, since the page frames only on load, and drags the camera to look from below at the foot's holes). Start the server fresh first: it keeps the previous session's edits. Run it on a copy of the stand file (`EditorServer /tmp/copy.txt 7071`); a click on a part hidden behind another picks the front one, so `clickPart` takes an optional point of the box (`[fx, fy, fz]` fractions; a joint shows only at its plates' top edges, `[0.5, 0.5, 0.97]`).
- **The page's keys:** a focused control swallows the single-key shortcuts (run 30's first review: after picking from the part choice, A did nothing and F switched the choice to "foot"). Since run 31 only the length box keeps keys for itself: any of the editor's keys pressed on the focused part choice (a letter, Delete, Backspace) is the editor's key and gives the keys back (arrows, Space, Enter still work the choice) (also when the same part was chosen again, which fires no change); a press in the view gives them back from any control. Any new focusable control must do the same. `editor-add-parts.mjs` checks both and fails without either.
- A headless picture: `chrome-headless-shell --headless --use-angle=swiftshader --enable-unsafe-swiftshader --screenshot=out.png --window-size=1200,900 --virtual-time-budget=20000 http://localhost:PORT/` (Playwright's shell under `~/.cache/ms-playwright/`). The page sets `preserveDrawingBuffer`.
