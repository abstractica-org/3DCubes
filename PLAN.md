# PLAN — SmartCubes, from baseline to the editor

Ruled by Tog 2026-12-10 (`decisions/2026-12-10-set-the-goals-for-3dcubes.md`):
baseline first, then the STL files out of git, then Manifold, then on to
the editor — "I want the editor before we go online". Going online (the
download page, the editor for other people) comes after this plan and is
not part of it.

One phase per branch and pull request; each phase ends with its "Done"
true and a line in the Progress log. A phase that needs Tog's decision
writes a decision record and waits on it; the phases after it may not
start until it is ruled.

## Phases

**1. Generate and compare.** One command (`Generate`, run from
`SmartCubes/`) makes every part that has a committed STL into
`build/parts/` — never into `FinalParts/` — with the backend that made
the printed parts (OpenSCAD, JavaCSG v1.6.0). Each part is compared with
its committed STL: volume, bounding box, surface area. The numbers of
every committed STL are written to `baseline/parts.tsv` (small text,
kept in git), with a note per part that differs and why. Done: every
committed part is generated, or listed with the reason it cannot be.

**2. Pin.** JUnit tests check each generated part against
`baseline/parts.tsv` within a stated tolerance; each test is shown able
to fail. Done: `mvn verify` runs them all.

**3. The two bugs.** `Plate8x1` builds an 8×1 plate (it has no committed
STL); `axle(1)` reproduces the committed `Axle1.stl`. Done: both pinned
by tests.

**4. README with pictures.** What the system is and what it builds, with
pictures rendered from the parts; the overview page in csgworkshop gets
3D views of them. Done: a newcomer can see every kind of part and which
file to print.

**5. STL files out of git** (ruled). First every committed STL is kept
outside git as a release asset ("printed baseline, 2026-12"), so the
exact printed meshes stay available; then they are removed from the
tree, `*.stl` under `FinalParts/` is ignored, and `Generate` makes them
on demand. Two questions go to Tog as records: the Bambu Studio print
projects (`.3mf`, 34 MB — kept until he decides), and whether to rewrite
the history so a clone shrinks from 125 MB (rewriting is his call).
Done: no STL in the tree; the baseline tests still pass.

**6. Manifold** (ruled). JavaCSG from `main` (pinned by commit through
JitPack until the 2.0.0 release on Maven Central), Manifold as the
backend. Every part is made on both backends with csgworkshop's
comparison harness; every difference is explained, and the baseline
tests pass on Manifold. Done: SmartCubes builds and tests with no
OpenSCAD installed.

**7. Parts that know their connections.** Each part declares its
connection points next to its geometry: holes (position, axis, kind:
through, clicker seat, bearing seat), dimples and balls, axle ends, on
the 16 mm grid. A decision record on the model comes first (CSGBlox's
`Part`/`Assembly` is the first draft). Tests prove the declarations
match the geometry: a declared hole is really there. Done: every part
in the catalogue declares its connections.

