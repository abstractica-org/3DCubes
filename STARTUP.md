# STARTUP — 3dcubes

Handoff from run 4 (2026-12-10). Read `PLAN.md`, `tools/autopilot/GOALS.md` and `tools/autopilot/DELEGATION.md` first.

## Where it stands

- Phases 1 (generate and compare), 2 (pin), 3 (the two bugs) and 4 (README with pictures) are done. The five-bearing-parts ruling is carried out.
- Pictures: `python3 tools/pictures/render.py` (repo root, ~35 s) renders one PNG per kind of part from `FinalParts/` STLs into `docs/pictures/parts/` (its own Xvfb on :97, crops in pure Python — no PIL/ImageMagick here); the part list is `KINDS` in the script. `docs/parts.md` is the hand-written catalogue of every committed file (sizes from `parts.tsv`). Both point at `FinalParts/` STLs: phase 5 must repoint them (e.g. at `build/parts/` after `Generate`). README is at ~395 of 400 words and may have no extra `##` sections (`kt check` fails it).
- Balls and dimples are 4 mm across (`Features.ballAddon`: `sphere3D(4)`, a diameter), not 8 as the survey says.
- From `SmartCubes/`: `mvn -q -o verify` runs 102 tests in about a minute (needs OpenSCAD, found at `~/.local/opt/openscad/openscad`):
  - `PinnedPartsTest`: 80 parts, generated into `target/test-parts/` and judged by `Baseline.judge` against `baseline/parts.tsv` (the printed files' numbers) — or, for the five bearing parts (Axle5/9/13, BBDummy, BBSpacer), against `baseline/code-pins.tsv` (today's code's numbers, by Tog's ruling; written by `Baseline pin-code <path>...`);
  - `PinCoverageTest`: `parts.tsv`, `Generate`, `NotPinned` and `code-pins.tsv` agree; code-pins is exactly the five ruled parts;
  - `PlateInstancesTest`: the 14 fixed-size plates are as many 16 mm cells as their names say;
  - `MeasureTest`: the measuring code.
- `NotPinned` now holds only the 11 name-plate texts (font record). Adding a path there takes a test away (Tog's call).
- `BBAxlesAndPlates.axle(1, false)` returns the older `BBAxlesAndPlatesOld.axle(1)`, turned — the committed `Axle1.stl` (25.2 mm, longer than `axle(2)`: the old design counted length differently). `axle(1, true)` still throws.
- Generate:
  `mvn -q -o compile org.codehaus.mojo:exec-maven-plugin:3.5.0:java -Dexec.mainClass=org.abstractica.smartcubes.Generate [-Dexec.args=<path substring>|--list]`.
  The short `exec:java` fails offline. The pom has JUnit 5.11.4 and Surefire 3.5.2; any other pom change is Tog's.
- Rendering pictures: OpenSCAD needs a display here. `Xvfb :97 -screen 0 1280x1024x24 &`, then `DISPLAY=:97 openscad -o x.png --imgsize=800,400 --viewall --autocenter --camera=0,0,0,55,0,25,0 --colorscheme=Tomorrow x.scad` with `x.scad` = `color("SteelBlue") import("part.stl");`. `xvfb-run` fails (no xauth). Kill the Xvfb afterwards. `--viewall` zooms each picture to fit, so sizes are not comparable between pictures.
- Session logs are git-ignored here (public repo); crystallized markers live only on disk.

## Open decision records (Tog's)

- `decisions/2026-12-10-the-printer-name-plate-text-comes-out-in.md`: name-plate font (Consolas).
- `decisions/2026-12-10-should-smartcubes-move-to-cmdline-v0-1-1-the.md`: keep the CmdLine copy until phase 6, or pin v0.1.1.

Neither blocks phase 4.

## Next run's scope

Phase 5: STL files out of git. Read PLAN.md's phase 5 and the delegation word for word first. Order: every committed STL kept outside git as a release asset ("printed baseline, 2026-12") — creating a GitHub release is outward-facing; the delegation allows the ruled phases "exactly as the plan states", so do it as stated and say so in the report — then remove them from the tree, ignore `*.stl` under `FinalParts/`, make tests and `Generate` work without them (the pinned tests compare against `baseline/parts.tsv`, not the files — check), repoint `render.py` and `docs/parts.md`. Two decision records go to Tog: the `.3mf` print projects (kept until he decides) and rewriting history. One phase per branch and PR.

Also open for Tog (from run 4's report): csgworkshop's overview page 3D views (another repo, csgworkshop not a registered project).
