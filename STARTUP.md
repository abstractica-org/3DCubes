# STARTUP — 3dcubes

Handoff from run 2 (2026-12-10). Read `PLAN.md`, `tools/autopilot/GOALS.md` and `tools/autopilot/DELEGATION.md` first.

## Where it stands

- Phases 1 (generate and compare) and 2 (pin) are done.
- From `SmartCubes/`: `mvn -q -o verify` runs 82 tests in about a minute (needs OpenSCAD, found at `~/.local/opt/openscad/openscad`):
  - `PinnedPartsTest`: the 75 agreeing parts, generated into `target/test-parts/` and judged against `baseline/parts.tsv` by `Baseline.judge`, the one rule `compare` also uses;
  - `PinCoverageTest`: `parts.tsv`, `Generate` and `NotPinned` must agree;
  - `MeasureTest`: the measuring code.
- `src/test/.../baseline/NotPinned.java` lists the 16 parts left out, each with its decision record. Adding a path there takes a test away (Tog's call). Removing one is always fine.
- Generate:
  `mvn -q -o compile org.codehaus.mojo:exec-maven-plugin:3.5.0:java -Dexec.mainClass=org.abstractica.smartcubes.Generate [-Dexec.args=<path substring>|--list]`.
  Tests call `Generate.make(part, out)` and `Generate.setUpOpenSCAD()`, which throws `IllegalStateException` instead of exiting.
- The short `exec:java` fails offline; use the full coordinates. The pom has JUnit 5.11.4 (test scope) and Surefire 3.5.2; any other pom change is Tog's.

## Open decision records (Tog's)

- `decisions/2026-12-10-five-bearing-parts-should-the-code-be.md`: pin the code or the printed files for 5 bearing parts. If ruled "pin the code", re-measure those five from today's code, then remove them from `NotPinned`. Think through how `parts.tsv` (the printed files' numbers) relates to that.
- `decisions/2026-12-10-the-printer-name-plate-text-comes-out-in.md`: name-plate font (Consolas).
- `decisions/2026-12-10-should-smartcubes-move-to-cmdline-v0-1-1-the.md`: keep the CmdLine copy until phase 6, or pin v0.1.1.

None of them blocks phase 3.

## Next run's scope

Phase 3 (the two bugs, both allowed by the delegation):

- `Plate8x1` must build an 8×1 plate (it has no committed STL; look at the 15 fixed-size `plates/instances/` and the plate class they call).
- `BBAxlesAndPlates.axle(1)` must stop throwing and reproduce the committed `Axle1.stl`, which `BBAxlesAndPlatesOld(csg,256).axle(1)` turned with `rotate3DX(90)` already matches exactly.
- Both get pinned by tests, each shown able to fail.
- Mind that `axle(n)` for other n must not change: the pin tests catch that for the committed axles.
- One phase per branch and PR.
