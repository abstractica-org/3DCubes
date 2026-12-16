---
type: project-node
summary: "Open when working on the editor (phase 9) — the editor/ Maven module, how to build, test and run it, its routes and clicks (add, turn, remove, undo; what a change answers), the mesh and matrix convention, driving the page headless, the versions chosen, and the gotchas."
verified: 2026-12-16
---

# The editor (phase 9)

Tog's ruling: `decisions/2026-12-15-what-should-the-editor-s-server-be-built.md` (Javalin with Jackson; own module; three.js r128 in the repo; no npm, no build step; localhost). Run 26 built the first step: the server keeps a structure loaded from a file and the page shows it (`docs/pictures/editor/first-view.png`). Run 27 added the first clicks: pick a part, add a bar against the picked face, turn a part, remove it, undo, and the check (`docs/pictures/editor/clicks-*.png`). Not yet: joining (picking a joint's kind), saving, the parts list, choosing plates.

## Layout

- `pom.xml` at the root: an aggregator only (packaging `pom`, modules `SmartCubes` and `editor`). `SmartCubes/pom.xml` has no parent and is unchanged, so `mvn verify` from `SmartCubes/` works as before.
- `editor/pom.xml`: `org.example:editor`, Java 22, depends on `org.example:SmartCubes:1.0-SNAPSHOT` (from `~/.m2`), Javalin, Jackson databind, slf4j-simple; JUnit 5 and Surefire as SmartCubes (with `--enable-native-access=ALL-UNNAMED`). It repeats the JitPack repository, since SmartCubes' JavaCSG comes from there.
- `editor/src/main/java/org/abstractica/smartcubes/editor/`: `EditorServer` (routes, `main`, `start(port)` / `port()` / `stop()`; port 0 is any free port), `EditorStructure` (loads the file at resolution 32; keeps the structure and an undo stack of earlier `Structure`s, 200 deep; the clicks; mesh ids, a GLB made the first time a shape is shown; the JSON records), `PartMatrix`, `TriangleMesh`, `GlbWriter`.
- `editor/src/main/resources/web/`: `index.html`, `app.js`, `three/` (`three.min.js`, `OrbitControls.js`, `GLTFLoader.js` from the r128 tag's `build/` and `examples/js/`, and `LICENSE`).

## Build, test, run

From the repo root: `mvn -q -o install -pl SmartCubes -DskipTests` (the library into `~/.m2`; again after any change under `SmartCubes/src`), then `mvn -o verify -pl editor` (the editor's 24 tests only, about 40 s; `EditingTest` loads the stand once). `mvn verify` from the root would also run SmartCubes' 20-minute suite. Run: from `editor/`, `mvn -q -o dependency:build-classpath -Dmdep.outputFile=target/classpath.txt`, then `java --enable-native-access=ALL-UNNAMED -cp target/classes:$(cat target/classpath.txt) org.abstractica.smartcubes.editor.EditorServer [file] [port]`; defaults `../SmartCubes/structures/printer-stand.txt` and 7070; it listens on `localhost` only. Loading the stand takes about 2 s.

## Routes

- `GET /`: the page (Javalin static files from the classpath folder `/web`).
- `GET /api/structure`: `{name, file, quarter, meshes: [{id, part}], parts: [{name, mesh, matrix, placed}], canUndo}`. `parts` is `structure.parts(recipes)` in its order (624 for the stand); `placed` marks the placements (the parts the clicks act on).
- `GET /api/mesh/{id}`: the GLB of one made part, `model/gltf-binary`; 404 for an unknown id. Every mesh ever made stays fetchable.
- `POST /api/add {nextTo, point, normal, length}`, `POST /api/turn {name, axis}`, `POST /api/remove {name}`, `POST /api/undo`: each answers a `Change` `{removed: [names], added: [parts], meshes: [new ones], problems, canUndo}`. A part that moved (same name, other matrix) is in both lists; the page drops the removed names, then sets the added. A click that cannot be done: 400 `{error}` (409 for undo with nothing to undo), nothing changed.
- `GET /api/check`: `{problems}`, the full `Structure.check` (about 10 s on the stand; overlaps are 9 of them).

## The clicks (run 27)

- **Add**: the face is the axis nearest the hit face's normal (clicks land on chamfers, dimples and hole walls: a raw normal like (0.45, −0.7, 0.55) is common). The hit part's cell is `round((point − 12·n − 12) / 16)` per axis (a bar's faces are 12 mm off its cells' centres); the new bar's first cell is that + 2·n, its length (+x as made) along n, the first of `Rotation.all()` doing so. Named `bar k`, the first free k. The `Cube<n>x1x1` already in the structure is reused (else `PartCatalogue`), so its mesh is too. Not joined.
- **Turn**: `Rotation.about(axis, 1).after(rotation)`, same cell: about the part's first cell. Joints and plates stay; a joint whose cell moved is reported by the check.
- **Remove**: the placement, every joint naming it, every flat plate with a tile on it (a stiffening plate's tiles are only on its joint's two parts, so it goes with the joint). Joints after it are renumbered, so their parts' names change: they come back as removed and added.
- **Quick check** after each click: `Structure.check(recipes, changed)` (run 27, in SmartCubes), with `changed` the names of the added parts: everything but overlaps in full, overlaps only for pairs with a changed part (about 0.5–1.5 s on the stand). The full check is the button.

## Conventions

- **Mesh id** = the `MadePart`'s name. A second `MadePart` object with the same name and a different shape object would get `name~2`, and so on. In the stand every name is one object: 12 meshes (`Cube10x1x1`, `Cube12x1x1`, `CrossBrick10x1x1`, `PrinterStand`, `BaseClicker`, `DoubleBaseClicker`, five plates, `FlatPlateL`).
- **Mesh** = `part.shape()` in the part's own frame, in mm. GLB: positions (float) and indices (uint32), no normals, so GLTFLoader flat-shades it; padded chunks, POSITION min/max.
- **Matrix** = 16 numbers, column-major (three.js `Matrix4.fromArray`), mm: T(quarter · offset) · R · T(0, 0, lift), exactly what `PlacedPart.solid` does. `PartMatrixTest` checks it against JavaCSG's own placed solid, corner by corner, on every turned part kind of the stand and on lifted clickers (the stand has no lift).
- The page: per-instance colours (`setColorAt`, material white), the picked part yellow; a click is a pointer press and release less than 4 px apart (otherwise the view turns); the hit face's normal is turned by the instance's normal matrix. It keeps the parts by name and draws them again after each change (fast enough at 624). `window.editorTest` (`screenPoint`, `picked`, `busy`, `parts`, `problems`) is for the headless driver.
- The page: Z up (`THREE.Object3D.DefaultUp` set before the camera), one `InstancedMesh` per mesh, colour by the made part's name (bars blue, clickers orange, plates green, axles red, anything else purple; `PrinterStand` is purple).

## Versions (checked 2026-12-16)

Javalin 7.3.0, the newest on Maven Central; it works on Java 22 (it needs 17). Its default JSON mapper is `JavalinJackson`, which is Jackson 2 (`com.fasterxml`); Javalin 7 also has `JavalinJackson3` for Jackson 3 (`tools.jackson`), not used. Jackson databind 2.23.0 and slf4j-simple 2.0.20 are the versions Javalin 7.3.0 is built against. Javalin brings Jetty 12.1 and Kotlin's standard library. JUnit 5.11.4 and Surefire 3.5.2, as SmartCubes.

## Gotchas

- Javalin 7 puts routes in the config: `Javalin.create(config -> config.routes.get(...))`, not `app.get(...)` as in 6.
- JavaCSG's public interface gives a solid's triangles only as a file: `TriangleMesh.of` writes a binary STL to a temporary file and reads it back, merging corners at the same position.
- Comparing meshes corner by corner needs a tolerance (0.001 mm), not rounding: float corners at 300 mm fall on both sides of a rounding boundary.
- Driving the page: `node tools/pictures/editor-clicks.mjs [url] [dir]` against a running server: Chrome's DevTools protocol over Node 22's built-in `WebSocket`, real `Input.dispatchMouseEvent`/`dispatchKeyEvent`, checks each step and saves pictures. Start the server fresh first: it keeps the previous session's edits.
- A headless picture: `chrome-headless-shell --headless --use-angle=swiftshader --enable-unsafe-swiftshader --screenshot=out.png --window-size=1200,900 --virtual-time-budget=20000 http://localhost:PORT/` (Playwright's shell under `~/.cache/ms-playwright/`). The page sets `preserveDrawingBuffer`.
