---
type: project-node
summary: "SmartCubes: a 3D-printed building system of 24 mm bars on a 16 mm grid, joined by split pins, generated with JavaCSG"
---

# 3dcubes

SmartCubes: a 3D-printed building system of 24 mm bars on a 16 mm grid, joined by split pins, generated with JavaCSG

It belongs to the CSG family in abstractica-org, coordinated by the private project `csgworkshop` (its `PLAN.md`, phase 3, and `survey/2026-12-10/building.md`, the full catalogue of parts).

## Where things are

- `SmartCubes/` — the live system, a Maven project (Java 22 since 2026-12-11, as JavaCSG `main` — pinned by commit `350693f` through JitPack — needs; Manifold backend in-process, no OpenSCAD needed since phase 6).
  - `src/main/java/org/abstractica/smartcubes/base/` — `Features` (clickers and every hole, dimple and ball feature), `bricks/` (`BasicBricks`, `CrossBricks`), `plates/` (`BasePlates`, `PlatesOld` — despite its name the generator of the committed plate STLs — `SimplePlates`, and 15 fixed-size `instances/`).
  - `.../scale1/` — ball bearings and axles (`BBAxlesAndPlates`), motor bricks (TT gear motor, MG996R servo); `.../wheels/`; `.../bambustuff/` — makerlab parts (printer-stand foot, printer name plates).
  - `src/main/java/org/abstractica/sourced/` — cut-out models of bought parts (motors, bolts and nuts).
  - `FinalParts/` — the Bambu Studio print projects (`.3mf`, 21), by kind. The 91 printed STLs left git in phase 5 (2026-12-10): byte for byte in the release `printed-baseline-2026-12` (unzip at the repo root; `*.stl` there is ignored), made on demand by `Generate`.
  - `out/html/` — an old STL viewer page (three.js, MIT-licensed copies in `deps/`); its sample STL is in the release.
- `docs/parts.md` — the catalogue: every part, its size, which file to print; pictures by `tools/pictures/render.py` (from `build/parts/`, or `--from SmartCubes/FinalParts`).
- FunWithCubes — three earlier tries (32, 8 and 6 mm units), superseded 2023-10-24; removed from `main` by Tog's ruling (2026-12-10), kept at the tag `funwithcubes-final`.
- `decisions/` — decision records for the owner; the open ones are listed in `STARTUP.md`.
- `connections/` — phase 7's connection points: the model, the probes, the before/after shape check.

## Shape

Square bars 24 mm thick on a 16 mm grid (an n-long bar is 16·n + 8 mm), with an 11 mm hole along all three axes in every cell and 4 mm dimples at the grid corners. Split snap pins (clickers, 9 mm) join parts; 4 mm plates whose balls seat in the dimples stop parts turning. 8 mm axles turn in 16 mm ball bearings. Every dimension takes a `scale` argument; the code always passes 1.0. Every class has its own `main` that views one part; only `BasicBricks` and `CrossBricks` write files (paths relative to `SmartCubes/`). Most committed STLs were exported by hand from the OpenSCAD view. Since phase 1, `org.abstractica.smartcubes.Generate` makes every one of them into `build/parts/`, and `SmartCubes/baseline/` holds their numbers and the comparison (README there). Since phase 2, `mvn -o verify` (since phase 6 no OpenSCAD; 150 tests in about 2 minutes since phase 7) pins all 91 parts: the 75 that agree against `baseline/parts.tsv` (the printed files' numbers), and 16 against `baseline/code-pins.tsv` (today's code): the five bearing parts (Tog's ruling, 2026-12-10) and the 11 name-plate texts (2026-12-11). The pins compare only volume, area and bounding box, so a hole cut 4 mm off its place still passes: a refactoring of how features are placed needs a before/after shape check with zero difference (run 7). Since phase 6, `Generate --backend openscad` and `Backends` compare the two backends (`baseline/backends.tsv`: all 91 agree).

## Known problems (survey, 2026-12-10)

- `Plate8x1` built a 2×1 plate; fixed in phase 3 (2026-12-10), with a test that every fixed-size plate is as many cells as its name says.
- JavaCSG v1.6.0 could not save STL on Linux (CmdLine v0.1.0 split the OpenSCAD command); SmartCubes carried a fixed copy of `org.abstractica.cmdline.CmdLine` until Tog's ruling of 2026-12-11 deleted it (JavaCSG `main` brings the fixed v0.1.1). OpenSCAD on this machine is at `~/.local/opt/openscad/openscad`, not on PATH, so `Generate --backend openscad` (the backend comparison, its only use) runs with `PATH=~/.local/opt/openscad:$PATH`. That `openscad` is a launcher script needing `readlink` and `dirname`: under a bare PATH it fails even though it is found, so it cannot prove a hide-OpenSCAD test can fail — use a do-nothing stand-in.
- `axle(1)` threw. The committed `Axle1.stl` is made by `BBAxlesAndPlatesOld.axle(1)` (phase 1 finding); since phase 3, `BBAxlesAndPlates.axle(1, false)` returns exactly that, turned — 25.2 mm, longer than `axle(2)`, because the older axle counted length differently. A fix here reproduces the committed STL even when that keeps an odd old design; do not normalise it without a printed test.
- The STLs (367 MB, very fine resolution) are out of the tree, but still in history: a clone is about 131 MB; Tog ruled to leave the history as it is (2026-12-10), and `git clone --filter=blob:none` gives a small download. The release holds 92 files (91 parts and an empty stray from the viewer page) with `SHA256SUMS.txt`; downloaded back, all matched. The repo has two public forks (April 2024), so a rewrite would not reach every copy.
- `TTMotorBrick.stl` is `TTMotorBrick8x1x1Bolts`, not the plain brick (phase 1 finding).
- `BBAxlesAndPlatesOld` is not dead code (the survey says it is): it makes ten of the committed bearing parts.
- 16 committed parts are not reproduced by today's code: five bearing parts exported from code states never committed (the printed `BBSpacer` is 10 mm across, the code says 10.4), and the 11 name-plate texts, printed in the Windows font Consolas; JavaCSG `main` makes them in its bundled JetBrains Mono Bold. Tog ruled all 16 are pinned to what the code makes now (the five 2026-12-10, the texts 2026-12-11), so new prints of them follow the code. `SmartCubes/baseline/README.md` has the details.
- The group id is still `org.example`.
- OpenSCAD cannot write a PNG on this machine without a display ("Unable to obtain GL Context"), and `xvfb-run` fails (no `xauth`). Start `Xvfb :97 -screen 0 1280x1024x24 &` and run OpenSCAD with `DISPLAY=:97`; `tools/pictures/render.py` does it all (no PIL or ImageMagick here).

This tree holds what is learned about the system as work proceeds; the survey is the starting point.
