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

## The model behind phases 7–9

Worked out with Tog in conversation on 2026-12-11. In his words: "This
entire system is designed around the 16mm grid", and "the plates decides
what can turn and what cannot". Four layers, each resting on the one
before:

1. **The grid.** Cells of 16 mm. Every structural part is lined up with
   the axes and placed in whole cells; connection points lie on a
   lattice of quarter cells (4 mm). The grid size is a parameter:
   structures are described in cells and points in quarter cells;
   millimetres appear only in the part code and the recipes (`scale`,
   with printer clearances kept absolute, as `Features` already does).
   Tog thinks the system could be resized to an 8 mm grid when printed
   with a 0.2 mm nozzle. That is a later decision, after a test print of
   bars, plates and clickers at that size. Bought parts (the 16 mm ball
   bearing, motors) do not scale, so their recipes are made per grid
   size.
2. **Structures: parts and joints.** A structure is bars (and other
   structural parts) in grid cells, joined by joints. A joint sits on an
   axis through a hole in each part and is one of two kinds:
   - **fixed**, at one of the four quarter turns about its axis. That is
     the grid's own symmetry: any other angle would leave the grid.
   - **rotating**, either plain or with a ball bearing. A bearing joint
     can also pass turning force along its axle (driven: a wheel or gear
     on the axle; later perhaps the motors).

   Every joint takes the same half cell (8 mm) between the two parts. So
   joined bars stay on the grid (24 + 8 = 32 mm, two cells), and one
   kind of joint can replace another without moving anything.
3. **Recipes.** Each kind of joint becomes real parts:
   - fixed: double clicker + square plate + square plate. Plates around
     the joint (corner and side plates) stiffen and strengthen it where
     the layout allows.
   - rotating, plain: double clicker + square plate + turn plate, with the
     turn plate toward the bar that turns.
   - rotating, bearing: `BBPlate` + 16 mm thrust ball bearing + `BBPlate`
     (3.6 + 0.6 + 3.6 = 7.8 mm by the code's numbers, designed for 8);
     each plate holds one of the bearing's two rings, and the bearing is
     what turns. `BBPlate` is FunWithCubes' thrust-bearing plate carried
     forward, so this joint also takes load along the axis. An axle runs
     through both parts and holds the stack together (head on one side,
     snap lip on the other). An insert sits in each `BBPlate`'s cross
     recess, with its round boss in the part's hole: the free insert
     (`BBPlateAxleFree`) lets the axle spin, and the lock insert
     (`BBPlateAxleLock`) grips its flats and keyway. A plain bearing joint
     uses two free inserts. A driven one uses a lock insert on the side
     that passes the turning force, but in Tog's words it "can't take a
     lot of turning force without deforming" (2026-12-11), so a
     stronger lock is a later design question, to be settled with a test
     print. The print project `BBPlate2Kit.3mf` holds two joints: 4
     `BBPlate`, 2 free and 2 lock inserts.

   A test per recipe proves that it lands on the grid.
4. **Points and the joint rule**
   (`decisions/2026-12-11-should-a-connection-point-s-turn-rule-describe.md`).
   A point's turn rule is the symmetry of its touching surface. Two
   parts can turn about an axis only if every contact between them lies
   on that axis and lets it turn. A contact on the axis lets it turn if
   either side is free; a contact off the axis (a ball in a dimple)
   holds it. A test per recipe uses this rule to check the recipe does
   what its kind says: fixed comes out rigid, rotating comes out
   turning.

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
match the geometry: a declared hole is really there. Each point's turn
rule is the symmetry of its touching surface (ruled 2026-12-11). The
point checks also run at `scale` 0.5, so any dimension that ignores the
grid size shows up before anything is printed. Done: every part in the
catalogue declares its connections.

**8. Structures, joints and rules.** An assembly is a structure (see
the model above): parts in grid cells joined by fixed or rotating
joints. Each kind of joint has a recipe that adds the clickers, plates
and bearings, and a test per recipe proves that it lands on the grid and
does what its kind says (rigid or turning, by the joint rule). Rules say
what may join (a clicker in two aligned holes, a plate's balls in
dimples, an axle in a bearing), and nothing may overlap (checked with
Manifold). Movement is checked on the structure itself: a rotating
joint that another join holds still, or a loop of rotating joints that
locks, is reported. An assembly is saved as a file holding each part
with its placement and each joint's choices (kind, plain or bearing,
stiffening plates), not its clickers and plates one by one. A joint's
quarter turn is read from the placements, not stored (Tog, 2026-12-13).
It gives the parts list and the print files. Done: the printer stand
exists as an assembly file that passes every rule.

