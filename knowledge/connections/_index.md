---
type: project-node
summary: "Open before declaring a part's connection points (phase 7) — the ruled point model, Features helpers returning shape and points together, the probes and lattice scan that prove them, and the zero-difference ShapeCheck."
verified: 2026-12-11
---

# Connection points (phase 7)

Tog ruled option A of `decisions/2026-12-10-how-should-a-smartcubes-part-declare-where.md`
(2026-12-11): each point is written by the code that cuts its feature. Run 8 built it for the
bars and the clickers, run 9 for the plates, run 10 for the diagonal braces; the bearing parts
follow (their facts: `bearings/`).

## The model (`base/connection/`, `base/MadePart`)

- `ConnectionPoint` = `Kind` + position (mm, the part's as-used frame, 4 mm lattice for the
  core parts) + `Direction` (one of six) + `Turn` (FREE / QUARTER / HALF / FIXED).
- Direction: a hollow feature faces out of its face; a protruding one faces the way it sticks
  out. Two points join when they are at the same place and face opposite ways (a clicker's tip
  at its base's top plane meets a bar's hole opening on the bar face).
- Turn is the symmetry of the feature's touching surface, not of its whole shape (Tog's ruling,
  2026-12-11, `decisions/2026-12-11-should-a-connection-point-s-turn-rule-describe.md`): round
  hole, round pocket (`ROUND_POCKET`) and clicker tip FREE (the tip's outside is round), clicker base HALF (its
  flats), cross pocket (`CROSS_POCKET`) QUARTER, dimple and ball (`BALL`) FREE about their own axis. The joint rule: two
  parts turn about an axis only if every contact between them is on that axis and lets it turn;
  on the axis, a contact lets it turn if either side is FREE; off the axis (a ball in a dimple)
  it holds. So the plates decide what turns — the model in `PLAN.md` (phases 7–9).
- `Feature` = shape + points; `transform` moves both. `Features.clickerHole`, `dimple`,
  `baseClickerFeature`, `doubleBaseClickerFeature` return them.
- A pocket's point is on its axis at the face where the wide (flange) end opens, facing out:
  it meets a clicker's base point. A ball's point is its centre on the plate face, facing the
  way it sticks out: it meets a bar's dimple. `Features.crossPocket`, `roundPocket`, `ball`,
  `ballGrid`.
- `MadePart` = name, shape, points, print turn; `printShape()` is what the STL holds.
  `BasicBricks.bar`, `CrossBricks.crossBrickPart`, `Clickers.baseClicker` / `doubleBaseClicker`; the plates' `…Part` methods
  (`PlatesOld`, `BasePlates`), `SimplePlates.plate`, each instance's `madePart`. The older
  `Geometry3D` methods return `.shape()`. `PlateOfCorners` declares none: a print layout with
  corners turned 45°. The older `Part` interface (motor bricks; the plate instances keep it as a thin wrapper over `madePart`) grows into this later.

## The proofs

- Probes (test `Probes`): per kind, regions in the point's frame that must be empty or solid.
  `ProbesCanFailTest` shows each declared point rejected when moved 4 mm, turned, or given
  another kind.
- Lattice scans: the bars keep run 8's scan of the bounding-box faces (holes and dimples only, so a pocket or axle hole cut into a bar is invisible to it). The
  plates have `Probes.scanLattice`: every 4 mm lattice point inside the bounding box, all six
  directions, all seven kinds, so it sees the corner plates' inner faces; it runs on one plate
  per construction (nine), not all 28, to keep `verify` near 4 minutes. Neither sees a feature
  off the lattice or on a 45° face (braces, `PlateOfCorners`).
- Braces (`CrossBricks.crossBrickPart`, run 10): every feature is axis-aligned on the lattice; the
  two 45° faces carry none. The end-face holes run one bar width in and end inside the brace, so
  only their outer opening is declared (`outerEnd`); the hole probe needs room just beyond an
  opening, which a blind end lacks. The test writes the expected points from the grid (cells
  |a − b| ≤ w − 1 for holes, corners |a − b| ≤ w), not from the code. Its full-lattice scan
  leaves out the clicker tip: inside a cell, where three holes and the centre sphere meet, the tip
  probe fits where no tip is, so `scanLattice` with tips is only for parts without such cells
  (plates). Scans run on 2×1×1 and 2×2×2 (about 1.5 minutes for the latter).
- Scale 0.5: every part's points halve and fit half-size probes, except `SimplePlates.generatePlate`,
  whose cells, offsets and thickness are literal millimetres (left out, stated in the test).
- `ThreeAssembliesTest` with a test-code `JointRule` (run 9): Tog's three assemblies come out
  rigid / the upper bar turns / rigid. To apply the two-part rule to a structure, parts that
  hold each other merge into rigid bodies and the rule is applied again between bodies. The turn
  plate comes out a free body (its only contact is the free round pocket; its flat face on the
  bar is not a declared point): physically a clamped spacer, which changes no answer.
- Not tested yet: the turn rule itself (it follows from which helper cuts the feature). The tip
  probe expects a clicker's own flange behind the tip plane; the motor adapters' tips will need
  their own probe.
- `baseline/ShapeCheck`: every part (91 + 14 plate instances + the `SimplePlates` demo + 4
  extra bar shapes) saved before and after a step, compared by bytes, else by Manifold's
  symmetric-difference volume, zero tolerance. Run 8's bar and clicker step and run 9's plates:
  all 110 the same bytes; a 4 mm dimple shift fails it.
- Probe at resolution 32 (points do not depend on resolution; the test checks that): the 12
  catalogue bars at 128 took two minutes, at 32 about 30 s.
