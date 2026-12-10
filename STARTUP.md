# STARTUP — 3dcubes

Handoff from run 7 (2026-12-10; run 6 built phase 6, run 7 wrote phase 7's model record). Read `PLAN.md`, `tools/autopilot/GOALS.md` and `tools/autopilot/DELEGATION.md` first.

## Where it stands

- Phases 1–6 are done: generate and compare, pin, the two bugs, README with pictures, STL files out of git, **Manifold**.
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

- `decisions/2026-12-10-how-should-a-smartcubes-part-declare-where.md` (run 7): **the connection model — phase 7 waits on it.** Recommended A: a connection point = kind + position (mm, part's as-used frame, 4 mm lattice) + one of six axis directions + turn rule (free / 90° / 180° / fixed), declared by the code that cuts the feature (`Features` helpers return shape and point together); a Part = name, shape, points, print turn; tests: probe shapes fit each declared point with material around it, and lattice scans find no undeclared hollow feature or ball (clicker and axle ends: checked only where declared); axles are lines (they slide; old axle lengths 8n + 17.2 are off the lattice). Under A, `PlatesOld` (the live plate generator) is refactored too; the ten parts from `BBAxlesAndPlatesOld` get hand-written points (a proposal, not a ruling); `PlateOfCorners`, `TTMotorBrick` and `ServoBrick` (several pieces laid out for print) count as several parts; joins to bought things (motors, bolts and nuts, the servo's 22 mm bearing, the printer) proposed out of phase 7, while the 16 mm bearing's seats and wheel–tyre (both printed) stay in — that narrowing is part of the ruling; name plates need a before/after check (not pinned). Under A every refactoring step needs a before/after shape check (the record promises it). B (separate list) carries the same point model; the trade is single source vs. untouched generators. Confidence 78.
- `decisions/2026-12-10-smartcubes-now-needs-java-22-to-run.md`: raise the pom's Java to 22 (recommended).
- `decisions/2026-12-10-the-printer-name-plate-text-comes-out-in.md`: accept JetBrains Mono and pin the 11 texts (recommended), or work to get Consolas back. If ruled "pin": `Baseline pin-code` for the 11 paths, remove them from `NotPinned`, update `PinCoverageTest`'s expectation of exactly five code pins.
- `decisions/2026-12-10-should-smartcubes-move-to-cmdline-v0-1-1-the.md`: delete the CmdLine copy (recommended); then `Generate.setUpOpenSCAD` goes too, the comparison needs OpenSCAD on PATH, and `NoOpenSCADTest`'s second test must hide OpenSCAD another way (it relies on the copy's `OPENSCAD` lookup).
- `decisions/2026-12-10-what-should-happen-to-the-21-bambu.md`: the `.3mf` print projects (recommend: keep in git).
- `decisions/2026-12-10-should-the-git-history-be-rewritten-so.md`: rewrite history (recommend: leave it).

Only the first blocks anything (phase 7).

## Next run's scope

Carry out any ruled record first. If the connection record is ruled A: bars (`BasicBricks.basicBrick`) and clickers end to end only — the Part type, `Features` returning shape and point together, the probe test and the lattice-scan test for those parts, and a before/after check that every part (all 91 plus the unpinned instances and `SimplePlates`) is the same shape, by `Backends`' symmetric-difference method with zero tolerance, not its 0.5 % (zero difference; the pins alone miss a moved hole) — then a pull request and stop, so Tog sees the shape before it spreads (the recommendation promised this). If ruled otherwise, carry out what he ruled. If not ruled, only housekeeping: end `blocked — waits on decisions/2026-12-10-how-should-a-smartcubes-part-declare-where.md`.

Facts for phase 7 found in run 7: in the core parts (bars, braces, plates, clickers, bearing plates) every hole, pocket, dimple and ball is axis-aligned on a 4 mm lattice across its face (bearing-plate balls at z = 3.4); motor bricks, servo brick, printer stand and the motor adapters have off-lattice joins to bought things (TT brick bolts 6 mm either side of its centre line — ±14/±26 in the print layout, a 22 mm bearing in the servo brick, the foot recess), proposed out of phase 7 scope; the tyre is printed and stays in (off-lattice, round fit); more kinds: axle hole free/locking (`BBAxlesAndPlates` 163-177), `BBPlate`'s cross recess and the cross key; `TTMotorBrick` and `ServoBrick` are several pieces laid out for print, like `PlateOfCorners`; cross-brace holes sit at cell centres (12 + 16a, 12 + 16b); bar hole = 2n+1 stacked 8 mm click sections (ridge at 3–5 mm of each), cell centres at 12 + 16i, dimples at 4 + 16i on every face; plate pockets are `doubleClickerBaseCutout` (cross of two 7 mm slots: quarter turns; every non-round plate) or `roundClickerBaseCutout` (free turn: `TurnPlate` and the corner plates via `PlatesOld.tile(true)`); `clickerBaseCutout` (one slot) is unused alone; SmartCubes already has `base/Part` (name + `getGeometry`), used by the plate `instances/` and the motor bricks; CSGBlox (`/home/tog/Development/GitHub/csgblox`) has no connections — Part = name + view + print geometry, Assembly = transform tree.

Also open for Tog (from run 4's report): csgworkshop's overview page 3D views (another repo, csgworkshop not a registered project).
