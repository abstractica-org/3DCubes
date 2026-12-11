---
type: project-node
summary: "Open before declaring a part's connection points (phase 7) — the ruled point model, Features helpers returning shape and points together, the probes and lattice scan that prove them, and the zero-difference ShapeCheck."
verified: 2026-12-11
---

# Connection points (phase 7)

Tog ruled option A of `decisions/2026-12-10-how-should-a-smartcubes-part-declare-where.md`
(2026-12-11): each point is written by the code that cuts its feature. Run 8 built it for the
bars and the clickers; the other parts follow.

## The model (`base/connection/`, `base/MadePart`)

- `ConnectionPoint` = `Kind` + position (mm, the part's as-used frame, 4 mm lattice for the
  core parts) + `Direction` (one of six) + `Turn` (FREE / QUARTER / HALF / FIXED).
- Direction: a hollow feature faces out of its face; a protruding one faces the way it sticks
  out. Two points join when they are at the same place and face opposite ways (a clicker's tip
  at its base's top plane meets a bar's hole opening on the bar face).
- Turn is the symmetry of the feature's touching surface, not of its whole shape (Tog's ruling,
  2026-12-11, `decisions/2026-12-11-should-a-connection-point-s-turn-rule-describe.md`): round
  hole, round pocket and clicker tip FREE (the tip's outside is round), clicker base HALF (its
  flats), cross pocket QUARTER, dimple and ball FREE about their own axis. The joint rule: two
  parts turn about an axis only if every contact between them is on that axis and lets it turn;
  on the axis, a contact lets it turn if either side is FREE; off the axis (a ball in a dimple)
  it holds. So the plates decide what turns — the model in `PLAN.md` (phases 7–9).
- `Feature` = shape + points; `transform` moves both. `Features.clickerHole`, `dimple`,
  `baseClickerFeature`, `doubleBaseClickerFeature` return them.
- `MadePart` = name, shape, points, print turn; `printShape()` is what the STL holds.
  `BasicBricks.bar`, `Clickers.baseClicker` / `doubleBaseClicker`. The older `Part` interface
  (plates, motor bricks) is to grow into this as the phase reaches them.

## The proofs

- Probes (test `Probes`): per kind, regions in the point's frame that must be empty or solid.
  `ProbesCanFailTest` shows each declared point rejected when moved 4 mm, turned, or given
  another kind.
- Lattice scan: the hollow probes at every 4 mm lattice point of every bounding-box face; the
  set found must equal the declared holes and dimples. Its limits: it sees only the kinds it is
  given and only faces of the bounding box, so a pocket or axle hole cut into a bar, or a feature
  on an inner face (bent corner plates) or a 45° face (braces), is invisible to it until the scan
  is extended — extend it as each family is done.
- Not tested yet: the turn rule (it follows from which helper cuts the feature); the plates step adds the three-assembly test (`PLAN.md`). The tip probe
  expects a clicker's own flange behind the tip plane; the motor adapters' tips will need their
  own probe.
- `baseline/ShapeCheck`: every part (91 + 14 plate instances + the `SimplePlates` demo + 4
  extra bar shapes) saved before and after a step, compared by bytes, else by Manifold's
  symmetric-difference volume, zero tolerance. Run 8's bar and clicker step: all 110 the same
  bytes; a 4 mm dimple shift fails it.
- Probe at resolution 32 (points do not depend on resolution; the test checks that): the 12
  catalogue bars at 128 took two minutes, at 32 about 30 s.

## Facts for the plates and bearings (session f31c9028, 2026-12-11, read from the code)

- Square plates (`squarePlate`, `simplePlate(…, false)`, `tile(false)`): cross pockets
  (`doubleClickerBaseCutout`, two 7 mm slots: QUARTER) on one face, balls (`ballAddonGrid`) on
  the other, which sit in the bar's dimples off the clicker axis and so hold the plate to the bar.
- `turnPlate`: a 24 mm round disc with a round pocket and **no balls** — nothing holds it to
  either part; it is a 4 mm spacer the same thickness as a square plate, so it swaps in.
- Corner plates (`insideCorner`, `outsideCorner`, from `tile(true)`): round pockets, but their
  balls sit in two bars, so they hold the joint rigid by position (Tog: plates around a joint
  stiffen and strengthen it).
- `BBPlate` is FunWithCubes' `getThrustBBPlate` carried forward (same seat: 16.1 mm cylinder,
  then a cone). Two of them hold a thrust bearing's two rings; the inserts (`bbPlate2Extension`:
  cross key 1.4 mm, 10.8 mm boss into the part's hole) make `BBPlateAxleFree` (9 mm hole) and
  `BBPlateAxleLock` (grips the axle's flats and keyway). `BBPlate2Kit.3mf` = 4 plates, 2 free,
  2 lock inserts. The recipe and the lock's weakness are in `PLAN.md`.
- Printer clearances (`clickTolerance`, the cutout adjustments) are added unscaled; shape
  dimensions and point positions go through `scale`. The `scale1/ballbearings` code is fixed
  millimetres (bought 16 mm bearing).
- A 3D page of the bars' and clickers' points and a clicker joined into a bar, built from the
  points alone: https://claude.ai/artifact/AUvJwhYUkjcJqKQzgREpuP (private to Tog; data from
  commit `91db323`, before the tip became FREE).
