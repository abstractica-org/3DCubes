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

Generate has been run on Linux only. On Windows it is untested: it does not look for `openscad.exe` on PATH, and a quoted `OPENSCAD` path may not survive `cmd.exe /c`.

Generating all 91 parts takes about a minute (the slowest,
`PlateOfCorners`, 3 s).

**OpenSCAD.** JavaCSG v1.6.0 renders through OpenSCAD
(`--backend=manifold`). `Generate` uses `$OPENSCAD` if set, else
`openscad` on PATH, else `~/.local/opt/openscad/openscad`, and stops with
a message if none is found. The numbers here were made with OpenSCAD
2026.12.08.

**The CmdLine shadow.** `src/main/java/org/abstractica/cmdline/CmdLine.java`
replaces CmdLine v0.1.0, whose `Runtime.exec("sh -c " + cmd)` drops every
argument, so `saveSTL` could not work on Linux (on Windows it runs
`cmd.exe /c` as v0.1.0 did). It also adds the `OPENSCAD` lookup that
Generate's fallback uses, and a time limit. Upstream CmdLine
v0.1.1 fixes the bug but has neither extra; whether to move to it (a
pom change, Tog's) is in
`decisions/2026-12-10-should-smartcubes-move-to-cmdline-v0-1-1-the.md`.
At the latest it goes away with phase 6
(Manifold, no OpenSCAD). OpenSCAD writes no cache into the tree: the
`.scad` file beside each STL in `build/parts/` is deleted after export,
and `build/` is ignored by git.

## The tests (phase 2)

```bash
mvn -o verify      # about a minute; needs OpenSCAD, found as above
```

- `PinnedPartsTest` makes each of the **80** pinned parts into
  `target/test-parts/` and checks it against its row in `parts.tsv` (or,
  for the five bearing parts, `code-pins.tsv`; see below) with
  the same rule and tolerances as `compare` (`Baseline.judge`), and that
  the mesh is closed. It reads the numbers from the table, not from the STL
  files, so it works with the STLs out of git (phase 5). Without
  OpenSCAD its set-up stops with the message saying what to set, and the
  build fails; it never skips.
- **The five bearing parts are pinned to today's code** (`Axle5`, `Axle9`,
  `Axle13`, `BBDummy`, `BBSpacer`). Tog ruled so on 2026-12-10
  (`decisions/2026-12-10-five-bearing-parts-should-the-code-be.md`). Their
  numbers, measured from what `Generate` makes, are in `code-pins.tsv`;
  `parts.tsv` keeps the printed files' numbers, and `compare.tsv` still
  reports them as differing from the printed files, which is true.
- The **11** name-plate texts are left out, with the decision record that
  says why
  (`decisions/2026-12-10-the-printer-name-plate-text-comes-out-in.md`), in
  `src/test/java/.../baseline/NotPinned.java`. The 11 name-plate bodies
  are pinned.
- `PinCoverageTest` checks that `parts.tsv`, `Generate` and the not-pinned
  list agree: every committed part is pinned or left out with a reason;
  and that `code-pins.tsv` holds exactly the five ruled parts.
- `PlateInstancesTest` (phase 3) makes the 14 fixed-size plates in
  `plates/instances/` and checks each is as many 16 mm cells as its name
  says, against `Plate1x1`. None of them has a committed STL.
- `MeasureTest` checks the measuring stick on a box whose numbers are known
  by hand (binary and ASCII), and the tolerance edges of `judge`.
- OpenSCAD's log goes to `target/surefire-reports/`, not the console.

**Shown able to fail** (2026-12-10, each a one-line change, then undone):
every row's volume in `parts.tsv` +1 % → all 75 pin tests fail; a brick's
height 16·z + 8 → 16·z + 8.1 in `BasicBricks` → the 12 cubes fail;
the volume or area formula, the closed check or the ASCII reader in
`Measure` broken → `MeasureTest` fails; each tolerance widened in
`Baseline` → `MeasureTest` fails; a wrong path, a missing record or one
part fewer in `NotPinned`, or a part dropped from `Generate` →
`PinCoverageTest` fails; `OPENSCAD=/nonexistent` → the build fails: `PinnedPartsTest`'s set-up
stops with that message (one class-level error, not 75 failures).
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
| `NamePlates/P1S_*/TextP1S_*.stl` (11) | volume +6.6 % to +15 %, bbox up to 1.4 mm | Font. JavaCSG writes `font = "Consolas:style=Regular"`. Consolas is a Windows font; this Linux machine has no Consolas, so fontconfig puts in "WenQuanYi Zen Hei Mono". The committed text was made with the real Consolas. With Consolas installed, the text should match. The same text is cut 0.4 mm into each name plate, so the plates differ in the same way but stay inside the tolerance (the text is a small part of their volume). |

The text parts can be regenerated faithfully only where Consolas is
installed. The other five need the code as it was at export time, which
is not in git. They are recorded here, not "fixed", because the
printed parts are the baseline. Tog ruled (2026-12-10) that the five are
pinned to what the code makes now; see "The tests". Any change to a part's code goes to Tog
(DELEGATION.md).
