# STARTUP — 3dcubes

Handoff from driven run 29 (2026-12-16, session 16834230): phase 9 step 4, plates and print files in the editor — Choose plates (C: `PlateChooser` on the whole structure, one undo step, lists bare joints), Stiffen (P: next stiffener that fits a picked fixed joint), Delete on a plate or a stiffener's part removes just that, Print files (`POST /api/print`: STLs + parts.txt at resolution 128 into `editor/print/<name>/`, never into or through a link into `FinalParts`). The `/api/*` routes answer only the editor's own page on this machine. Pictures `docs/pictures/editor/plates-*.png`. Read `PLAN.md` (especially "The model behind phases 7–9" and "9. The editor"), `tools/autopilot/GOALS.md`, `tools/autopilot/DELEGATION.md`, `tools/autopilot/runs/0029.md` and `knowledge/editor/` (its child `clicks/` and grandchild `clicks/plates/`) first.

## Where it stands

- Phases 1–7 done. **Phase 7: bars, clickers (run 8), plates (run 9), diagonal braces (run 10), the bearing joint (run 11), the axles (run 12) the bearing housing (run 13: `BBExtension`, rings A–D, `BBSingleSupportPlate`) the thin spacer (run 14: `BBSpacer`, two `AXLE_HOLE`s, HALF, by hand in `BBAxlesAndPlatesOld.bbThinSpacerPart`) the axle lock (run 15: `BBAxlesAndPlates.axleLockPart`, one `AXLE_LOCK`) the wheel and tyre (run 16: `Wheels.wheelPart`, `tirePart`), and the printer foot, name plates and motor adapters (run 17: `PrinterStand.printerStandPart`, `NamePlate.namePlatePart`, `Features.ttMotorAxleAdapterPart`, `servoMotorClickerPart`, `servoMotorAxleMountPart`, `servoMotorBallBearingClickerPart`) declare their points, and the two motor bricks (run 18: `TTMotorBrick8x1x1Bolts.madePart`, `MG996RBrick.madePart`, the assembled brick; `MadePart.printLayout` is the print file).**
  - Run 17: the name plates' text inlays declare none. New kinds `CLICKER_TAIL` (servo clicker's tail end, z = -4, -z, HALF) and `TAIL_SLOT` (servo adapter's slot floor, z = 5.6, +z, HALF), in `MotorAndBambuConnectionsTest.MOTOR_KINDS`. Three probes made stricter after scans found false fits: `HOLE` wants room 0.2–2 mm past the opening (blind hole's cone), `CLICKER_TIP` room round the base's neck (TT adapter's long tail), `AXLE_HOLE` room at 45°, radius 3.3 (servo spline hole). The motor adapters mix scaled and fixed sizes; only scale 1 is checked for them.
  - Run 14 narrowed the `AXLE_HOLE` probe's wall band to 1–1.3 mm in (was 1–2) so the 1.4 mm spacer fits; it cannot start nearer the face (the inserts' coned top fails). `ProbesCanFailTest.axleHoleProbe_…` proves wrong washers are still rejected.
  - Model: in `base/connection/` (`ConnectionPoint` = `Kind` + position + `Direction` + `Turn`; `Feature` = shape + points) and `base/MadePart`.
  - Twenty-one kinds (run 17's two above, plus):
    - seven core kinds (`Probes.CORE_KINDS`): hole opening, dimple, clicker tip, clicker base, `CROSS_POCKET`, `ROUND_POCKET`, `BALL`;
    - six bearing kinds: `BEARING_SEAT` (point on the seat floor), `BEARING`, `INSERT_POCKET`, `INSERT_KEY`, `INSERT_BOSS`, `AXLE_HOLE` (FREE / FIXED / HALF by insert);
    - two axle-end kinds (run 12): `AXLE_HEAD` (head flange top, z = 1.8) and `AXLE_SNAP` (lip shoulder), both facing along the shaft; turn FIXED for the grooved newer axles, HALF for the older ones. In `BearingConnectionsTest`'s `BEARING_KINDS` list.
    - `RING` (run 13): each end face of a housing ring; also in `BEARING_KINDS`. `BBExtension`'s bore floor is a `BEARING_SEAT` (z = 1.4, facing +z).
    - `AXLE_LOCK` (run 15): the lock's barbs' shoulder (z = 7, facing -z towards its head, HALF), where they catch the hole's inner edge (Tog's ruling). The lock is 2 mm thin in a 2.4 mm slit, so only the barbs set its depth. Also in `BEARING_KINDS`.
    - `RIM` and `TYRE` (run 16): the wheel's rim groove and the tyre's inner ridge (radius 88–92, 8 mm wide), two points each on the axis at z = 12, one facing each way (the tyre fits either way up), FREE by the turn rule. In `WheelConnectionsTest`'s wheel list. The wheel's hub is a one-cell brick along z: `HOLE` at z = 0 and 24, eight `DIMPLE`s at (±8, ±8), from `Features.clickerHole(3)` and the new `Features.dimpleGrid`.
  - Bearing parts: `BBAxlesAndPlates.bbPlatePart`, `bbSimplePlatePart`, `bbPlateAxleFreePart`, `bbPlateAxleLockPart`. Axles: `BBAxlesAndPlates.axlePart(n, doubleSlit)` (Axle1 through the old code) and `BBAxlesAndPlatesOld.axlePart(n)`; made standing along +z, print turn `rotate3DX(90)`. Old code left as it is, with hand-written points beside it: `BBAxlesAndPlatesOld.bbDummyPart`, `bbPlate2AxleLockPart`, `axlePart`.
  - The bearing plates' ball points are on the face (z = 3.6), not at the ball centre (3.4).
  - Housing parts: `BBAxlesAndPlatesOld.bbExtensionPart`, `bbExtensionSingleSupportPlatePart` (points by hand) and `BBAxlesAndPlates.bbExtensionRing{A,B,C,D}Part`. The rings' scans leave `HOLE` out (their 11 mm hole fits its probe).
  - Facts: `knowledge/connections/bearings/` and its children `housing/` and `joint/` (the plates' and the joint's facts, moved there in run 15).
