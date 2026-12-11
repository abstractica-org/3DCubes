# STARTUP — 3dcubes

Handoff from driven run 10 (2026-12-11, session 05b1f2fd): phase 7 for the diagonal braces merged. Read `PLAN.md` (especially "The model behind phases 7–9"), `tools/autopilot/GOALS.md`, `tools/autopilot/DELEGATION.md` and `tools/autopilot/runs/0010.md` first.

## Where it stands

- Phases 1–6 done. **Phase 7: bars, clickers (run 8), plates (run 9) and diagonal braces (run 10) declare their points.** Model in `base/connection/` (`ConnectionPoint` = `Kind` + position + `Direction` + `Turn`; `Feature` = shape + points) and `base/MadePart`. Seven kinds: hole opening, dimple, clicker tip, clicker base, `CROSS_POCKET` (QUARTER), `ROUND_POCKET` (FREE), `BALL` (FREE). Plates: `…Part` methods in `PlatesOld`/`BasePlates`, `SimplePlates.plate`, each instance's `madePart`; `PlateOfCorners` (45° print layout) declares none. Braces: `CrossBricks.crossBrickPart`; their end-face holes are blind, so only the outer opening is a point; the 45° faces carry nothing. Model: `knowledge/connections/`; proofs and limits: `knowledge/connections/proofs/`; bearing facts: `knowledge/connections/bearings/`.
- Proofs: probes per kind and `ProbesCanFailTest`; `Probes.scanLattice` (every 4 mm lattice point, six directions, seven kinds) on nine plates and two braces (braces without the clicker-tip kind: its probe fits inside a cell where no tip is); the `HOLE` probe needs room beyond the opening (run 10); all points checked at `scale` 0.5 (only `SimplePlates.generatePlate` ignores scale — `knowledge/known-problems/`); `ThreeAssembliesTest` with test-code `JointRule`: Tog's three assemblies come out rigid / turning / rigid. `baseline/ShapeCheck save|compare`: 110 parts, zero tolerance — runs 9 and 10 all the same bytes.
- Turn rule (ruled 2026-12-11): the symmetry of the touching surface; the joint rule as in `PLAN.md` layer 4. `JointRule` merges parts that hold each other into rigid bodies and reapplies; it does not detect locking loops (phase 8).
- From `SmartCubes/`: `mvn -q -o verify` runs **246 tests in about 7 minutes**, no OpenSCAD needed.
- Generate (Manifold, into `build/parts/`): `mvn -q -o compile org.codehaus.mojo:exec-maven-plugin:3.5.0:java -Dexec.mainClass=org.abstractica.smartcubes.Generate [-Dexec.args="[--backend openscad] [<path substring>|--list]"]`; ShapeCheck the same with `-Dexec.mainClass=org.abstractica.smartcubes.baseline.ShapeCheck -Dexec.args="save <dir>"` / `"compare <before> <after>"`. A `git worktree add /tmp/x origin/main` gives the "before" side. The OpenSCAD backend needs `PATH=~/.local/opt/openscad:$PATH`. The short `exec:java` fails offline.
- Builder agents in a worktree cannot write outside it (report paths must be inside the worktree), and cannot check out the run branch; they branch from it and the lead merges.
- Pictures: `tools/pictures/render.py` (catalogue), `tools/pictures/points.py` (points; has no colours for the three new kinds yet — KeyError). Both use their own Xvfb on :97; kill it by pid.
- A 3D page of the bars' and clickers' points: https://claude.ai/artifact/AUvJwhYUkjcJqKQzgREpuP (Tog's, private).
- README at ~395 of 400 words. `CLAUDE.md`'s rule "Committed STLs are the baseline" is stale since phase 5; Tog's file.
- Session logs are git-ignored here (public repo); crystallized markers live only on disk.

## Open decision records (Tog's)

None.

## Later questions, Tog's, not yet records

- A stronger axle lock (the lock insert deforms under turning force). Likely weak links, from the code: the 1 mm keyway, the 1.4 mm cross key.
- An 8 mm grid on a 0.2 mm nozzle, after a test print (also decides `SimplePlates`' scale gap).

## Next run's scope

Phase 7 continues, one family per pull request, each with `ShapeCheck` before/after (zero difference) and a fresh-context review:

1. **The bearing parts** (`BBAxlesAndPlates`, and the ten from `BBAxlesAndPlatesOld` with hand-written points, a proposal); facts in `knowledge/connections/bearings/`. They will need new kinds (bearing seat, axle ends); add probes for them, shown able to fail.
2. Then axles, wheel and tyre.
3. Optional: colours for the new kinds in `points.py` and pictures of the plates' points in `docs/pictures/phase-7/`.

Facts: core parts' features are axis-aligned on a 4 mm lattice (bearing-plate balls at z = 3.4); joins to bought things (motors, bolts, the servo's 22 mm bearing, the printer foot) are out of phase 7; `TTMotorBrick`, `ServoBrick` are several parts in one print layout; the CLICKER_TIP probe expects the clicker's own flange behind the tip, so the motor adapters' tips need their own probe. JavaCSG: `sphere3D`/`cylinder3D` take a diameter; `box3D(…, false)` is centred in x and y.

Also open for Tog (from run 4's report): csgworkshop's overview page 3D views (another repo).
