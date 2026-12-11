# Baseline: the committed parts, measured and regenerated

The STL files that were committed in `FinalParts/` have been printed and
are the baseline (PLAN.md, phase 1). This folder holds their numbers and a
comparison with the same parts made again from the code.

**The STL files are no longer in git** (PLAN.md, phase 5, 2026-12-10).
The exact printed files are kept, byte for byte, in the GitHub release
[`printed-baseline-2026-12`](https://github.com/abstractica-org/3DCubes/releases/tag/printed-baseline-2026-12):
one zip of all 92 STLs that were in the tree (the 91 parts and an empty stray
OpenSCAD export from `out/html/`), with their paths, and `SHA256SUMS.txt`.
Unzip it at the repository root to put them back where they were (git
ignores `*.stl` under `FinalParts/`); their sha256 are also the second
column of `parts.tsv`. Everything else here works without them: `Generate`
makes the parts into `build/parts/`, and the tests and `compare` read the
printed files' numbers from `parts.tsv`. Only `Baseline parts`, which
measures the printed files to write `parts.tsv`, needs them unzipped.
`mvn verify` passed with no STL in the tree.

## Run it

From `SmartCubes/` (paths in the code are relative to it):

```bash
mvn -q -o compile

# Make every part into build/parts/<its path in parts.tsv>, never into FinalParts/.
mvn -q -o org.codehaus.mojo:exec-maven-plugin:3.5.0:java \
    -Dexec.mainClass=org.abstractica.smartcubes.Generate

# One part, or a group: the argument is a substring of the path.
mvn -q -o org.codehaus.mojo:exec-maven-plugin:3.5.0:java \
    -Dexec.mainClass=org.abstractica.smartcubes.Generate -Dexec.args=Cube1x1x1

# The same parts with JavaCSG's OpenSCAD backend, into build/parts-openscad/
# (only for the backend comparison; needs OpenSCAD, found as below), then compare.
mvn -q -o org.codehaus.mojo:exec-maven-plugin:3.5.0:java \
    -Dexec.mainClass=org.abstractica.smartcubes.Generate "-Dexec.args=--backend openscad"
mvn -q -o org.codehaus.mojo:exec-maven-plugin:3.5.0:java \
    -Dexec.mainClass=org.abstractica.smartcubes.baseline.Backends

# List the parts and the call that makes each, without making them.
mvn -q -o org.codehaus.mojo:exec-maven-plugin:3.5.0:java \
    -Dexec.mainClass=org.abstractica.smartcubes.Generate -Dexec.args=--list

# Rewrite the tables (parts: needs the release's STLs unzipped; pin-code: only for
# parts a ruling pins to the code).
mvn -q -o org.codehaus.mojo:exec-maven-plugin:3.5.0:java \
    -Dexec.mainClass=org.abstractica.smartcubes.baseline.Baseline -Dexec.args=parts
mvn -q -o org.codehaus.mojo:exec-maven-plugin:3.5.0:java \
    -Dexec.mainClass=org.abstractica.smartcubes.baseline.Baseline -Dexec.args=compare
mvn -q -o org.codehaus.mojo:exec-maven-plugin:3.5.0:java \
    -Dexec.mainClass=org.abstractica.smartcubes.baseline.Baseline "-Dexec.args=pin-code BBAndAxles/BBSpacer.stl"
```

The pom does not declare the exec plugin, so the short `exec:java` cannot
resolve a version offline; the full coordinates above work (3.5.0 is in
the local Maven repository). Without the exec plugin (Maven still builds the classpath):
`java -cp target/classes:$(mvn -q -o dependency:build-classpath -Dmdep.outputFile=/dev/stdout) org.abstractica.smartcubes.Generate`.

Generate has been run on Linux only. JavaCSG bundles Manifold's native library for Windows and macOS too, so the default backend should work there; untested. With `--backend openscad` on Windows it does not look for `openscad.exe` on PATH, and a quoted `OPENSCAD` path may not survive `cmd.exe /c`.

Generating all 91 parts takes about a minute (the slowest,
`PlateOfCorners`, 3 s).

**Backends** (phase 6, 2026-12-10). SmartCubes uses JavaCSG `main`, pinned
by commit through JitPack (`350693f`), whose default backend is Manifold,
called in-process: nothing needs to be installed, but it needs Java 22 or
newer (JavaCSG `main` is built for Java 22; the pom says 22 since
2026-12-11). `Generate`, the tests and `compare` all use Manifold.
`Generate --backend openscad` uses JavaCSG's OpenSCAD backend, the path that
made the printed parts (OpenSCAD with `--backend=manifold`), for the backend
comparison below; it needs `openscad` on PATH. On Tog's machine OpenSCAD is
not on PATH, so prefix the command:
`PATH=~/.local/opt/openscad:$PATH mvn -q -o compile … -Dexec.args="--backend openscad"`.
The printed parts' numbers in `parts.tsv` were measured from the files; the
comparisons before phase 6 were made with OpenSCAD 2026.12.08.

**CmdLine.** JavaCSG v1.6.0 brought CmdLine v0.1.0, whose
`Runtime.exec("sh -c " + cmd)` drops every argument, so `saveSTL` could not
work on Linux; run 1 added a fixed copy of the class to SmartCubes. JavaCSG
`main` brings CmdLine v0.1.1, which fixes it, and the copy was deleted on
2026-12-11 by Tog's ruling
(`decisions/2026-12-10-should-smartcubes-move-to-cmdline-v0-1-1-the.md`),
with its `OPENSCAD` lookup and its one-hour limit.
OpenSCAD writes no cache into the tree: the `.scad` file beside each STL is
deleted after export, and `build/` is ignored by git.

## The tests (phase 2)

```bash
mvn -o verify      # about a minute; needs no OpenSCAD (Manifold, phase 6)
```

- `PinnedPartsTest` makes each of the **91** parts into
  `target/test-parts/` and checks it against its row in `parts.tsv` (or,
  for the five bearing parts and the 11 name-plate texts, `code-pins.tsv`;
  see below) with
  the same rule and tolerances as `compare` (`Baseline.judge`), and that
  the mesh is closed. It reads the numbers from the table, not from the STL
  files, so it works with the STLs out of git (phase 5). It makes the
  parts with Manifold, so it needs no OpenSCAD (phase 6).
- `NoOpenSCADTest` (phase 6) makes a part the way the tests do, in a
  child JVM whose PATH holds only a link to `sh`, so `openscad` cannot be
  found on any machine: it must succeed. Its second test makes the same
  part with the OpenSCAD backend in the same kind of child and must fail
  with the shell's "openscad: not found", which shows the hiding works.
- **The five bearing parts are pinned to today's code** (`Axle5`, `Axle9`,
  `Axle13`, `BBDummy`, `BBSpacer`). Tog ruled so on 2026-12-10
  (`decisions/2026-12-10-five-bearing-parts-should-the-code-be.md`). Their
  numbers, measured from what `Generate` makes, are in `code-pins.tsv`;
  `parts.tsv` keeps the printed files' numbers, and `compare.tsv` still
  reports them as differing from the printed files, which is true.