- Proofs:
  - Probes per kind, and `ProbesCanFailTest`.
  - `Probes.scanLattice` with the core kinds on nine plates and two braces (braces without the clicker tip).
  - `Probes.scanPlanes` (lattice in x and y, chosen heights in z) on the six bearing parts, every kind.
  - The bearing kinds are also scanned on a sample (bar, square plate, corner plate, brace), where they find nothing.
  - A test keeps every kind in one of the four lists (core, bearing, wheel, motor).
  - `WheelConnectionsTest`: scans near the axis only (holes and dimples within 16 mm, rim and tyre within 8 mm); the `RIM`/`TYRE` probes reach about 97 mm out and use the 200 mm wheel's sizes.
  - Scale 0.5 for the core parts; the bearing parts take no scale.
  - `ThreeAssembliesTest`.
  - `ShapeCheck`: 110 parts, zero tolerance. Runs 9–18 all the same bytes; runs 19–23 touched no part's code, so it was not run.
  - Limits: `knowledge/connections/proofs/`.
- Turn rule (ruled 2026-12-11): the symmetry of the touching surface. `JointRule` (main code, `structure/`) asks `TurningLoops` about locking loops (run 20).
- From `SmartCubes/`: `mvn -q -o verify` runs **672 tests in about 20 minutes** (up to 35 with other builds running), with no OpenSCAD needed.
  - It takes over 10 minutes, so run it with `run_in_background` and a timeout above the 10-minute default.
  - Never `pkill -f` or wait on `pgrep -f`: the pattern matches your own command line (a wait then never ends), and other projects' Maven builds run on this machine at the same time. Kill by pid.
- Generate (Manifold, into `build/parts/`): `mvn -q -o compile org.codehaus.mojo:exec-maven-plugin:3.5.0:java -Dexec.mainClass=org.abstractica.smartcubes.Generate [-Dexec.args="[--backend openscad] [<path substring>|--list]"]`.
  - ShapeCheck works the same way, with `-Dexec.mainClass=org.abstractica.smartcubes.baseline.ShapeCheck -Dexec.args="save <dir>"` or `"compare <before> <after>"`.
  - Save "before" from a `git worktree add /tmp/x origin/main`, and "after" from a worktree of the branch, so it does not share `target/` with a running verify.
  - The OpenSCAD backend needs `PATH=~/.local/opt/openscad:$PATH`.
  - The short `exec:java` fails offline.
- Builder agents in a worktree cannot write outside it, and cannot check out the run branch.
- Pictures: `tools/pictures/render.py` (the catalogue) and `tools/pictures/points.py` (the points).
  - `points.py` has a colour for all 21 kinds (run 24) and stops with a plain message on a new one; `ShowPoints` writes only a bar and two clickers today.
  - Both use their own Xvfb on :97; kill it by pid.
- A 3D page of the bars' and clickers' points: https://claude.ai/artifact/AUvJwhYUkjcJqKQzgREpuP (Tog's, private).
- README is at the 400-word limit (`kt check` fails at 401): trim when you change it.
- Session logs are git-ignored here (public repo); crystallized markers live only on disk.

