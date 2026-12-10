# STARTUP — 3dcubes

Handoff from run 1 (2026-12-10). Read `PLAN.md`, `tools/autopilot/GOALS.md` and `tools/autopilot/DELEGATION.md` first.

## Where it stands

- Phase 1 (generate and compare) is done. From `SmartCubes/`:
  `mvn -q -o compile org.codehaus.mojo:exec-maven-plugin:3.5.0:java -Dexec.mainClass=org.abstractica.smartcubes.Generate [-Dexec.args=<path substring>|--list]`
  makes all 91 committed parts into `build/parts/` in about a minute, and
  `...exec.mainClass=org.abstractica.smartcubes.baseline.Baseline -Dexec.args=parts|compare` rewrites `baseline/parts.tsv` / `compare.tsv`.
  75 agree; 16 differ (5 bearing parts, 11 name-plate texts), each explained in `SmartCubes/baseline/README.md`.
- The short `exec:java` fails offline (the pom does not declare the plugin); use the full coordinates. The pom must not change without Tog.
- FunWithCubes is gone from `main`; it lives at the tag `funwithcubes-final`. The repo will be renamed to SmartCubes by the foundation, not by a run.

## Open decision records (Tog's)

- `decisions/2026-12-10-five-bearing-parts-should-the-code-be.md`: pin code or printed files for 5 bearing parts.
- `decisions/2026-12-10-the-printer-name-plate-text-comes-out-in.md`: name-plate font (Consolas).
- `decisions/2026-12-10-should-smartcubes-move-to-cmdline-v0-1-1-the.md`: keep the CmdLine copy until phase 6 (recommended) or pin v0.1.1.

None blocks phase 2: each record's "If nothing is decided" lets phase 2 pin the 75 agreeing parts and list the rest with the record's path.

## Next run's scope

Phase 2 (pin): add JUnit 5 + Surefire (test scope only, allowed by the delegation), tests that generate each agreeing part and check it against `baseline/parts.tsv` within the stated tolerances, each proven able to fail by a one-line change; `mvn verify` runs them. Keep the run's test time sane: Generate takes about a minute for everything. Mind the review nits in `baseline/` tooling: `Baseline.committedStls()` walks the filesystem, not git; `compare` doesn't check that `build/parts/` is fresh.
