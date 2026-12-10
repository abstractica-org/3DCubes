# STARTUP — 3dcubes

Handoff from run 5 (2026-12-10). Read `PLAN.md`, `tools/autopilot/GOALS.md` and `tools/autopilot/DELEGATION.md` first.

## Where it stands

- Phases 1 (generate and compare), 2 (pin), 3 (the two bugs), 4 (README with pictures) and 5 (STL files out of git) are done.
- **No STL is in the tree.** All 92 that were (91 parts + an empty stray in `out/html/`) are byte for byte in the GitHub release `printed-baseline-2026-12` (tag on 4396d52): `smartcubes-printed-baseline-2026-12.zip` (paths from the repo root) and `SHA256SUMS.txt`. Unzip at the repo root to get them back; `.gitignore` ignores `SmartCubes/FinalParts/**/*.stl` and `SmartCubes/out/html/*.stl`. `FinalParts/` now holds only the 21 `.3mf` print projects.
- From `SmartCubes/`: `mvn -q -o verify` runs 102 tests in about a minute, with no STL present (needs OpenSCAD, found at `~/.local/opt/openscad/openscad`):
  - `PinnedPartsTest`: 80 parts, generated into `target/test-parts/` and judged by `Baseline.judge` against `baseline/parts.tsv` (the printed files' numbers) — or, for the five bearing parts (Axle5/9/13, BBDummy, BBSpacer), against `baseline/code-pins.tsv` (today's code, by Tog's ruling);
  - `PinCoverageTest`, `PlateInstancesTest` (14 fixed-size plates), `MeasureTest`.
- `NotPinned` holds only the 11 name-plate texts (font record). Adding a path there takes a test away (Tog's call).
- `Baseline compare` reads the printed numbers from `parts.tsv`; `Baseline parts` (rewrites `parts.tsv`) needs the release unzipped and says so.
- Pictures: `python3 tools/pictures/render.py [--from DIR] [--out DIR]` (repo root, ~35 s, its own Xvfb on :97). Default source is `SmartCubes/build/parts/` (run `Generate` first); `--from SmartCubes/FinalParts` with the release unzipped reproduces the committed PNGs byte for byte. The committed PNGs are from the printed files.
- Generate:
  `mvn -q -o compile org.codehaus.mojo:exec-maven-plugin:3.5.0:java -Dexec.mainClass=org.abstractica.smartcubes.Generate [-Dexec.args=<path substring>|--list]`.
  The short `exec:java` fails offline. The pom has JUnit 5.11.4 and Surefire 3.5.2; any other pom change is Tog's — except the plan's move to JavaCSG `main` (phase 6).
- The demo `main`s in `BasicBricks` and `CrossBricks` still `saveSTL` into `FinalParts/`; that output is now git-ignored, so a stray run goes unseen.
- The repo has two public forks (kotteletfisk, veronikaMinddal, April 2024) and 4 stars.
- README is at ~380 of 400 words and may have no extra `##` sections (`kt check` fails it). `knowledge/_index.md` is at ~800 words.
- Session logs are git-ignored here (public repo); crystallized markers live only on disk.

## Open decision records (Tog's)

- `decisions/2026-12-10-what-should-happen-to-the-21-bambu.md`: the `.3mf` print projects (recommend: keep in git).
- `decisions/2026-12-10-should-the-git-history-be-rewritten-so.md`: rewrite history to shrink the clone (recommend: leave it; if ruled so, add the `git clone --filter=blob:none` line to the README).
- `decisions/2026-12-10-the-printer-name-plate-text-comes-out-in.md`: name-plate font (Consolas).
- `decisions/2026-12-10-should-smartcubes-move-to-cmdline-v0-1-1-the.md`: keep the CmdLine copy until phase 6, or pin v0.1.1.

None blocks phase 6.

## Next run's scope

Phase 6: Manifold. Read PLAN.md's phase 6 and the delegation word for word first. JavaCSG from `main`, pinned by commit through JitPack (the delegation allows exactly this build change), Manifold as the backend; every part made on both backends and compared (the plan names csgworkshop's comparison harness — another repository: see what this repo can use or reproduce without changing csgworkshop); every difference explained; the baseline tests pass on Manifold; done when SmartCubes builds and tests with no OpenSCAD installed. The CmdLine copy goes away with it (and its decision record then needs a `## Done` or a note). Check whether JitPack builds JavaCSG `main` offline-cacheably before committing to the approach; a phase this size may need more than one run — leave it on the branch at a merge-worthy point.

Also open for Tog (from run 4's report): csgworkshop's overview page 3D views (another repo, csgworkshop not a registered project).