## Phase 8 so far (runs 18–25)

- `SmartCubes/src/main/java/org/abstractica/smartcubes/structure/`: `Vec3i` (cells or quarter cells), `Rotation` (the 24), `Placement` (a part in whole cells, turned about its first cell's centre (12,12,12)·scale), `PlacedPart` (quarter-cell lattice, what recipes place), `Joint(a, b, cell, toward, kind)` (b's cell = cell + 2·toward; b turns), `JointKind`, `JointRecipes` (fixed, plain, bearing without its axle), `Structure` (`rule()`, `check()`, `overlaps()`), `JointRule` (moved from test code). Facts: `knowledge/structures/`.
- The quarter turn is not stored (read from placements), ruled 2026-12-13: `decisions/2026-12-11-should-a-joint-in-a-saved-structure.md`.
- Run 19: `PlacedPart.lift` (mm, for the bearing parts) and `PlacedPart.solid`; `JointRule` composes turns about one axis through other parts; `check()` includes `overlaps()`. Parts at resolution 32 or finer.
- Run 20: `TurningLoops` (a numerical search; used by `JointRule.lockedByLoop` and `Structure.check`) and `PartsList` (counts, `text()`, `save(csg, dir)`). Read `knowledge/structures/locking-loops/` before changing a constant: four reviews rejected four versions on single cases, and only counting errors on random families with a known answer settled it. Its known weak spots are listed there. Do not go on tuning it without a real structure that it gets wrong.
- Run 21: `Stiffener` (four plates, chosen per joint with `Structure.stiffen(i, s)`; `stiffenersThatFit(i, recipes)` lists them). A tile may stand in for another joint's square or turn plate. Read `knowledge/structures/stiffening-plates/` first. The longer plates and `SquarePlate` are left out (they lie over several joints).
- Run 22: `FlatPlate` (TWO, THREE, L, T, X; flush, from `SimplePlates.plate`; 16 mm grid only), `Structure.addPlate`/`plates()` (parts named "plate k: ..."), `JointRecipes.flatPlateParts`, and `PlateChooser` (`candidates()`, `collisions()`, `choose()` → `Choice` with `bare` joints and `applyTo(structure)`). Exact branch and bound with a clique bound and splitting into independent groups. Cost: cross 3 s, 3×3 grid of cubes ~9 s, 4×4 grid did not finish in 14 min — do not tune it without a real structure that is slow. Facts: `knowledge/structures/stiffening-plates/plate-chooser/`. Tests: `FlatPlateTest`, `PlateChooserTest` (~25 s). Choices made for Tog (in run 22's report): the weights, no "another plate meets the corner" exception (run 22's `FlatPlate2` was replaced by the printed `LongPlate2` in run 25).
- Run 23: the axle (`Structure.axles()`, one per line of bearing joints on one axis, parts named "axle k: ..."; `JointRecipes.axleParts`, `axleLength`; `JointRule` mates head and snap lip with bearing faces; `jointProblems` reports no hole through, no whole length, a far face taken by a joint, a tile, or a part whose hole faces back across the half cell; such a line gets no axle). A newer axle with an older printed axle's number is `Axle11-newer`. `StructureFile` (text, one line per part/joint/stiffener/plate; no quarter turn) and `PartCatalogue` (bars, braces, `PrinterStand` by name). `PrinterStandStructure` (12-long uprights; `main` chooses plates and writes the file, ~1 min). The overlap check skips pairs whose bounding boxes are apart (`ShapeCheck.boundingBox`). Facts: `knowledge/structures/` (sections "The axle", "Saving"), `printer-stand/`, proofs in `proofs/axle-and-file/`.
- Run 25: `FlatPlate.Shape` gains the printed TWO (`LongPlate2`, replacing `FlatPlate2`), SQUARE (`SquarePlate`), LONG_EL (`LongPlate2_el`) and SIDE_CORNER (`SideCornerPlate2x2`), each from its `PlatesOld` generator; a plate stores its shape (also in the file: `plate LONG_EL ...`; a line without a shape reads as the first shape with its tiles). The 4 mm ends only where they lie over a part's face. Rule 2 relaxed for a filled cell whose four in-plane neighbours pass (only the square's centre uses it). Score: joints, sides, fewest not-printed plates, weight (TWO 1, LONG_EL 2, SIDE_CORNER 3, SQUARE 4). `LongPlate3_el`/`4_el` not offered. Stand: 124 plates (38 SQUARE, 48 LONG_EL, 30 TWO, 4 SIDE_CORNER, 4 L), 236 base clickers, 16 foot joints still bare; `main` ~106 s. Full verify: 671 tests green (plus the new `StructureFileTest` round trip, run alone).
- Known limit (run 23's third review): a part merely named like a catalogue part is saved under that name and read back as the catalogue's part.
- Tests (`structure/`, 348, a few minutes: `-Dtest='org.abstractica.smartcubes.structure.*Test'`): `JointRecipesTest`, `BearingRecipeTest`, `StructureCheckTest`, `OverlapTest`, `RotationAndPlacementTest`, `TurningLoopsTest`, `PartsListTest`, `StiffenerTest`, `FlatPlateTest`, `PlateChooserTest`, `AxleTest`, `StructureFileTest`, `PrinterStandStructureTest`. Facts and what was broken on purpose: `knowledge/structures/proofs/`.
- Nit left: two assertions in `JointRecipesTest` (around line 168) that cannot fail.
- Lessons (run 27): five reviews were needed on the add click; a click on a printed bar lands on chamfers, dimples and hole walls, so test clicks 1 mm from every edge and into holes, not at cell centres. Answers to the page should carry no memory of what was sent (a reload forgets it).
- Lessons: a phase waiting on Tog holds back every later phase; a run's handoff cannot open that gate. `decide` and the pages answer records on `main` only: a record on a branch that does not merge cannot be ruled, so land it by its own pull request before ending `blocked`. Tog may rule just after a run starts: `git fetch` before concluding nothing is ruled. When breaking code on purpose, restore with a saved copy, not `git checkout -- file`: that also wipes the file's uncommitted edits (run 23 lost and redid one).

## Open decision records (Tog's)

- `decisions/2026-12-15-should-a-plate-that-takes-the-place.md` — proposed (low, blocks nothing): should a plate standing in for several joints' own small plates count as stiffening them? "Yes" (recommended, 80) gives the stand's feet their second SquarePlate (on the foot's faces; it spans no joint today, so it is never a candidate).

## Phase 9 so far (runs 26–29)

- `editor/` beside `SmartCubes/`, under a root aggregator `pom.xml` (modules only; `SmartCubes/pom.xml` unchanged and has no parent). Classes: `EditorServer` (routes `/`, `/api/structure`, `/api/mesh/{id}`; `start(port)`, port 0 = free), `EditorStructure` (loads at resolution 32, mesh id = MadePart name, GLBs made once at load), `PartMatrix` (column-major 4×4 = lift, then rotation, then quarter·offset, as `PlacedPart.solid`), `TriangleMesh` (through a temp binary STL: JavaCSG has no public triangle access), `GlbWriter`. Page: `editor/src/main/resources/web/` (`index.html`, `app.js`, `three/` r128 + OrbitControls + GLTFLoader + LICENSE, sha256 equal to unpkg `three@0.128.0`), one `InstancedMesh` per shape, Z up.
- Build and test from the root: `mvn -q -o install -pl SmartCubes -DskipTests` (again after any change under `SmartCubes/src` — the editor builds against `~/.m2`'s copy), then `mvn -o verify -pl editor` (27 tests, ~45 s). A plain `mvn verify` at the root also runs SmartCubes' 20-minute suite. Run: see `editor/README.md` (plain `java`, `localhost:7070`).
- Run 27: `EditorStructure` is the editing session (structure + undo stack of `Structure`s; `add`/`turn`/`remove`/`undo` → `Change`; `checkAll`); routes `POST /api/add|turn|remove|undo`, `GET /api/check`. Add finds the face where the view ray enters the clicked bar's bounding box and clamps the cell to the bar (two reviews found the hole-wall and edge cases); only against `Cube…` parts. How each click works: `knowledge/editor/clicks/`.
- Driving the page: `node tools/pictures/editor-clicks.mjs` against a freshly started server (it keeps edits: a second run on the same server fails because the first run's bar hides the upright).
- Headless picture: Playwright's `chrome-headless-shell` in `~/.cache/ms-playwright/` with `--use-angle=swiftshader --enable-unsafe-swiftshader --screenshot=... --virtual-time-budget=20000`.
- Run 28: `EditorStructure.join(a, b, kind, pointA, pointB)` (places from the parts' `HOLE` points; of several, nearest the clicks; faces with a joint skipped; b turns), `unjoin(jointPartName)`, `save()`, `partsList()`; routes `POST /api/join|unjoin|save`, `GET /api/parts`. Page: shift-click = second part (pink), keys F/T/B, Delete on a joint part, Ctrl+S, Parts list. Editor tests: 38 (`JoiningTest` new). Joints in neighbouring cells between the same bars collide (square plates wider than a cell); two cells apart they fit.
- **Saving over `SmartCubes/structures/printer-stand.txt` turns SmartCubes' `mvn verify` red** (`PrinterStandStructureTest` pins it). Run the editor and the driver on a copy (`/tmp/stand-copy.txt`, port 7071).
- Run 29: `EditorStructure.choosePlates()` (→ `PlatesChange {change, added, leftOut, bare}`), `stiffen(name)`, `removePlate(name)`, stiffener removal through `unjoin` (told apart by rebuilding the joint without each stiffener), `printFiles(folder)` / `defaultPrintFolder()`; routes `POST /api/plates|stiffen|unplate|print`. Save atomic, keeps leading `#` lines, the file's permissions, and follows a link. A `before("/api/*")` guard: Host must be localhost/127.0.0.1/[::1], and an Origin, if any, the same host and port. Editor tests: 51 (`PlatesTest` new). Driver: `node tools/pictures/editor-plates.mjs` against `EditorServer /tmp/cross.txt 7071` (copy of `tools/pictures/editor-plates-cross.txt`; the file must be named `cross.txt`, the driver checks `print/cross`); delete `editor/print/` after.
- Choose plates on the saved stand: 20 s, adds nothing, names the 16 foot joints bare (the feet record); from bare about 2 min; it holds the session lock, no cancel.
- Nits left from run 29's reviews: the Host check is unit-tested only (`isLocal`), not over HTTP (Java's HttpClient will not set Host); the editor's own second-plate guard (`leftOut`) never fires in tests; a link into FinalParts that points nowhere answers 500 not 400; `parts.txt` is written through a link if one sits in the folder (library's `PartsList.save`); printing again leaves stale STLs; JoiningTest's permissions test assumes POSIX; the guard accepts [::1] though the server listens on IPv4 only; a GET without Origin from another site passes (it can read nothing; `/api/check` costs 10 s).
- Optional nit: no unit test pins that -0.0 and 0.0 are one vertex (`TriangleMesh`).

## Later questions, Tog's, not yet records

- Session dfda3a33 (2026-12-14/15, Tog in conversation) drew a private ideas page outside the repo: https://claude.ai/artifact/45KL2V4rXKpCakSm4EtuJe. It has a steerable buggy, a filament rack, a desk arm, a Ferris wheel, a gear demo, a 37 mm motor brick and 80–240 mm wheels. Its code is in `~/incoming/buggy/`, and `~/incoming/3DPrinterStand.jpg` is Tog's photo (never commit it). Tog asked whether a frame could hold two P1S printers one above the other. Claude suggested about 47 × 54 × 107 cm, fastened to the wall, and Tog has not said whether to model it. Tog's plate rules from that session: `knowledge/structures/stiffening-plates/`.

- A stronger axle lock (the lock insert deforms under turning force). Likely weak links, from the code: the 1 mm keyway, the 1.4 mm cross key.
- An 8 mm grid on a 0.2 mm nozzle, after a test print (also decides `SimplePlates`' scale gap).

## Next run's scope

The editor now does everything PLAN phase 9 lists; its "done" is Tog building the printer stand in it.

1. If Tog rules on the feet record, carry it out (a tile standing in for a fixed joint's own plate counts as plating that joint; the editor's bare-joint count and `PlateChooser`'s would then agree; regenerate the stand by `PrinterStandStructure`'s `main`).
2. If Tog answers any "decided on your behalf" of runs 25, 28 or 29, carry it out.
3. Adding against braces and feet (needs the parts' own cells; `joinPlaces` shows the points-based way).
4. Choose plates near a click, or cancellable, if it proves slow on a real structure (do not tune `PlateChooser` itself without one).
5. Run 29's nits (above), small ones first.

Facts:
- The core parts' features are axis-aligned on a 4 mm lattice. The bearing parts are fixed millimetres and sit off it in z.
- Joins to bought things are out of phase 7: the motors' shafts, bolts, the servo's spline and 22 mm bearing, and the printer's foot. The 16 mm thrust bearing is the exception: `BBDummy` stands in for it.
- The CLICKER_TIP probe expects the clicker's own flange behind the tip.
- JavaCSG: `sphere3D` and `cylinder3D` take a diameter; `box3D(…, false)` is centred in x and y.

Also open for Tog (from run 4's report): csgworkshop's overview page 3D views (another repo).