**8. Assemblies and rules.** An assembly is parts placed on the grid
and joined at connection points; rules say what may join (a clicker in
two aligned holes, a plate's balls in dimples, an axle in a bearing),
and nothing may overlap (checked with Manifold). An assembly is saved
as a file and gives a parts list and the print files. Done: the printer
stand exists as an assembly file that passes every rule.

**9. The editor.** A graphical builder: place parts by snapping
connection points, turn, remove, undo, see rule breaks at once, and get
the parts list and print files. It runs in the browser (Tog,
2026-12-10): a Java server owns the parts, the connection points, the
rules and the geometry (phases 7 and 8, Manifold), and the page is a
thin 3D view and the clicks, built on the same three.js view as the
overview page's 3D views. The page may be plain JavaScript
(Tog, 2026-12-10: "javascript is ok as long as I do not have to write or
read it"): kept to the view and the clicks, written and maintained by
AI, never something Tog has to read; everything that matters lives in
the Java server. The same design is what later goes online. Done: Tog builds the printer stand in
the editor.

## Progress

- 2026-12-10 (foundation session 86265b00): onboarded; goals ruled as
  this plan; the cardboard spool adapter removed (#3); licence
  Apache-2.0 (#4).
- 2026-12-10 (run 1): FunWithCubes removed from `main` and kept at the
  tag `funwithcubes-final` (Tog's ruling in conversation with foundation
  session 86265b00, his words "I think we should do both", passed on by that
  session's message to this project); wording prepared for the repo's rename to SmartCubes (the
  rename itself is the foundation's).
- 2026-12-10 (run 1, phase 1): `Generate` makes all 91 committed STLs
  into `SmartCubes/build/parts/`; `baseline/parts.tsv` holds their
  numbers. 75 agree with the committed files within the stated
  tolerances, 16 differ, each with its reason in
  `SmartCubes/baseline/README.md`: five bearing parts were exported from
  code states never committed, and eleven name-plate texts use the
  Consolas font, which this machine lacks. `Axle1.stl` turns out to be
  `BBAxlesAndPlatesOld.axle(1)`, and `TTMotorBrick.stl` is the bolt
  variant.
- 2026-12-10 (run 2, phase 2): JUnit 5 and Surefire (test scope only);
  `mvn verify` runs 82 tests in about a minute: the 75 agreeing parts
  generated and checked against `baseline/parts.tsv`, a coverage test that
  every committed part is pinned or left out with its decision record (the
  five bearing parts, the 11 name-plate texts), and tests of the measuring
  code. Each was shown able to fail by a one-line change
  (`SmartCubes/baseline/README.md`).
- 2026-12-10 (run 3, phase 3): Tog's ruling on the five bearing parts
  carried out (pinned to today's code in `baseline/code-pins.tsv`);
  `Plate8x1` builds an 8×1 plate and `axle(1, false)` reproduces the
  committed `Axle1.stl`, both pinned; 102 tests.
- 2026-12-10 (run 4, phase 4): the README shows every kind of part in
  pictures rendered from the committed STLs (`tools/pictures/render.py`
  → `docs/pictures/parts/`), and `docs/parts.md` lists every committed
  file with its size, what it is and its print projects. The 3D views on
  csgworkshop's overview page are csgworkshop's to build (another repository;
  csgworkshop is not a registered project, so run 4 could not message it —
  left to Tog in run 4's report).
- 2026-12-10 (run 5, phase 5): every committed STL (92: the 91 parts and
  a stray OpenSCAD export in `out/html/`) kept byte for byte in the
  GitHub release `printed-baseline-2026-12` (one zip and `SHA256SUMS.txt`,
  checked against `parts.tsv` after downloading it back), then removed
  from the tree; `*.stl` under `FinalParts/` is ignored. `Generate`,
  `mvn verify` (102 tests) and `Baseline compare` work with no STL in the
  tree; `render.py` reads `build/parts/` (or `--from` the unzipped
  release). Two records for Tog: the `.3mf` print projects
  (`decisions/2026-12-10-what-should-happen-to-the-21-bambu.md`) and
  rewriting the history
  (`decisions/2026-12-10-should-the-git-history-be-rewritten-so.md`).
- 2026-12-10 (run 6, phase 6): SmartCubes on JavaCSG `main` (commit
  `350693f` through JitPack), Manifold the default backend. All 91 parts
  made on both backends and compared (`Backends`, csgworkshop's method
  reproduced here; `baseline/backends.tsv`): all agree, 69 the same solid (shape difference 0),
  the 22 name-plate parts within 0.09 %. `mvn verify` passes with no
  OpenSCAD installed (105 tests; `NoOpenSCADTest`). JavaCSG `main` needs
  Java 22+ to run; the pom still says 21
  (`decisions/2026-12-10-smartcubes-now-needs-java-22-to-run.md`). The name-plate lettering is now
  JavaCSG's bundled JetBrains Mono Bold (pictures in
  `docs/pictures/phase-6/`); the font record was rewritten to ask whether
  to pin it. The CmdLine copy stays for `Generate --backend openscad`;
  deleting it is the CmdLine record.
- 2026-12-10 (run 7, phase 7 first step): the connection-model record
  written (`decisions/2026-12-10-how-should-a-smartcubes-part-declare-where.md`;
  recommended: points with kind, position, direction and turn rule,
  declared by the code that cuts the feature). CSGBlox's draft holds no
  connections. Phase 7 waits on the ruling.
- 2026-12-11 (run 8, phase 7, bars and clickers): Tog ruled A (points written by the
  code that cuts the feature). The model is in `base/connection/` (kind, position,
  axis direction, turn rule) and `base/MadePart` (name, shape, points, print turn);
  `BasicBricks.bar` and `Clickers` declare every hole opening, dimple, clicker tip and
  base. Tests prove each point with probes, a lattice scan of the bars' faces finds no
  undeclared hole or dimple, and the probes are shown to reject moved, turned or wrong-kind points.
  `baseline/ShapeCheck` made 110 parts before and after: all the same bytes. Pictures
  in `docs/pictures/phase-7/`. Next: the other parts, one family per step.

