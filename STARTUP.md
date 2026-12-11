# STARTUP — 3dcubes

Handoff from driven run 15 (2026-12-11, session 74ad3575): phase 7 for the axle lock merged, as Tog ruled. Read `PLAN.md` (especially "The model behind phases 7–9"), `tools/autopilot/GOALS.md`, `tools/autopilot/DELEGATION.md` and `tools/autopilot/runs/0015.md` first.

## Where it stands

- Phases 1–6 done. **Phase 7: bars, clickers (run 8), plates (run 9), diagonal braces (run 10), the bearing joint (run 11), the axles (run 12) the bearing housing (run 13: `BBExtension`, rings A–D, `BBSingleSupportPlate`) the thin spacer (run 14: `BBSpacer`, two `AXLE_HOLE`s, HALF, by hand in `BBAxlesAndPlatesOld.bbThinSpacerPart`) and the axle lock (run 15: `BBAxlesAndPlates.axleLockPart`, one `AXLE_LOCK`) declare their points.**
  - Run 14 narrowed the `AXLE_HOLE` probe's wall band to 1–1.3 mm in (was 1–2) so the 1.4 mm spacer fits; it cannot start nearer the face (the inserts' coned top fails). `ProbesCanFailTest.axleHoleProbe_…` proves wrong washers are still rejected.
  - Model: in `base/connection/` (`ConnectionPoint` = `Kind` + position + `Direction` + `Turn`; `Feature` = shape + points) and `base/MadePart`.
  - Seventeen kinds:
    - seven core kinds (`Probes.CORE_KINDS`): hole opening, dimple, clicker tip, clicker base, `CROSS_POCKET`, `ROUND_POCKET`, `BALL`;
    - six bearing kinds: `BEARING_SEAT` (point on the seat floor), `BEARING`, `INSERT_POCKET`, `INSERT_KEY`, `INSERT_BOSS`, `AXLE_HOLE` (FREE / FIXED / HALF by insert);
    - two axle-end kinds (run 12): `AXLE_HEAD` (head flange top, z = 1.8) and `AXLE_SNAP` (lip shoulder), both facing along the shaft; turn FIXED for the grooved newer axles, HALF for the older ones. In `BearingConnectionsTest`'s `BEARING_KINDS` list.
    - `RING` (run 13): each end face of a housing ring; also in `BEARING_KINDS`. `BBExtension`'s bore floor is a `BEARING_SEAT` (z = 1.4, facing +z).
    - `AXLE_LOCK` (run 15): the lock's barbs' shoulder (z = 7, facing -z towards its head, HALF), where they catch the hole's inner edge (Tog's ruling). The lock is 2 mm thin in a 2.4 mm slit, so only the barbs set its depth. Also in `BEARING_KINDS`.
  - Bearing parts: `BBAxlesAndPlates.bbPlatePart`, `bbSimplePlatePart`, `bbPlateAxleFreePart`, `bbPlateAxleLockPart`. Axles: `BBAxlesAndPlates.axlePart(n, doubleSlit)` (Axle1 through the old code) and `BBAxlesAndPlatesOld.axlePart(n)`; made standing along +z, print turn `rotate3DX(90)`. Old code left as it is, with hand-written points beside it: `BBAxlesAndPlatesOld.bbDummyPart`, `bbPlate2AxleLockPart`, `axlePart`.
  - The bearing plates' ball points are on the face (z = 3.6), not at the ball centre (3.4).
  - Housing parts: `BBAxlesAndPlatesOld.bbExtensionPart`, `bbExtensionSingleSupportPlatePart` (points by hand) and `BBAxlesAndPlates.bbExtensionRing{A,B,C,D}Part`. The rings' scans leave `HOLE` out (their 11 mm hole fits its probe).
  - Facts: `knowledge/connections/bearings/` and its children `housing/` and `joint/` (the plates' and the joint's facts, moved there in run 15).
- Proofs:
  - Probes per kind, and `ProbesCanFailTest`.
  - `Probes.scanLattice` with the core kinds on nine plates and two braces (braces without the clicker tip).
  - `Probes.scanPlanes` (lattice in x and y, chosen heights in z) on the six bearing parts, every kind.
  - The bearing kinds are also scanned on a sample (bar, square plate, corner plate, brace), where they find nothing.
  - A test keeps every kind in one of the two lists.
  - Scale 0.5 for the core parts; the bearing parts take no scale.
  - `ThreeAssembliesTest`.
  - `ShapeCheck`: 110 parts, zero tolerance. Runs 9–15 all the same bytes.
  - Limits: `knowledge/connections/proofs/`.
- Turn rule (ruled 2026-12-11): the symmetry of the touching surface. `JointRule` (test code) does not detect locking loops (phase 8).
- From `SmartCubes/`: `mvn -q -o verify` runs **298 tests in about 10 minutes**, with no OpenSCAD needed.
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
- README is at about the 400-word limit (`kt check` fails at 401).
- Session logs are git-ignored here (public repo); crystallized markers live only on disk.

## Open decision records (Tog's)

None.

## Later questions, Tog's, not yet records

- A stronger axle lock (the lock insert deforms under turning force). Likely weak links, from the code: the 1 mm keyway, the 1.4 mm cross key.
- An 8 mm grid on a 0.2 mm nozzle, after a test print (also decides `SimplePlates`' scale gap).

## Next run's scope

Phase 7 continues, one family per pull request, each with `ShapeCheck` before/after (zero difference) and a fresh-context review:

1. **The wheel and the tyre** (`scale1/wheels/`): read what they join (the axle? a bar's hole?) from the code; new kinds only if no existing one fits, each in a list of `BearingConnectionsTest`'s kinds test or its own.
2. If Tog says the lock's head rests on the axle's end (not the barbs setting its depth), move the `AXLE_LOCK` point (run 15's report asks him to glance).
3. Optional: a `HOLE` probe that checks the click ridge (then the tall rings can be scanned for every kind); colours for the new kinds in `points.py`.

Facts:
- The core parts' features are axis-aligned on a 4 mm lattice. The bearing parts are fixed millimetres and sit off it in z.
- Joins to bought things are out of phase 7: the motors, bolts, the servo's 22 mm bearing and the printer foot. The 16 mm thrust bearing is the exception: `BBDummy` stands in for it.
- The CLICKER_TIP probe expects the clicker's own flange behind the tip.
- JavaCSG: `sphere3D` and `cylinder3D` take a diameter; `box3D(…, false)` is centred in x and y.

Also open for Tog (from run 4's report): csgworkshop's overview page 3D views (another repo).
