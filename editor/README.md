# The SmartCubes editor

Phase 9 of `PLAN.md`: a browser view of a SmartCubes structure, served by a small Java server
(Javalin) that uses `SmartCubes/` as a library. This first step shows a saved structure; placing,
joining and checking parts come later.

![The printer stand in the editor](../docs/pictures/editor/first-view.png)

## Build and test

From the repository root (Java 22 or newer, Maven):

```bash
mvn -q -o install -pl SmartCubes -DskipTests   # put the parts library in ~/.m2 (no 20-minute test run)
mvn -o verify -pl editor                        # build the editor and run its tests only (9 tests, ~10 s)
```

Drop `-o` the first time, to download the dependencies. Re-run the first line after any change
under `SmartCubes/src`. (`mvn verify` from the root builds both modules and runs both test suites.)

## Run

From `editor/`:

```bash
mvn -q -o dependency:build-classpath -Dmdep.outputFile=target/classpath.txt
java --enable-native-access=ALL-UNNAMED -cp target/classes:$(cat target/classpath.txt) \
     org.abstractica.smartcubes.editor.EditorServer [structure file] [port]
```

By default it shows `../SmartCubes/structures/printer-stand.txt` on port 7070:
open http://localhost:7070/. Drag to turn the view, right-drag to move it, scroll to zoom.

## What is where

- `src/main/java/org/abstractica/smartcubes/editor/` — `EditorServer` (the routes and `main`),
  `EditorStructure` (the structure, the mesh ids and the GLB of each), `PartMatrix` (a part's place
  as a 4×4 matrix), `TriangleMesh` and `GlbWriter` (a shape as a GLB file).
- `src/main/resources/web/` — the page: `index.html`, `app.js`, and `three/`, a copy of three.js
  release 128 with `OrbitControls.js` and `GLTFLoader.js` from its `examples/js/` (MIT, `three/LICENSE`).

Routes: `GET /` the page, `GET /api/structure` the parts as JSON, `GET /api/mesh/{id}` one shape as GLB.