- **The 11 name-plate texts are pinned to today's code** (JetBrains Mono
  Bold, see phase 6 below). Tog ruled so on 2026-12-11
  (`decisions/2026-12-10-the-printer-name-plate-text-comes-out-in.md`);
  their numbers are in `code-pins.tsv`, like the bearing parts'.
  `src/test/java/.../baseline/NotPinned.java`, the list of parts left out
  with a reason, is empty since then.
- `PinCoverageTest` checks that `parts.tsv`, `Generate` and the not-pinned
  list agree: every committed part is pinned or left out with a reason;
  and that `code-pins.tsv` holds exactly the 16 ruled parts.
- `PlateInstancesTest` (phase 3) makes the 14 fixed-size plates in
  `plates/instances/` and checks each is as many 16 mm cells as its name
  says, against `Plate1x1`. None of them has a committed STL.
- `MeasureTest` checks the measuring stick on a box whose numbers are known
  by hand (binary and ASCII), and the tolerance edges of `judge`.
- Test output goes to `target/surefire-reports/`, not the console.

**Shown able to fail** (2026-12-10, each a one-line change, then undone):
every row's volume in `parts.tsv` +1 % → all 75 pin tests fail; a brick's
height 16·z + 8 → 16·z + 8.1 in `BasicBricks` → the 12 cubes fail;
the volume or area formula, the closed check or the ASCII reader in
`Measure` broken → `MeasureTest` fails; each tolerance widened in
`Baseline` → `MeasureTest` fails; a wrong path, a missing record or one
part fewer in `NotPinned`, or a part dropped from `Generate` →
`PinCoverageTest` fails; `OPENSCAD=/nonexistent` → the build fails: `PinnedPartsTest`'s set-up
stops with that message (one class-level error, not 75 failures; before phase 6 — since
then the tests need no OpenSCAD). 2026-12-11: a stand-in `openscad` that
does nothing put on the child's PATH → `NoOpenSCADTest`'s second test fails
(OpenSCAD's own launcher on this machine is a script that fails without
`readlink`, so it cannot serve as the check).
And (run 3) `BBSpacer`'s volume in `code-pins.tsv` +1 % → its pin test fails.
Phase 3: `Plate8x1` back to `basePlate(2, 1, …)` → `PlateInstancesTest`
fails for it (40 mm long, expected 136); the `axle(1)` fix taken out → the
`Axle1.stl` pin test fails (`IllegalArgumentException`).

