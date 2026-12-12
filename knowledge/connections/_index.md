---
type: project-node
summary: "Open before declaring a part's connection points (phase 7) — the ruled point model, the Features helpers returning shape and points, the wheel, tyre, motor bricks and adapters, printer stand and name plates. Two children — proofs and bearings."
verified: 2026-12-12
---

# Connection points (phase 7)

Tog ruled option A of `decisions/2026-12-10-how-should-a-smartcubes-part-declare-where.md`
(2026-12-11): each point is written by the code that cuts its feature. Run 8 built it for the
bars and the clickers, run 9 for the plates, run 10 for the diagonal braces, run 11 for the
bearing joint's plates, inserts and bearing stand-in, run 12 for the axles, run 13 for the bearing
housing, its rings and support plate (their facts: `bearings/`), run 14 for the thin spacer, run 15 for the axle lock,
run 16 for the wheel and tyre (phase 7's last family), run 17 for the single-piece motor adapters, the printer stand
and the name plates, run 18 for the two motor bricks: every part in the catalogue is done (`PlateOfCorners` and the text inlays declare none, on purpose).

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
  `BasicBricks.bar`, `CrossBricks.crossBrickPart`, `Wheels.wheelPart` / `tirePart`, `Clickers.baseClicker` / `doubleBaseClicker`; the plates' `…Part` methods
  (`PlatesOld`, `BasePlates`), `SimplePlates.plate`, each instance's `madePart`. The older
  `Geometry3D` methods return `.shape()`. `PlateOfCorners` declares none: a print layout with
  corners turned 45°. The wheel (`Wheel`, run 16): its hub is a one-cell brick along z, a clicker hole (`HOLE` at
  z = 0 and 24) and four dimples per end face at (±8, ±8), from `Features.clickerHole` and `dimpleGrid`; the
  tyre sits in its rim's groove: `RIM` on the wheel and `TYRE` on the tyre (`Tire`), each on the axis at the
  mid-plane (z = 12), one facing each way (it fits either way up), free by the turn rule (round; the stretched
  tyre's friction holds it in practice).
- Run 17: the motor adapters in `Features` (`…Part` methods; the old `get…` return `printShape()`), as used before
  their print turn: `TTMotorAxle2` a clicker whose base runs on 21.2 mm below its flange (`CLICKER_BASE` z = 21.2,
  `CLICKER_TIP` 25.2, +z); `ServoMotorClicker` base and tip at 0 and 4 plus `CLICKER_TAIL` at the 4 mm tail's end
  (z = -4, -z, half), which goes into `ServoMotorAdapter`'s `TAIL_SLOT` (its floor, z = 5.6, +z, half; the clicker's
  base plane then meets the adapter's top, 9.6); `ServoBallBearingClicker` base and tip facing -z at -9 and -13. All but
  the adapter print turned 90° about x. Where a part meets a bought one (D shaft, spline, 22 mm bearing, the printer's
  foot): no point. `PrinterStand`: four blind `HOLE`s and 16 `DIMPLE`s on its bottom face; `NamePlateP1S_n`: two rows
  of `BALL`s on top and two `CROSS_POCKET`s, as a plate; the `TextP1S_n` inlays declare none (fused in the print). The older `Part` interface is a thin wrapper over `madePart` for the motor bricks and the plate instances.
- The motor bricks (run 18): each file holds several pieces bolted into one brick, and Tog ruled (2026-12-12) that the part is
  the assembled brick. Its `shape` and points are the assembled one's; `MadePart.printLayout` is the pieces on the bed, what
  the STL holds (`null` for every other part). Both sit in the bars' frame, first cell centred on (12, 12, 12), so a structure
  places them like a bar. `TTMotorBrick8x1x1Bolts.madePart`: an 8 by 1 by 1 bar with points on its two end cells only.
  `MG996RBrick.madePart`: a mount of 1 by 5 by 3 cells, its arms reaching on along +x from x = 24, where it has no points.
  The servo file is three bodies: the mount with both lower clamp halves, and two lids. A hole open at one end only keeps
  that end's point (`Feature.onlyFacing`). `TTMotorBrick8x1x1` (no bolts, never printed) declares none.

## The proofs

Probes per kind, lattice scans, the scale 0.5 check, Tog's three assemblies and the
zero-difference `ShapeCheck`, with each one's limits: `proofs/`.
