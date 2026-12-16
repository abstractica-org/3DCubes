# The SmartCubes editor

Phase 9 of `PLAN.md`: a browser view of a SmartCubes structure, served by a small Java server
(Javalin) that uses `SmartCubes/` as a library. It shows a saved structure, and you can add, turn
and remove bars and undo; joining parts (picking a joint's kind) and saving come next.

![A bar added to the printer stand in the editor](../docs/pictures/editor/clicks-3-added.png)

## Use

Click a part to pick it (yellow). Then:

- **A**, Add bar: a bar of the length in the box, against the face of a bar you clicked, pointing
  straight out of it, with 8 mm of room for a joint. It is not joined yet. Not yet against a brace or a foot.
- **X**, **Y**, **Z**: a quarter turn about that axis, through the part's first cell.
- **Delete**: remove the part, its joints and the plates lying on it.
- **U** or **Ctrl+Z**: undo, one click at a time.
- **Check all**: every rule and every pair of parts (about 10 s for the printer stand). After each
  click a quicker check runs by itself, measuring overlaps only for the parts that changed.

Only placed parts (bars, braces, feet) are changed by hand; clickers and plates follow from the
joints. Problems show at the top right. Changes live in the server only: nothing is saved yet.

## Build and test

From the repository root (Java 22 or newer, Maven):

```bash
mvn -q -o install -pl SmartCubes -DskipTests   # put the parts library in ~/.m2 (no 20-minute test run)
mvn -o verify -pl editor                        # build the editor and run its tests only (27 tests, ~45 s)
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
  `EditorStructure` (the structure, the clicks and undo, the mesh ids and the GLB of each), `PartMatrix` (a part's place
  as a 4×4 matrix), `TriangleMesh` and `GlbWriter` (a shape as a GLB file).
- `src/main/resources/web/` — the page: `index.html`, `app.js`, and `three/`, a copy of three.js
  release 128 with `OrbitControls.js` and `GLTFLoader.js` from its `examples/js/` (MIT, `three/LICENSE`).

Routes: `GET /` the page, `GET /api/structure` the parts as JSON, `GET /api/mesh/{id}` one shape as GLB,
`POST /api/add`, `/api/turn`, `/api/remove`, `/api/undo` the clicks (each answers with what changed),
`GET /api/check` the full check. Details in `EditorServer`'s comment.

`tools/pictures/editor-clicks.mjs` drives the running page headless with real mouse and key events
(Node 22 and Playwright's `chrome-headless-shell`, no npm), checks each step and saves the
`clicks-*.png` pictures in `docs/pictures/editor/`.