## The files

- `parts.tsv`: one row per committed STL under `FinalParts/` (91):
  path, sha256 of the committed file, triangles, volume (mm³), surface
  area (mm²), bounding box (min x, y, z, max x, y, z; mm) and `closed`
  (after welding equal vertices, every edge is used once in each
  direction). All 91 are closed. All are binary STL; the reader takes
  ASCII as well.
- `code-pins.tsv`: the same shape as `parts.tsv`, for the five bearing
  parts only, measured from the generated part (the sha256 is of the
  generated file, recorded but not judged). Written by
  `Baseline pin-code <path>...` after `Generate`; the parts and the ruling
  are above.
- `compare.tsv`: one row per committed STL: verdict, volume, bounding box
  and area of the committed part (from `parts.tsv`) and the generated part and their differences,
  triangle counts, and the call that made the generated part.
- The measurement is `org.abstractica.smartcubes.baseline.Measure`, plain
  Java with no dependency: volume by the divergence theorem, area as the
  sum of triangle areas.

## Tolerances

A generated part **agrees** with its committed STL when:

- its volume is within **0.5 %**,
- every bounding-box coordinate is within **0.01 mm**,
- its surface area is within **1 %**.

Triangle counts are reported, not judged: the committed parts were made
by older OpenSCAD versions (2023 to 2024, through JavaCSG v0.x), which
triangulate differently.

## Result (2026-12-10)

| | parts |
|---|---|
| committed STLs | 91 |
| generated | 91 |
| agree | 75 |
| differ | 16 |
| cannot be generated | 0 |

Of the 75 that agree, 64 (every part but the name plates) agree far
inside the tolerance: volume within 0.034 %, area within 0.018 %, bounding
box exact to 0.0001 mm. 7 of them even have the same triangle count. The 11 name plates agree
within 0.1 % volume and 0.2 % area. Their inset text differs; see below.

What it took to match, without changing any part's code:

- **Hand exports turned for printing.** Several mains turn the part
  before viewing it (`rotate3DX(90)` for clickers and old axles); the
  same turn is applied in `Generate`, so the bounding boxes compare.
  `SinglePlate` and `SideCornerPlate2x2` are moved to the committed
  position (a translation only).
- **Resolution.** 128 for everything, except the parts committed on
  2024-01-26 and 2024-05-02 from `BBAxlesAndPlates` (main at 256 then)
  and `LongPlate2.stl` (`Plates` main at 256 on 2024-01-26).
- **The 2023-10-25 bearing parts** (`Axle6/7/8/11`, `BBExtension`,
  `BBSingleSupportPlate`) come from the code now kept as
  `BBAxlesAndPlatesOld`. So does `BBPlateAxelLock.stl`
  (`bbPlate2AxleLock()`, before the long slit was added to the axle
  cutout).
- **`Axle1.stl` can be made**: it is `BBAxlesAndPlatesOld.axle(1)` at
  256, turned with `rotate3DX(90)`, and it agrees. Since phase 3,
  `BBAxlesAndPlates.axle(1, false)` makes exactly that (it used to throw),
  and `Generate` uses it. It is 25.2 mm long, longer than `axle(2, false)`
  (17.2 mm): the older axle counted its length differently.
