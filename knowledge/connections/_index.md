---
type: project-node
summary: "Open before declaring a part's connection points (phase 7) — the ruled point model, the Features helpers returning shape and points, the wheel's and tyre's points. Two children — proofs (probes, scans, ShapeCheck) and bearings (the bearing parts' facts)."
verified: 2026-12-11
---

# Connection points (phase 7)

Tog ruled option A of `decisions/2026-12-10-how-should-a-smartcubes-part-declare-where.md`
(2026-12-11): each point is written by the code that cuts its feature. Run 8 built it for the
bars and the clickers, run 9 for the plates, run 10 for the diagonal braces, run 11 for the
bearing joint's plates, inserts and bearing stand-in, run 12 for the axles, run 13 for the bearing
housing, its rings and support plate (their facts: `bearings/`), run 14 for the thin spacer, run 15 for the axle lock,
run 16 for the wheel and tyre (phase 7's last family).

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
  tyre's friction holds it in practice). The older `Part` interface (motor bricks; the plate instances keep it as a thin wrapper over `madePart`) grows into this later.

## The proofs

Probes per kind, lattice scans, the scale 0.5 check, Tog's three assemblies and the
zero-difference `ShapeCheck`, with each one's limits: `proofs/`.
