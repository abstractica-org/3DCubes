# The SmartCubes editor

Phase 9 of `PLAN.md`: a browser view of a SmartCubes structure, served by a small Java server
(Javalin) that uses `SmartCubes/` as a library. It shows a saved structure; you can add, turn
and remove bars, braces and feet, join two parts by a joint of the kind you pick, choose the plates, undo, save, see the
parts list and write the print files.

![A new bar (pink) about to be joined to an upright (yellow) of the printer stand](../docs/pictures/editor/join-1-two-picked.png)

## Use

New here? Press **Tutorial** (or the button in the help panel): ten short steps on an empty practice structure, each
coming when the one before is done. Your own structure is put aside and comes back as it was; the practice one cannot
be saved or printed. Loading the page again ends it.

Click a part to pick it (yellow). Then:

- **A**, Add: the part chosen beside the length box (a bar or a brace of the length in the box, or a foot),
  against the face you clicked, with 8 mm of room for a joint. A bar points straight out of the face; a brace or a
  foot is turned so a hole of its first cell looks back at the clicked part. It is not joined yet. Against a brace or
  a foot, the face is that of its hole nearest your click, among those facing you.
- **X**, **Y**, **Z**: a quarter turn about that axis, through the part's first cell.
- **Delete**: remove the part, its joints and the plates lying on it. On one of a joint's own parts (a
  clicker or plate), remove that joint. On a flat plate's part (`plate k: …`), remove that plate. On a part of
  one of a joint's stiffening plates (the plate or a base clicker through it), remove only that stiffening plate.
- **Shift-click** a second part (pink), then **F** (fixed), **T** (turning, plain) or **B** (turning on the
  thrust ball bearing): join the two where their holes face each other across 8 mm; for a turning joint the
  shift-clicked part is the one that turns. Where they meet at several places, the one nearest your two clicks.
- **P**, Stiffen: with a part of a fixed joint picked, add the next stiffening plate that fits there. Refused
  for a turning joint, or when none fits any more.
- **C**, Choose plates: plates for the whole structure, chosen as Tog's rules say (`PlateChooser`). It takes a
  few seconds on a small structure and a minute or two on the printer stand; the status line counts the
  seconds. Afterwards the panel at the top right says how many plates came and lists each fixed joint still
  bare, and why. On a structure that already has plates it adds only where there is room; it never puts a
  second plate on a face.
- **U** or **Ctrl+Z**: undo, one click at a time.
- **Save** (Ctrl+S): write the structure back to the file it was loaded from. Careful with the default,
  `SmartCubes/structures/printer-stand.txt`: a SmartCubes test pins that file to the stand its builder makes,
  so saving an edited stand over it fails `mvn verify`. Start the editor on a copy to try things out. Comment
  lines (`#`) at the top of the file are kept; comments further down are not.
- **Parts list**: how many of each part the structure needs, bottom right.
- **Print files**: one STL per printed part, made fine (128 segments a circle), and `parts.txt`, written into
  `print/<structure name>/` under the folder the server runs in (`editor/print/`, which git ignores). Printing
  again removes the STLs the earlier print's `parts.txt` names that are no longer needed, and nothing else.
- **Check all**: every rule and every pair of parts (about 10 s for the printer stand). After each
  click a quicker check runs by itself, measuring overlaps only for the parts that changed.

Only placed parts (bars, braces, feet) are changed by hand; clickers and plates follow from the
joints. Problems show at the top right. Nothing is written to the file until you save.

What you see is simplified: the page draws the parts without dimples, snap ridges and the plates' balls, so it turns
fast (the printer stand is 0.15 million triangles instead of 2 million). The checks and the print files use the exact
parts. While the view turns the page draws fewer pixels if it finds itself slow, and sharpens when you stop. If the
line at the bottom left says the browser draws without the graphics card, switch on hardware (graphics) acceleration in the
browser's settings.

## Build and test

From the repository root (Java 22 or newer, Maven):

```bash
mvn -q -o install -pl SmartCubes -DskipTests   # put the parts library in ~/.m2 (no 20-minute test run)
mvn -o verify -pl editor                        # build the editor and run its tests only (83 tests, about two minutes)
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
To start from nothing, name a file that is not there yet (or an empty one): the editor opens an empty structure, A adds
the first part (bar, brace or foot) with nothing picked, and the first save writes the file.
It answers only its own page on this machine: a request naming another host, or sent from another site's page, gets 403.

## What is where

- `src/main/java/org/abstractica/smartcubes/editor/` — `EditorServer` (the routes and `main`),
  `EditorStructure` (the structure, the clicks and undo, the mesh ids and the GLB of each), `PartMatrix` (a part's place
  as a 4×4 matrix), `DisplayShapes` (the simplified shape of each part), `TriangleMesh` and `GlbWriter` (a shape as a GLB file).
- `src/main/resources/web/` — the page: `index.html`, `app.js`, `tutorial.js` (the tutorial's steps), and `three/`, a copy of three.js
  release 128 with `OrbitControls.js` and `GLTFLoader.js` from its `examples/js/` (MIT, `three/LICENSE`).

Routes: `GET /` the page, `GET /api/structure` the parts as JSON, `GET /api/mesh/{id}` one shape as GLB,
`POST /api/add`, `/api/turn`, `/api/remove`, `/api/join`, `/api/unjoin`, `/api/stiffen`, `/api/unplate`,
`/api/undo` the clicks (each answers with what changed), `POST /api/plates` choose plates, `GET /api/check` the
full check, `POST /api/save`, `GET /api/parts` the parts list, `POST /api/print` the print files,
`POST /api/practice/start` and `/end` the tutorial's practice structure. Details in `EditorServer`'s comment.

`tools/pictures/editor-clicks.mjs` drives the running page headless with real mouse and key events
(Node 22 and Playwright's `chrome-headless-shell`, no npm), checks each step and saves the
`clicks-*.png` pictures in `docs/pictures/editor/`; `tools/pictures/editor-plates.mjs` does the same for the
plates and print files on a small cross (`plates-*.png`); `tools/pictures/editor-add-parts.mjs` adds a foot on a
small upright and a bar against it (`add-foot.png`, `add-against-foot.png`); `tools/pictures/editor-new.mjs`
starts from a file not there yet (`new-*.png`); `tools/pictures/editor-tutorial.mjs` takes the tutorial
(`tutorial-*.png`); `tools/pictures/editor-frames.mjs` measures frames a second.