- **`TTMotorBrick.stl` is the bolt variant**: `TTMotorBrick8x1x1Bolts`
  matches it (volume within 0.002 %). The plain `TTMotorBrick8x1x1` has
  3.7 % more volume. The survey's catalogue maps it to the plain class.
- **`SideCornerPlate2x2.stl` is `sidePlate(0, 1, 0, 1)`**: an L of three
  tiles, not `(0, 2, 0, 2)`.

## Phase 6: Manifold against OpenSCAD (2026-12-10)

PLAN.md, phase 6: JavaCSG `main` (commit `350693f`, through JitPack),
Manifold as the backend. Every part was made on both of its backends:
Manifold into `build/parts/`, OpenSCAD (2026.12.08, `--backend=manifold`,
the path that made the printed parts) into `build/parts-openscad/`, and
`Backends` compared them part by part; every row is in `backends.tsv`. The
method is csgworkshop's backend comparison (`tools/backend-compare/`
there), reproduced in this repo: the numbers judged by the same rule as
above, and a **shape check** — both STLs loaded into Manifold and the volume
of (A−B)∪(B−A) measured — which catches a part whose numbers agree but
whose shape does not. `BackendsTest` proves the shape check on two boxes
whose answer is known by hand.

| | parts |
|---|---|
| made on both backends | 91 |
| agree | 91 |
| differ | 0 |

- **69 parts are the same solid on both backends**: volume within
  0.01 mm³ (59 equal to four decimals), area within 0.001 mm², bounding box equal, and
  the shape difference exactly 0. Only the triangulation differs (43 of 91 even have the same
  triangle count). This is expected: JavaCSG builds circles, cylinders and
  spheres as polygons itself before either backend sees them, and both
  use the Manifold kernel for the booleans.
- **The 22 name-plate parts** (11 plates, 11 texts) differ by at most
  0.021 % in volume, 0.0014 mm in bounding box and 0.086 % in shape —
  the text's curves are flattened by each backend's own code. Far inside
  the tolerances.
- So **`compare.tsv` (Manifold against the printed files) has the same
  75 agree / 16 differ as before**. Its 69 rows that are not name plates
  moved by at most 0.0064 mm³ in volume (and in triangle count); the 22
  name-plate rows changed with the font (below): the 11 plate bodies from
  −0.05…−0.09 % to −0.15…−0.22 % in volume, still inside the 0.5 %
  tolerance, and the 11 texts as described below. The 80 pin tests pass on
  Manifold unchanged.

