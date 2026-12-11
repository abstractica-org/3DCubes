# STARTUP — 3dcubes

Handoff from interactive session f31c9028 (2026-12-11, with Tog): run 8's pull request merged, every ruling carried out, and the model behind phases 7–9 worked out with Tog and written into `PLAN.md`. Read `PLAN.md` (especially "The model behind phases 7–9"), `tools/autopilot/GOALS.md` and `tools/autopilot/DELEGATION.md` first.

## Where it stands

- Phases 1–6 are done: generate and compare, pin, the two bugs, README with pictures, STL files out of git, **Manifold**.
- **Phase 7, bars and clickers: merged** (#17). Model in `base/connection/` (`ConnectionPoint` = `Kind` + position + `Direction` + `Turn`; `Feature` = shape + points, moved together) and `base/MadePart`. Built for `BasicBricks.bar` and `Clickers`. Probes, lattice scan, `ProbesCanFailTest`; `baseline/ShapeCheck save|compare` (110 parts, zero tolerance). Details and the scan's limits: `knowledge/connections/` (now also the plates' and bearings' facts read from the code today).
- **Turn rule, ruled 2026-12-11 and carried out (#20):** a point's turn rule is the symmetry of its *touching surface*. The clicker tip is now FREE; the base stays HALF. The joint rule: two parts turn about an axis only if every contact between them lies on that axis and lets it turn; on the axis, a contact lets it turn if either side is FREE; off the axis (a ball in a dimple) it holds. Tog: "the plates decides what can turn and what cannot."
- **The model in `PLAN.md` (#19, #21):** the 16 mm grid as the base (Tog: "This entire system is designed around the 16mm grid"); structures = parts in grid cells joined by **fixed** (quarter turns) or **rotating** (plain or bearing) joints, all 8 mm wide; recipes per kind of joint; the joint rule checks every recipe; the grid size is a parameter (an 8 mm grid is a later decision after a test print). Phases 8 and 9 rewritten to match.
- **Rulings carried out today (#18):** pom on Java 22; the 11 name-plate texts pinned to today's code (`baseline/code-pins.tsv`, 16 rows), so **all 91 parts are pinned** and `NotPinned` is empty; the CmdLine copy deleted; the `.3mf` print projects kept (rule: a part change lists the print projects that contain it).
- From `SmartCubes/`: `mvn -q -o verify` runs **150 tests in about 2 minutes** and needs no OpenSCAD. `NoOpenSCADTest` now hides OpenSCAD with a child JVM whose PATH holds only `sh`.
- Generate (Manifold, into `build/parts/`): `mvn -q -o compile org.codehaus.mojo:exec-maven-plugin:3.5.0:java -Dexec.mainClass=org.abstractica.smartcubes.Generate [-Dexec.args="[--backend openscad] [<path substring>|--list]"]`. The OpenSCAD backend (comparison only) needs `PATH=~/.local/opt/openscad:$PATH` on this machine; that `openscad` is a launcher script needing `readlink`/`dirname`, so it is no use for proving a hide-OpenSCAD test can fail — use a do-nothing stand-in. The short `exec:java` fails offline.
- A 3D page of the bars' and clickers' points and a clicker joined into a bar: https://claude.ai/artifact/AUvJwhYUkjcJqKQzgREpuP (Tog's, private; its data predate the tip change, so it still shows the tip as half).
- Pictures of the catalogue: `python3 tools/pictures/render.py`; of points: `tools/pictures/points.py`. Both use OpenSCAD and their own Xvfb on :97; kill Xvfb by pid, never `pkill -f 'Xvfb :97'`.
- README is at ~398 of 400 words. `knowledge/_index.md` is at ~975 words (`kt check` warns past 800): splitting it is housekeeping a run may do.
- `CLAUDE.md`'s rule "Committed STLs are the baseline" is stale since phase 5; Tog's file.
- Session logs are git-ignored here (public repo); crystallized markers live only on disk.

## Open decision records (Tog's)

- `decisions/2026-12-11-approve-the-autopilot-delegation-for-3dcubes-reworded.md`: rewording `DELEGATION.md` for today's repository (FunWithCubes at its tag, printed parts in the release); no permission changes. Recommended: approve as drafted. Until ruled, read "a part that has a committed STL" as "a printed part".

## Later questions, Tog's, not yet records

- A stronger axle lock: the lock insert "can't take a lot of turning force without deforming" (Tog). Likely weak links, from the code: the 1.4 mm cross key and the shallow axle flats.
- An 8 mm grid on a 0.2 mm nozzle, after a test print.

## Next run's scope

Carry out any ruling first. Then **phase 7 for the plate family**, one pull request, merged after a fresh-context review (a ruling carried out):

- The plates: `PlatesOld` (the live generator despite its name: `squarePlate`, `simplePlate`, `longPlate`, `sidePlate`, `insideCorner`, `outsideCorner`, `turnPlate`, `printPlateOfCorners`), `BasePlates`, `SimplePlates`, `instances/`.
- New kinds: the clicker-base pocket (cross = `doubleClickerBaseCutout`, QUARTER; round = `roundClickerBaseCutout`, FREE) and the ball (`ballAddon`, FREE about its own axis, facing out of the plate). The turn plate has a round pocket and **no balls**.
- Probes for the new kinds; extend the lattice scan to pockets and balls, and to the corner plates' inner faces, or state the limit.
- `ShapeCheck` before and after: zero difference for every part.
- The point checks also run at `scale` 0.5 (PLAN, phase 7).
- **The three-assembly test** (PLAN, "The model", layer 4): build from the points (1) bar | square plate | double clicker | square plate | bar → rigid; (2) the plate toward one bar swapped for the turn plate → that bar turns; (3) plates around the joint (a corner plate whose balls sit in two bars) → rigid. If the joint rule gives another answer, do not bend the rule: write a decision record for Tog.

After the plates: the diagonal braces (`CrossBricks`: 45° faces need the scan extended or a stated limit; `Direction.of` throws on non-axis directions by design), then the bearing parts (`BBAxlesAndPlates`, and the ten from `BBAxlesAndPlatesOld` with hand-written points, a proposal).

Facts for phase 7: core parts' features are axis-aligned on a 4 mm lattice (bearing-plate balls at z = 3.4); joins to bought things (motors, bolts, the servo's 22 mm bearing, the printer foot) are out of phase 7; the tyre and the 16 mm bearing seats are in; `PlateOfCorners`, `TTMotorBrick`, `ServoBrick` are several parts in one print layout; cross-brace holes at cell centres (12 + 16a, 12 + 16b); the CLICKER_TIP probe expects the clicker's own flange behind the tip, so the motor adapters' tips need their own probe. JavaCSG: `sphere3D` and `cylinder3D` take a diameter; `box3D(…, false)` is centred in x and y; in-process volume is `ShapeCheck.volume`.

Also open for Tog (from run 4's report): csgworkshop's overview page 3D views (another repo).
