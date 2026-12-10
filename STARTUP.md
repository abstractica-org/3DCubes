# STARTUP — 3dcubes

Handoff from run 6 (2026-12-10). Read `PLAN.md`, `tools/autopilot/GOALS.md` and `tools/autopilot/DELEGATION.md` first.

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
- README is at ~385 of 400 words. `knowledge/_index.md` is at ~885 words (`kt check` warns past 800).
- `CLAUDE.md`'s rule "Committed STLs are the baseline" is stale since phase 5 (the baseline is the release plus `parts.tsv`); it is Tog's file to change — noted in run 6's report.
- Session logs are git-ignored here (public repo); crystallized markers live only on disk.

## Open decision records (Tog's)

- `decisions/2026-12-10-smartcubes-now-needs-java-22-to-run.md`: raise the pom's Java to 22 (recommended).
- `decisions/2026-12-10-the-printer-name-plate-text-comes-out-in.md`: accept JetBrains Mono and pin the 11 texts (recommended), or work to get Consolas back. If ruled "pin": `Baseline pin-code` for the 11 paths, remove them from `NotPinned`, update `PinCoverageTest`'s expectation of exactly five code pins.
- `decisions/2026-12-10-should-smartcubes-move-to-cmdline-v0-1-1-the.md`: delete the CmdLine copy (recommended); then `Generate.setUpOpenSCAD` goes too, the comparison needs OpenSCAD on PATH, and `NoOpenSCADTest`'s second test must hide OpenSCAD another way (it relies on the copy's `OPENSCAD` lookup).
- `decisions/2026-12-10-what-should-happen-to-the-21-bambu.md`: the `.3mf` print projects (recommend: keep in git).
- `decisions/2026-12-10-should-the-git-history-be-rewritten-so.md`: rewrite history (recommend: leave it).

None blocks phase 7's first step.

## Next run's scope

Phase 7, first step only: the decision record on the part/connection model, which the plan says comes first and the delegation keeps for Tog. Read PLAN.md phase 7, CSGBlox's `Part`/`Assembly` (`/home/tog/Development/GitHub/csgblox`, the plan's first draft; read it, do not change it) and the SmartCubes features (`Features`, holes, dimples, balls, axle ends). Then write one record with `ask_decision`: what a connection point is (position, axis, kind), where the declarations live, how tests prove them against the geometry, with options and a recommendation. Then stop: `blocked — waits on decisions/<that record>`. Carry out any of the records above that Tog has ruled first.

Also open for Tog (from run 4's report): csgworkshop's overview page 3D views (another repo, csgworkshop not a registered project).
