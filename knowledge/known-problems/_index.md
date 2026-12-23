---
type: project-node
summary: "Open when a part, the build or a tool behaves oddly — what the 2026-12-10 survey and phases 1–6 found (bugs fixed, odd old designs kept on purpose, parts not reproduced, machine quirks) and how each stands."
verified: 2026-12-23
---

# Known problems (survey, 2026-12-10)

- `Plate8x1` built a 2×1 plate; fixed in phase 3 (2026-12-10), with a test that every fixed-size plate is as many cells as its name says.
- JavaCSG v1.6.0 could not save STL on Linux (CmdLine v0.1.0 split the OpenSCAD command); SmartCubes carried a fixed copy of `org.abstractica.cmdline.CmdLine` until Tog's ruling of 2026-12-11 deleted it (JavaCSG `main` brings the fixed v0.1.1). OpenSCAD on this machine is at `~/.local/opt/openscad/openscad`, not on PATH, so `Generate --backend openscad` (the backend comparison, its only use) runs with `PATH=~/.local/opt/openscad:$PATH`. That `openscad` is a launcher script needing `readlink` and `dirname`: under a bare PATH it fails even though it is found, so it cannot prove a hide-OpenSCAD test can fail — use a do-nothing stand-in.
- `axle(1)` threw. The committed `Axle1.stl` is made by `BBAxlesAndPlatesOld.axle(1)` (phase 1 finding); since phase 3, `BBAxlesAndPlates.axle(1, false)` returns exactly that, turned — 25.2 mm, longer than `axle(2)`, because the older axle counted length differently. A fix here reproduces the committed STL even when that keeps an odd old design; do not normalise it without a printed test.
- The STLs (367 MB, very fine resolution) are out of the tree, but still in history: a clone is about 131 MB; Tog ruled to leave the history as it is (2026-12-10), and `git clone --filter=blob:none` gives a small download. The release holds 92 files (91 parts and an empty stray from the viewer page) with `SHA256SUMS.txt`; downloaded back, all matched. The repo has two public forks (April 2024), so a rewrite would not reach every copy.
- `TTMotorBrick.stl` is `TTMotorBrick8x1x1Bolts`, not the plain brick (phase 1 finding).
- `BBAxlesAndPlatesOld` is not dead code (the survey says it is): it makes ten of the committed bearing parts.
- 16 committed parts are not reproduced by today's code: five bearing parts exported from code states never committed (the printed `BBSpacer` is 10 mm across, the code says 10.4), and the 11 name-plate texts, printed in the Windows font Consolas; JavaCSG `main` makes them in its bundled JetBrains Mono Bold. Tog ruled all 16 are pinned to what the code makes now (the five 2026-12-10, the texts 2026-12-11), so new prints of them follow the code. `SmartCubes/baseline/README.md` has the details.
- The group id is still `org.example`.
- OpenSCAD cannot write a PNG on this machine without a display ("Unable to obtain GL Context"), and `xvfb-run` fails (no `xauth`). Start `Xvfb :97 -screen 0 1280x1024x24 &` and run OpenSCAD with `DISPLAY=:97`; `tools/pictures/render.py` does it all (no PIL or ImageMagick here).
- `SimplePlates.generatePlate` ignores `scale`: its cell size, spacing, offsets and thickness are literal millimetres (only its pockets and balls, from `Features`, scale). Found by run 9's scale-0.5 point checks, which leave it out and say so. It makes only the `SimplePlates` demo, no printed part; fixing it changes geometry at other scales, so it waits for the grid-size decision (an 8 mm grid, after a test print).
- Stopping a hung `mvn verify` with `pkill -f`, or waiting on it with `pgrep -f`, matches every Maven build of this user, other projects' included (and your own command line, so a wait never ends). Find this run's process by its folder (`ps -o pid,lstart,args`) and kill that pid and its children (run 18).
- `MotorBrickConnectionsTest.servoBrick_latticeScan_…` has a limit of 600 s and passed it (829 s) in run 34's full `mvn -o verify` (676 of 677 green), with the editor suite, page drivers and reviewers running beside it; the class alone is green. Start the full suite when little else runs; do not change the limit.
- `mvn … ; grep` run in the background reports the grep's exit code, not Maven's: read the log.
