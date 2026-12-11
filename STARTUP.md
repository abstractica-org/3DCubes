# STARTUP — 3dcubes

Handoff from driven run 11 (2026-12-11, session 1ca77c3b): phase 7 for the bearing joint's parts merged. Read `PLAN.md` (especially "The model behind phases 7–9"), `tools/autopilot/GOALS.md`, `tools/autopilot/DELEGATION.md` and `tools/autopilot/runs/0011.md` first.

## Where it stands

- Phases 1–6 done. **Phase 7: bars, clickers (run 8), plates (run 9), diagonal braces (run 10) and the bearing joint (run 11) declare their points.**
  - Model: in `base/connection/` (`ConnectionPoint` = `Kind` + position + `Direction` + `Turn`; `Feature` = shape + points) and `base/MadePart`.
  - Thirteen kinds:
    - seven core kinds (`Probes.CORE_KINDS`): hole opening, dimple, clicker tip, clicker base, `CROSS_POCKET`, `ROUND_POCKET`, `BALL`;
    - six bearing kinds: `BEARING_SEAT` (point on the seat floor), `BEARING`, `INSERT_POCKET`, `INSERT_KEY`, `INSERT_BOSS`, `AXLE_HOLE` (FREE / FIXED / HALF by insert).
  - Bearing parts: `BBAxlesAndPlates.bbPlatePart`, `bbSimplePlatePart`, `bbPlateAxleFreePart`, `bbPlateAxleLockPart`. Old code left as it is, with hand-written points beside it: `BBAxlesAndPlatesOld.bbDummyPart`, `bbPlate2AxleLockPart`.
  - The bearing plates' ball points are on the face (z = 3.6), not at the ball centre (3.4).
  - Facts: `knowledge/connections/bearings/`.
- Proofs:
  - Probes per kind, and `ProbesCanFailTest`.
  - `Probes.scanLattice` with the core kinds on nine plates and two braces (braces without the clicker tip).
  - `Probes.scanPlanes` (lattice in x and y, chosen heights in z) on the six bearing parts, every kind.
  - The bearing kinds are also scanned on a sample (bar, square plate, corner plate, brace), where they find nothing.
  - A test keeps every kind in one of the two lists.
  - Scale 0.5 for the core parts; the bearing parts take no scale.
  - `ThreeAssembliesTest`.
  - `ShapeCheck`: 110 parts, zero tolerance. Runs 9–11 all the same bytes.
  - Limits: `knowledge/connections/proofs/`.
- Turn rule (ruled 2026-12-11): the symmetry of the touching surface. `JointRule` (test code) does not detect locking loops (phase 8).
- From `SmartCubes/`: `mvn -q -o verify` runs **262 tests in about 8½ minutes**, with no OpenSCAD needed.
  - It takes over 10 minutes, so run it with `run_in_background` and a timeout above the 10-minute default.
  - Never `pkill -f` a pattern that is also in your own command line: it kills itself.
- Generate (Manifold, into `build/parts/`): `mvn -q -o compile org.codehaus.mojo:exec-maven-plugin:3.5.0:java -Dexec.mainClass=org.abstractica.smartcubes.Generate [-Dexec.args="[--backend openscad] [<path substring>|--list]"]`.
  - ShapeCheck works the same way, with `-Dexec.mainClass=org.abstractica.smartcubes.baseline.ShapeCheck -Dexec.args="save <dir>"` or `"compare <before> <after>"`.
  - Save "before" from a `git worktree add /tmp/x origin/main`, and "after" from a worktree of the branch, so it does not share `target/` with a running verify.
  - The OpenSCAD backend needs `PATH=~/.local/opt/openscad:$PATH`.
  - The short `exec:java` fails offline.
- Builder agents in a worktree cannot write outside it, and cannot check out the run branch.
- Pictures: `tools/pictures/render.py` (the catalogue) and `tools/pictures/points.py` (the points).
  - `points.py` has no colours for the plates' three kinds or the six bearing kinds: it stops with a KeyError.
  - Both use their own Xvfb on :97; kill it by pid.
- A 3D page of the bars' and clickers' points: https://claude.ai/artifact/AUvJwhYUkjcJqKQzgREpuP (Tog's, private).
- README is about 400 words, the limit. `CLAUDE.md`'s rule "Committed STLs are the baseline" has been stale since phase 5; that file is Tog's.
- Session logs are git-ignored here (public repo); crystallized markers live only on disk.

## Open decision records (Tog's)

None.

## Later questions, Tog's, not yet records

- A stronger axle lock (the lock insert deforms under turning force). Likely weak links, from the code: the 1 mm keyway, the 1.4 mm cross key.
- An 8 mm grid on a 0.2 mm nozzle, after a test print (also decides `SimplePlates`' scale gap).

## Next run's scope

Phase 7 continues, one family per pull request, each with `ShapeCheck` before/after (zero difference) and a fresh-context review:

1. **Axles and `AxleLock`.**
   - The axles come from both classes: `BBAxlesAndPlates.axle(n, slit)` makes 1, 5, 9, 13 and Slitted9; `BBAxlesAndPlatesOld.axle(n)` makes 6, 7, 8 and 11 (hand-written points).
   - They need an axle-end kind: the head on one side, the snap lip on the other. They also need to pass through an `AXLE_HOLE`.
   - Their print frame turns them to lie along -y.
   - Axle5, 9 and 13 are pinned to today's code, not to the printed files (Tog's ruling of 2026-12-10; see `Generate`'s comment).
   - Add each new kind to `BearingConnectionsTest`'s list, or to a new list, together with its probe and a fail test.
2. **The bearing housing:** `BBExtension` (Old) with rings A–D, `BBSpacer` (Old), `BBSingleSupportPlate` (Old). The rings stack on a seat floor.
3. Then the wheel and the tyre.
4. Optional: colours for the new kinds in `points.py`.

Facts:
- The core parts' features are axis-aligned on a 4 mm lattice. The bearing parts are fixed millimetres and sit off it in z.
- Joins to bought things are out of phase 7: the motors, bolts, the servo's 22 mm bearing and the printer foot. The 16 mm thrust bearing is the exception: `BBDummy` stands in for it.
- The CLICKER_TIP probe expects the clicker's own flange behind the tip.
- JavaCSG: `sphere3D` and `cylinder3D` take a diameter; `box3D(…, false)` is centred in x and y.

Also open for Tog (from run 4's report): csgworkshop's overview page 3D views (another repo).
