---
type: project-node
summary: "SmartCubes: a 3D-printed building system of 24 mm bars on a 16 mm grid, joined by split pins, generated with JavaCSG"
---

# 3dcubes

SmartCubes: a 3D-printed building system of 24 mm bars on a 16 mm grid, joined by split pins, generated with JavaCSG

It belongs to the CSG family in abstractica-org, coordinated by the private project `csgworkshop` (its `PLAN.md`, phase 3, and `survey/2026-12-10/building.md`, the full catalogue of parts).

## Where things are

- `SmartCubes/` — the live system, a Maven project (Java 21, JavaCSG v1.6.0 from JitPack, which renders through OpenSCAD).
  - `src/main/java/org/abstractica/smartcubes/base/` — `Features` (clickers and every hole, dimple and ball feature), `bricks/` (`BasicBricks`, `CrossBricks`), `plates/` (`BasePlates`, `PlatesOld` — despite its name the generator of the committed plate STLs — `SimplePlates`, and 15 fixed-size `instances/`).
  - `.../scale1/` — ball bearings and axles (`BBAxlesAndPlates`), motor bricks (TT gear motor, MG996R servo); `.../wheels/`; `.../bambustuff/` — makerlab parts (printer-stand foot, printer name plates).
  - `src/main/java/org/abstractica/sourced/` — cut-out models of bought parts (motors, bolts and nuts).
  - `FinalParts/` — the committed STLs (91) and Bambu Studio print projects (`.3mf`, 21), by kind.
  - `docs/parts.md` (repo root) — the catalogue: every committed file, its size, what it is, its print projects.
  - `out/html/` — an old STL viewer page (three.js, MIT-licensed copies in `deps/`).
- FunWithCubes — three earlier tries at the cube idea (32, 8 and 6 mm units), superseded by SmartCubes on 2023-10-24. No longer a folder: removed from `main` by Tog's ruling (2026-12-10); its last state, which builds against JavaCSG v1.6.0, is the git tag `funwithcubes-final`.
- `decisions/` — decision records for the owner: the goals (done, carried out as `PLAN.md`), the autopilot delegation (done, in `tools/autopilot/DELEGATION.md`), the five bearing parts (ruled: pin the code, done), and two open from phase 1 — the name-plate font, and whether to replace the copied `CmdLine` class with upstream v0.1.1.

## Shape

Square bars 24 mm thick on a 16 mm grid (an n-long bar is 16·n + 8 mm), with an 11 mm hole along all three axes in every cell and 8 mm dimples at the grid corners. Split snap pins (clickers, 9 mm) join parts; 4 mm plates whose balls seat in the dimples stop parts turning. 8 mm axles turn in 16 mm ball bearings. Every dimension takes a `scale` argument; the code always passes 1.0. Every class has its own `main` that views one part; only `BasicBricks` and `CrossBricks` write files (paths relative to `SmartCubes/`). Most committed STLs were exported by hand from the OpenSCAD view. Since phase 1, `org.abstractica.smartcubes.Generate` makes every one of them into `build/parts/`, and `SmartCubes/baseline/` holds their numbers and the comparison (README there). Since phase 2, `mvn -o verify` (about a minute, needs OpenSCAD) pins 80 parts: the 75 that agree against `baseline/parts.tsv` (the printed files' numbers), and the five bearing parts against `baseline/code-pins.tsv` (today's code, by Tog's ruling of 2026-12-10); the 11 name-plate texts are listed in the test `NotPinned` with their decision record.

## Known problems (survey, 2026-12-10)

- `Plate8x1` built a 2×1 plate; fixed in phase 3 (2026-12-10), with a test that every fixed-size plate is as many cells as its name says.
- JavaCSG v1.6.0 cannot save STL on Linux as published (CmdLine v0.1.0 splits the OpenSCAD command); SmartCubes carries a fixed copy of `org.abstractica.cmdline.CmdLine` until phase 6. OpenSCAD on this machine is at `~/.local/opt/openscad/openscad`, not on PATH; `Generate` finds it.
- `axle(1)` threw. The committed `Axle1.stl` is made by `BBAxlesAndPlatesOld.axle(1)` (phase 1 finding); since phase 3, `BBAxlesAndPlates.axle(1, false)` returns exactly that, turned — 25.2 mm, longer than `axle(2)`, because the older axle counted length differently. A fix here reproduces the committed STL even when that keeps an odd old design; do not normalise it without a printed test.
- 422 MB of STL and 3MF files in git (very fine resolution; one plate file is 42 MB).
- `TTMotorBrick.stl` is `TTMotorBrick8x1x1Bolts`, not the plain brick (phase 1 finding).
- `BBAxlesAndPlatesOld` is not dead code (the survey says it is): it makes ten of the committed bearing parts.
- 16 committed parts are not reproduced by today's code: five bearing parts exported from code states never committed (the printed `BBSpacer` is 10 mm across, the code says 10.4), and the 11 name-plate texts, which need the Windows font Consolas. Tog ruled the five are pinned to what the code makes now (2026-12-10), so new prints of them follow the code; the font is an open decision record. `SmartCubes/baseline/README.md` has the details.
- The group id is still `org.example`.
- OpenSCAD cannot write a PNG on this machine without a display ("Unable to obtain GL Context"), and `xvfb-run` fails (no `xauth`). Start `Xvfb :97 -screen 0 1280x1024x24 &` and run OpenSCAD with `DISPLAY=:97` (how the phase-3 pictures were made, 2026-12-10). `tools/pictures/render.py` does this itself (its own Xvfb, crop in pure Python — there is no PIL or ImageMagick here) and makes the README's pictures, one per kind of part, into `docs/pictures/parts/`; before/after pictures of a changed part go in `docs/pictures/phase-<n>/`.
- The cardboard spool adapter, whose source was lost, was removed on 2026-12-10 (it never worked).

This tree holds what is learned about the system as work proceeds; the survey is the starting point.
