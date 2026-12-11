# STARTUP — 3dcubes

Handoff from run 8 (2026-12-11; phase 7's first step: bars and clickers declare their connection points; pull request left open for Tog). Read `PLAN.md`, `tools/autopilot/GOALS.md` and `tools/autopilot/DELEGATION.md` first.

## Where it stands

- Phases 1–6 are done: generate and compare, pin, the two bugs, README with pictures, STL files out of git, **Manifold**.
- **Phase 7 (run 8, branch `autopilot-run-8`, PR open for Tog's review — not merged):** Tog ruled A. Model in `base/connection/` (`ConnectionPoint` = `Kind` + position + `Direction` + `Turn`; `Feature` = shape + points, moved together) and `base/MadePart` (name, shape, points, print turn). Built for `BasicBricks.bar` and `Clickers` only; `Generate` makes those parts from `printShape()`. Tests in `src/test/.../base/connection/` (probes, lattice scan, `ProbesCanFailTest`); suite now 139 tests, ~2 min. `baseline/ShapeCheck save|compare` (110 parts, zero tolerance; all the same bytes in run 8). Details and the scan's limits: `knowledge/connections/`. Pictures: `tools/pictures/points.py` → `docs/pictures/phase-7/`.
- **Phase 6:** `SmartCubes/pom.xml` pins JavaCSG to `main` at commit `350693f` through JitPack (built there with JDK 22; cached in `~/.m2`). Manifold is the backend, called in-process from a native library bundled in the JavaCSG jar. Surefire runs with `--enable-native-access=ALL-UNNAMED` (a literal `<argLine>`, so `-DargLine=…` on the command line does **not** add to it). JavaCSG `main` is Java 22 bytecode: SmartCubes runs on Java 22+ only; the pom still says 21 (record below). This machine has JDK 25.
- **No STL is in the tree.** All 92 that were are byte for byte in the GitHub release `printed-baseline-2026-12` (zip + `SHA256SUMS.txt`; unzip at the repo root, `*.stl` there is ignored). `gh release download printed-baseline-2026-12 -R abstractica-org/3DCubes` fetches it.
- From `SmartCubes/`: `mvn -q -o verify` runs 105 tests in about a minute and needs **no OpenSCAD** (proven in run 6 by moving `~/.local/opt/openscad` aside):
  - `PinnedPartsTest`: 80 parts against `baseline/parts.tsv` (printed numbers) or, for the five bearing parts, `baseline/code-pins.tsv` (today's code, Tog's ruling);
  - `NoOpenSCADTest`, `BackendsTest` (phase 6), `PinCoverageTest`, `PlateInstancesTest`, `MeasureTest`.
- `NotPinned` holds only the 11 name-plate texts (font record). Adding a path there takes a test away (Tog's call).
- Generate (Manifold, into `build/parts/`):
  `mvn -q -o compile org.codehaus.mojo:exec-maven-plugin:3.5.0:java -Dexec.mainClass=org.abstractica.smartcubes.Generate [-Dexec.args="[--backend openscad] [<path substring>|--list]"]`.
  `--backend openscad` writes `build/parts-openscad/` and needs OpenSCAD (found at `~/.local/opt/openscad/openscad` through the CmdLine copy). Then `-Dexec.mainClass=org.abstractica.smartcubes.baseline.Backends` writes `baseline/backends.tsv`: run 6 found all 91 agree (69 the same solid, only triangulated differently; 22 name-plate parts within 0.09 %). Re-run both whenever JavaCSG is updated. The short `exec:java` fails offline.
- The name-plate lettering is now JavaCSG's bundled JetBrains Mono Bold (printed: Consolas). Pictures in `docs/pictures/phase-6/`; how they were made is in `SmartCubes/baseline/README.md`, phase 6 section.
- Pictures of the catalogue: `python3 tools/pictures/render.py [--from DIR] [--out DIR]` (still uses OpenSCAD to draw; its own Xvfb on :97). Kill Xvfb by pid, never `pkill -f 'Xvfb :97'` (it matches the calling shell).
- The demo `main`s in `BasicBricks` and `CrossBricks` still `saveSTL` into `FinalParts/` (git-ignored, so a stray run goes unseen).
- README is at ~385 of 400 words. `knowledge/_index.md` is at ~916 words (`kt check` warns past 800).
- `CLAUDE.md`'s rule "Committed STLs are the baseline" is stale since phase 5 (the baseline is the release plus `parts.tsv`); it is Tog's file to change — noted in run 6's report.
- Session logs are git-ignored here (public repo); crystallized markers live only on disk.

## Open decision records (Tog's)

- `decisions/2026-12-11-should-a-connection-point-s-turn-rule-describe.md` (run 8): turn rule = the feature's own symmetry (as built, recommended 85) or the whole joint (the ruled record's wording). Blocks nothing; if never ruled the symmetry meaning stays.
- `decisions/2026-12-10-smartcubes-now-needs-java-22-to-run.md`: raise the pom's Java to 22 (recommended).
- `decisions/2026-12-10-the-printer-name-plate-text-comes-out-in.md`: accept JetBrains Mono and pin the 11 texts (recommended), or work to get Consolas back. If ruled "pin": `Baseline pin-code` for the 11 paths, remove them from `NotPinned`, update `PinCoverageTest`'s expectation of exactly five code pins.
- `decisions/2026-12-10-should-smartcubes-move-to-cmdline-v0-1-1-the.md`: delete the CmdLine copy (recommended); then `Generate.setUpOpenSCAD` goes too, the comparison needs OpenSCAD on PATH, and `NoOpenSCADTest`'s second test must hide OpenSCAD another way.
- `decisions/2026-12-10-what-should-happen-to-the-21-bambu.md`: the `.3mf` print projects (recommend: keep in git).

Done in run 8: the connection-model record (A) and the history record (left as is; README has the `--filter=blob:none` line).

## Next run's scope

Step 0 finds `autopilot-run-8` unmerged if Tog has not merged it: read the PR and its comments. If Tog asked for changes, make them on that branch (ShapeCheck again, fresh review) and stop at the PR again. If the PR is still simply waiting, do not spread phase 7 further — only housekeeping and ruled records; end `blocked — pull request … waits for your review`. Once merged: the next family, with ShapeCheck before/after (`save` in a worktree of main, `save` on the branch, `compare`): the diagonal braces (`CrossBricks`; their 45° holes need the scan extended or a stated limit — `Direction.of` throws on non-axis directions by design) and the plates (`PlatesOld`, `SimplePlates`, `instances/`: pocket kinds cross/round, balls, and a ball scan). One family per PR. Carry out any ruling first.

Facts for phase 7 (runs 7–8): core parts' features are axis-aligned on a 4 mm lattice (bearing-plate balls at z = 3.4); joins to bought things (motors, bolts, the servo's 22 mm bearing, the printer foot) are out of phase 7; the tyre and the 16 mm bearing seats are in; more kinds to come: clicker-base pockets (cross = `doubleClickerBaseCutout`, round = `roundClickerBaseCutout`), balls, bearing seats, axle ends (lines), axle holes free/locking (`BBAxlesAndPlates` 163-177), `BBPlate`'s cross recess and key, tyre on rim; `PlateOfCorners`, `TTMotorBrick`, `ServoBrick` are several parts in one print layout; cross-brace holes at cell centres (12 + 16a, 12 + 16b); the CLICKER_TIP probe expects the clicker's own flange behind the tip, so the motor adapters' tips need their own probe; ten bearing parts come from `BBAxlesAndPlatesOld` (record: leave that code, write their points by hand — a proposal). JavaCSG facts: `sphere3D` and `cylinder3D` take a diameter; `box3D(…, false)` is centred in x and y; in-process volume is `((JavaCSGBaseManifoldImpl.Geometry3DImpl) g).getManifold().volume()` (`ShapeCheck.volume`).

Also open for Tog (from run 4's report): csgworkshop's overview page 3D views (another repo).
