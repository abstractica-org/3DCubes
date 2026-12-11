# STARTUP — 3dcubes

Handoff from driven run 18 (2026-12-11, session 0dad3321): phase 8's first step (structures, joints, two recipes) built on branch `autopilot-run-18`, reviewed correct, **not merged**: its pull request waits on Tog's phase-gate record. Read `PLAN.md` (especially "The model behind phases 7–9"), `tools/autopilot/GOALS.md`, `tools/autopilot/DELEGATION.md` and `tools/autopilot/runs/0018.md` first.

## Where it stands

- Phases 1–6 done. **Phase 7: bars, clickers (run 8), plates (run 9), diagonal braces (run 10), the bearing joint (run 11), the axles (run 12) the bearing housing (run 13: `BBExtension`, rings A–D, `BBSingleSupportPlate`) the thin spacer (run 14: `BBSpacer`, two `AXLE_HOLE`s, HALF, by hand in `BBAxlesAndPlatesOld.bbThinSpacerPart`) the axle lock (run 15: `BBAxlesAndPlates.axleLockPart`, one `AXLE_LOCK`) the wheel and tyre (run 16: `Wheels.wheelPart`, `tirePart`), and the printer foot, name plates and motor adapters (run 17: `PrinterStand.printerStandPart`, `NamePlate.namePlatePart`, `Features.ttMotorAxleAdapterPart`, `servoMotorClickerPart`, `servoMotorAxleMountPart`, `servoMotorBallBearingClickerPart`) declare their points. Left: the two motor bricks (decision record below).**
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
  - `ShapeCheck`: 110 parts, zero tolerance. Runs 9–17 all the same bytes.
  - Limits: `knowledge/connections/proofs/`.
- Turn rule (ruled 2026-12-11): the symmetry of the touching surface. `JointRule` (test code) does not detect locking loops (phase 8).
- From `SmartCubes/`: `mvn -q -o verify` runs **317 tests in about 11 minutes**, with no OpenSCAD needed.
  - It takes over 10 minutes, so run it with `run_in_background` and a timeout above the 10-minute default.
  - Never `pkill -f` a pattern that is also in your own command line: it kills itself.
- Generate (Manifold, into `build/parts/`): `mvn -q -o compile org.codehaus.mojo:exec-maven-plugin:3.5.0:java -Dexec.mainClass=org.abstractica.smartcubes.Generate [-Dexec.args="[--backend openscad] [<path substring>|--list]"]`.
  - ShapeCheck works the same way, with `-Dexec.mainClass=org.abstractica.smartcubes.baseline.ShapeCheck -Dexec.args="save <dir>"` or `"compare <before> <after>"`.
  - Save "before" from a `git worktree add /tmp/x origin/main`, and "after" from a worktree of the branch, so it does not share `target/` with a running verify.
  - The OpenSCAD backend needs `PATH=~/.local/opt/openscad:$PATH`.
  - The short `exec:java` fails offline.
- Builder agents in a worktree cannot write outside it, and cannot check out the run branch.
- Pictures: `tools/pictures/render.py` (the catalogue) and `tools/pictures/points.py` (the points).
  - `points.py` has no colours for the plates' three kinds, the bearing kinds or `RIM`/`TYRE`: it stops with a KeyError.
  - Both use their own Xvfb on :97; kill it by pid.
- A 3D page of the bars' and clickers' points: https://claude.ai/artifact/AUvJwhYUkjcJqKQzgREpuP (Tog's, private).
- README is at the 400-word limit (`kt check` fails at 401): trim when you change it.
- Session logs are git-ignored here (public repo); crystallized markers live only on disk.

## Phase 8, first step (run 18, on branch `autopilot-run-18`, pull request open)

- `SmartCubes/src/main/java/org/abstractica/smartcubes/structure/`: `Vec3i` (cells or quarter cells), `Rotation` (the 24), `Placement` (a part in whole cells, turned about its first cell's centre (12,12,12)·scale), `PlacedPart` (quarter-cell lattice, what recipes place), `Joint(a, b, cell, toward, kind)` (b's cell = cell + 2·toward; b turns), `JointKind`, `JointRecipes` (fixed, plain; bearing throws), `Structure` (`rule()`, `check()`), `JointRule` (moved from test code). Facts: `knowledge/structures/`.
- The quarter turn is not stored (read from placements) — pending `decisions/2026-12-11-should-a-joint-in-a-saved-structure.md`.
- Tests: `JointRecipesTest` (192), `StructureCheckTest` (6), `RotationAndPlacementTest` (3). `mvn verify`: 518 tests.
- The review's nits left: two always-true assertions in `JointRecipesTest` (around 168), recipe part names "joint i: …" could clash with a placement so named.
- Lesson: `PLAN.md` says a phase waiting on Tog holds back every later phase; a run's own handoff cannot open that gate.

## Open decision records (Tog's)

- `decisions/2026-12-11-phase-8-s-first-step-is-built-while.md` — may run 18's phase 8 step merge now, with the motor bricks still open (recommended yes, 80).
- `decisions/2026-12-11-should-a-joint-in-a-saved-structure.md` — quarter turn read from placements (recommended, 80), stored in the joint, or both.

- `decisions/2026-12-11-the-two-motor-bricks-are-each-printed.md` — the TT motor brick and the servo brick are each several bolted pieces in one print file: declare their joins as one assembled brick (recommended, 75), as separate pieces, or not yet. Ruling it (any option, once carried out) also opens phase 8's gate.

## Later questions, Tog's, not yet records

- A stronger axle lock (the lock insert deforms under turning force). Likely weak links, from the code: the 1 mm keyway, the 1.4 mm cross key.
- An 8 mm grid on a 0.2 mm nozzle, after a test print (also decides `SimplePlates`' scale gap).

## Next run's scope

1. If Tog has ruled the phase-gate record yes (or ruled and you carried out the motor-brick record): merge branch `autopilot-run-18`'s pull request (rebase or merge onto main, `mvn -q -o verify` green, tag it), then continue phase 8: the bearing joint's recipe (`BBPlate` + bearing + `BBPlate`, per grid size), the overlap check (Manifold), then saving to a file once the quarter-turn record is ruled, then the printer stand. If he ruled "wait", carry out the motor-brick ruling first.
2. If nothing is ruled: housekeeping only (the optional items below); end blocked on the records.
3. If Tog answers either glance (the axle lock's point in run 15's report, the tyre's FREE turn in run 16's), carry it out.
4. Optional: a `HOLE` probe that checks the click ridge; colours for the new kinds in `points.py`.

Facts:
- The core parts' features are axis-aligned on a 4 mm lattice. The bearing parts are fixed millimetres and sit off it in z.
- Joins to bought things are out of phase 7: the motors' shafts, bolts, the servo's spline and 22 mm bearing, and the printer's foot. The 16 mm thrust bearing is the exception: `BBDummy` stands in for it.
- The CLICKER_TIP probe expects the clicker's own flange behind the tip.
- JavaCSG: `sphere3D` and `cylinder3D` take a diameter; `box3D(…, false)` is centred in x and y.

Also open for Tog (from run 4's report): csgworkshop's overview page 3D views (another repo).