**9. The editor.** A graphical builder: place bars in grid cells and
join them by picking each joint's kind (fixed at a quarter turn, or
rotating, plain or bearing), and the editor adds the clickers and
plates. You can turn, remove and undo, see rule breaks at once
(including a joint that cannot move as its kind says), and get the
parts list and print files. It runs in the browser (Tog,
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
- 2026-12-11 (session f31c9028, with Tog): run 8's pull request merged
  (#17). Four rulings carried out (#18): Java 22 in the pom; the 11
  name-plate texts pinned to today's code, so all 91 parts are pinned;
  the CmdLine copy deleted; the print projects kept. `mvn verify`: 150
  tests. Tog ruled what a turn rule means (the symmetry of the touching
  surface, with the joint rule and his three assemblies as examples).
  The model behind phases 7–9 written in from the same conversation:
  the grid as the base, structures of parts and joints, recipes per kind
  of joint, the joint rule checking every recipe, the grid size as a
  parameter. A 3D page shows the bars' and clickers' points and a
  clicker joined into a bar, built from the declared points alone.

- 2026-12-11 (run 9, phase 7, plates): every plate declares its points — new
  kinds cross pocket (QUARTER), round pocket (FREE) and ball (FREE); the
  turn plate has one round pocket and no balls; `PlateOfCorners` (a print
  layout, corners at 45°) declares none. Probes for the new kinds, shown to
  reject moved, turned and wrong-kind points; a full-lattice scan of one
  plate per construction (corner plates' inner faces included); every
  part's points checked at `scale` 0.5 (only `SimplePlates.generatePlate`
  ignores scale); Tog's three assemblies, built from the points with the
  joint rule, come out rigid / turning / rigid. `ShapeCheck`: all 110 parts
  the same bytes. `mvn verify`: 229 tests. Next: the diagonal braces, then
  the bearing parts.
- 2026-12-11 (run 10, phase 7, diagonal braces): `CrossBricks.crossBrickPart`
  declares every hole opening and dimple: top and bottom faces, and the four
  end faces. The end-face holes are blind (they end inside the brace), so only
  their outer opening is a point. The 45° faces carry no feature. The hole
  probe now also needs room just beyond the opening, so a blind end is not
  taken for one. The expected points are written from the grid, not from the
  code; a full-lattice scan (2×1×1, 2×2×2) finds exactly them, with every kind
  but the clicker tip (inside a cell its probe fits where no tip is; nothing
  sticks out of a brace). Scale 0.5 checked. `ShapeCheck`: all 110 parts the
  same bytes. `mvn verify`: 246 tests, about 7 minutes. Next: the bearing parts.
- 2026-12-11 (runs 11–17, phase 7, the rest): the bearing parts (runs 11–15),
  the wheel and tyre (run 16), and in run 17 the printer-stand foot, the
  name plates (their text inlays declare none) and the four motor adapters
  and clickers (new kinds `CLICKER_TAIL`, `TAIL_SLOT`) declare their points;
  facts in `knowledge/connections/`. Left: the two motor bricks, each a print
  file of several bolted pieces — how they declare their joins waits on
  `decisions/2026-12-11-the-two-motor-bricks-are-each-printed.md`. Then
  phase 7 is done. `ShapeCheck`: all 110 parts the same bytes. `mvn verify`:
  317 tests.
- 2026-12-12 (run 18, phase 7 done): Tog ruled the two motor bricks are each
  one assembled brick. Both declare their points on the assembled brick, in
  the bars' frame; a layout step makes the print files. `ShapeCheck`: all 110
  parts the same bytes. Every part in the catalogue declares its connections,
  but for `PlateOfCorners` (a print layout) and the name plates' text inlays.
- 2026-12-12 (run 18, phase 8 first step, built 2026-12-11): the
  structure model in `structure/` — bars in grid cells at one of 24 turns,
  joints (fixed, turning plain, turning with bearing) taking the half cell,
  recipes for fixed and plain, the joint rule moved into main, and a check
  that reports a turning joint held still. 192 recipe cases at scale 1 and
  0.5. Merged after the motor-brick ruling closed phase 7. `mvn verify`:
  526 tests. Saving to files waits on
  `decisions/2026-12-11-should-a-joint-in-a-saved-structure.md`.
- 2026-12-12 (run 19, phase 8, second step): the bearing joint's recipe
  (`BBPlate` and free insert on each side, the thrust bearing between; 16 mm
  grid only) without its axle, whose ends wait on
  `decisions/2026-12-12-what-holds-the-ends-of-the-axle.md`. The joint rule
  adds up turns about one axis through other parts, so two joints on
  different axes hold each other also through a bearing. The structure check
  reports any two parts that overlap (Manifold). No part's code changed.
  `mvn verify`: 581 tests.
- 2026-12-12 (run 20, phase 8, third step): the structure check reports a
  loop of turning joints that locks (`TurningLoops`). `PartsList` counts
  what a structure is built from and writes one print file per printed
  part. No part's code changed. `mvn verify`: 608 tests.
- 2026-12-12 (run 21, phase 8, fourth step): a joint can be given
  stiffening plates (long plate, side corner, inside corner, outside
  corner), each with its base clickers, and the structure lists the ones
  there is room for. A plate's tile can stand in for another joint's own
  plate. Picture: `docs/pictures/phase-8/stiffening-plates.png`. No part's
  code changed. What is left of phase 8 waits on three open records in
  `decisions/` (the axle's ends, the quarter turn in a saved structure, the
  printer stand's layout).
- 2026-12-13: Tog ruled two of them from the project pages. The quarter
  turn is read from the placements, as built. The axle's ends rest on a
  bearing plate and a bearing on each outer face. Both the axle and saving
  to files can now be built.
- 2026-12-14: Tog described the printer stand (a photo, corrected on a 3D
  model); its layout is in `knowledge/structures/printer-stand/`.
- 2026-12-15 (run 22): flush flat plates over several joints and the plate
  chooser, as Tog ruled that morning.
- 2026-12-15 (run 23, phase 8): the bearing joint's axle, as ruled (a
  bearing plate and a bearing on each far face; bearing joints on one axis
  share one axle); structures saved to and read from a text file
  (`StructureFile`); the printer stand built from Tog's layout and saved as
  `SmartCubes/structures/printer-stand.txt` with the chooser's plates. It
  passes every check. Its plates are the chooser's flush ones, not the
  square and long plates Tog's own stand has: whether the file should hold
  his is open. No part's code changed.
- 2026-12-16 (run 26, phase 9): the editor's server as Tog ruled (Javalin,
  Jackson, its own module `editor/`); a page draws the printer stand.
- 2026-12-16 (run 27, phase 9): the first clicks: pick a part, add a bar
  against the picked face, turn a part a quarter turn, remove it (its
  joints and the plates on it go too), undo; each click answered with what
  changed and a quick check (`Structure.check(recipes, changed)`), the full
  check on a button. No part's code changed.
- 2026-12-16 (run 28, phase 9): joining: pick two parts and a joint kind
  (fixed, turning, on a bearing); unjoin, save to the loaded file, the
  parts list.
- 2026-12-16 (run 29, phase 9): plates and print files: the plate chooser
  on the whole structure (one undo step, bare joints listed), a
  stiffening plate by hand, removing one plate, print files at resolution
  128 (never into `FinalParts`); the server answers only its own page. No
  part's code changed. What phase 9 lists is built; its "done" is Tog
  building the printer stand in the editor.