**One part looks different from before: the name-plate lettering.**
JavaCSG `main` no longer asks the system for Consolas: it bundles one
font, JetBrains Mono Bold, and uses it in both backends, on any machine.
So a name plate made today has JetBrains Mono lettering. The printed
plates have Consolas (before, the code made a substitute font on Linux,
which matched neither). Before (printed) and after (Manifold), plate
`P1S 1`, seen from the face that carries the text (rendered with
OpenSCAD 2026.12.08 from a `.scad` that imports the plate in white and the
text in black inside `rotate([0,180,0])`, with
`--imgsize=900,200 --camera=-64,12,0,0,0,0,150 --projection=o --colorscheme=Tomorrow`;
"before" from the release's files, "after" from `build/parts/`):

![P1S 1 as printed, Consolas](../../docs/pictures/phase-6/name-plate-before.png)
![P1S 1 from JavaCSG main, JetBrains Mono Bold](../../docs/pictures/phase-6/name-plate-after.png)

The plate bodies still agree with the printed files (the text is a
0.4 mm cut, a small part of their volume) and stay pinned. The 11 text
parts now differ from the printed files by +23 % to +34 % in volume
(they were +6.6 % to +15 % with the substitute font). Tog ruled on
2026-12-11 to accept the new lettering: the 11 texts are pinned to what the
code makes now, in `code-pins.tsv`
(`decisions/2026-12-10-the-printer-name-plate-text-comes-out-in.md`).

**Java 22.** JavaCSG `main` is compiled for Java 22, so SmartCubes now runs
only on Java 22 or newer; the pom says 22 since 2026-12-11, by Tog's ruling
(`decisions/2026-12-10-smartcubes-now-needs-java-22-to-run.md`).

## Phase 7: the before/after shape check (2026-12-11)

Phase 7 changes the code that makes the parts (each feature now declares its connection
points), and no part may change shape. The pins above cannot prove that: they compare volume,
area and bounding box, so a hole moved 4 mm still passes. `ShapeCheck` can:

```
# Before the change (e.g. in a worktree of main), and after it:
mvn -q -o compile org.codehaus.mojo:exec-maven-plugin:3.5.0:java \
    -Dexec.mainClass=org.abstractica.smartcubes.baseline.ShapeCheck -Dexec.args="save /tmp/before"
mvn -q -o compile org.codehaus.mojo:exec-maven-plugin:3.5.0:java \
    -Dexec.mainClass=org.abstractica.smartcubes.baseline.ShapeCheck -Dexec.args="save /tmp/after"
mvn -q -o compile org.codehaus.mojo:exec-maven-plugin:3.5.0:java \
    -Dexec.mainClass=org.abstractica.smartcubes.baseline.ShapeCheck -Dexec.args="compare /tmp/before /tmp/after"
```

It makes 110 parts (about 1½ minutes): every part `Generate` makes (91, the name plates
included), the 14 fixed-size plates, `SimplePlates`' demo plate, and four bars not in the
catalogue (2×2×1, 1×2×3, 3×2×2, 1×1×2) that run the bar code's other loops. A pair passes when
the two files are the same bytes, or else when Manifold finds the volume of (A−B)∪(B−A) exactly
zero; no tolerance.

Run 8 (bars and clickers): all 110 the same bytes before and after. Shown able to fail: with the
front-face dimples moved 4 mm along x, the 16 bars failed (shape difference 135 to 982 mm³) and the
command exited 1.

Run 9 (plates: `PlatesOld`, `BasePlates`, `SimplePlates` and the 14 instances): saved before any code
was changed and again after; `same bytes 110, zero shape difference 0, failed 0 (of 110)`.

## Parts that differ, and why

None of these is a fault in `Generate` or a change to a part. Each is a
committed file the current code does not make exactly.

| part | difference | why |
|---|---|---|
| `BBAndAxles/Axle5.stl` | volume +7.3 %, bbox 0.4 mm | Exported (2024-01-26) from a state of `axle()` that was never committed: the double-slit end profile (the mesh starts at y = +0.4) with no bottom slit and no long slit. The current `axle(5, false)` is the nearest. |
| `BBAndAxles/Axle9.stl` | volume +1.4 %, bbox 0.4 mm | Same cause (2024-05-02): double-slit end profile, no bottom slit. `axle(9, true)` makes `SlittedAxle9.stl` exactly; `Axle9` is that minus the bottom slit, a state the code never had. |
| `BBAndAxles/Axle13.stl` | volume −0.7 %, bbox 0.4 mm | Same as `Axle9`. |
| `BBAndAxles/BBDummy.stl` | volume −0.9 % | The committed bearing stand-in has a bore of about 8.3 mm; every committed version of the code says 8.4. The STL and that code came in the same commit (a688bcc, 2023-10-25), so git cannot show which came first. |
| `BBAndAxles/BBSpacer.stl` | volume +19.5 %, bbox 0.2 mm | The committed spacer is 10 mm across, with an 8.2 mm axle hole; every committed version of the code says 10.4 across and an 8.3 mm hole. The STL and that code came in the same commit (a688bcc, 2023-10-25), so git cannot show which came first. |
| `NamePlates/P1S_*/TextP1S_*.stl` (11) | volume +23 % to +34 %, bbox up to 1.5 mm (since phase 6; +6.6 % to +15 % before) | Font. The committed text was made on Windows with Consolas (JavaCSG v1.6.0 asked OpenSCAD for it). JavaCSG `main` uses its bundled JetBrains Mono Bold instead (see phase 6 above). The same text is cut 0.4 mm into each name plate, so the plates differ in the same way but stay inside the tolerance (the text is a small part of their volume). |

The text parts cannot be regenerated as printed with JavaCSG `main`,
which has no font option. The other five need the code as it was at export time, which
is not in git. They are recorded here, not "fixed", because the
printed parts are the baseline. Tog ruled (2026-12-10) that the five are
pinned to what the code makes now; see "The tests". Any change to a part's code goes to Tog
(DELEGATION.md).
