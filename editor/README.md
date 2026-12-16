# The SmartCubes editor

Phase 9 of `PLAN.md`: a browser view of a SmartCubes structure, served by a small Java server
(Javalin) that uses `SmartCubes/` as a library. It shows a saved structure; you can add, turn
and remove bars, join two parts by a joint of the kind you pick, undo, save, and see the parts list.

![A new bar (pink) about to be joined to an upright (yellow) of the printer stand](../docs/pictures/editor/join-1-two-picked.png)

## Use

Click a part to pick it (yellow). Then:

- **A**, Add bar: a bar of the length in the box, against the face of a bar you clicked, pointing
  straight out of it, with 8 mm of room for a joint. It is not joined yet. Not yet against a brace or a foot.
- **X**, **Y**, **Z**: a quarter turn about that axis, through the part's first cell.
- **Delete**: remove the part, its joints and the plates lying on it. On one of a joint's own parts (a
  clicker or plate), remove that joint.
- **Shift-click** a second part (pink), then **F** (fixed), **T** (turning, plain) or **B** (turning on the
  thrust ball bearing): join the two where their holes face each other across 8 mm; for a turning joint the
  shift-clicked part is the one that turns. Where they meet at several places, the one nearest your two clicks.
- **U** or **Ctrl+Z**: undo, one click at a time.
- **Save** (Ctrl+S): write the structure back to the file it was loaded from. Careful with the default,
  `SmartCubes/structures/printer-stand.txt`: a SmartCubes test pins that file to the stand its builder makes,
  so saving an edited stand over it fails `mvn verify`. Start the editor on a copy to try things out. **Parts list**: how many
  of each part it needs, bottom right.
- **Check all**: every rule and every pair of parts (about 10 s for the printer stand). After each
  click a quicker check runs by itself, measuring overlaps only for the parts that changed.

Only placed parts (bars, braces, feet) are changed by hand; clickers and plates follow from the
joints. Problems show at the top right. Nothing is written to the file until you save.

## Build and test

From the repository root (Java 22 or newer, Maven):

```bash
mvn -q -o install -pl SmartCubes -DskipTests   # put the parts library in ~/.m2 (no 20-minute test run)
mvn -o verify -pl editor                        # build the editor and run its tests only (38 tests, ~45 s)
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
`POST /api/add`, `/api/turn`, `/api/remove`, `/api/join`, `/api/unjoin`, `/api/undo` the clicks (each answers
with what changed), `GET /api/check` the full check, `POST /api/save`, `GET /api/parts` the parts list. Details in `EditorServer`'s comment.

`tools/pictures/editor-clicks.mjs` drives the running page headless with real mouse and key events
(Node 22 and Playwright's `chrome-headless-shell`, no npm), checks each step and saves the
`clicks-*.png` pictures in `docs/pictures/editor/`.
