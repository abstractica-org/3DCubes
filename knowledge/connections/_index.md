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
- Turn is the feature's own symmetry (round hole FREE, flat-sided clicker HALF); whether a
  joint turns follows from both sides and its other points — phase 8's rule. This refines the
  record's wording ("whether a joint there may turn"; "balls in dimples lock a joint"); put to
  Tog in `decisions/2026-12-11-should-a-connection-point-s-turn-rule-describe.md`.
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
- Not tested: the turn rule (it follows from which helper cuts the feature). The tip probe
  expects a clicker's own flange behind the tip plane; the motor adapters' tips will need their
  own probe.
- `baseline/ShapeCheck`: every part (91 + 14 plate instances + the `SimplePlates` demo + 4
  extra bar shapes) saved before and after a step, compared by bytes, else by Manifold's
  symmetric-difference volume, zero tolerance. Run 8's bar and clicker step: all 110 the same
  bytes; a 4 mm dimple shift fails it.
- Probe at resolution 32 (points do not depend on resolution; the test checks that): the 12
  catalogue bars at 128 took two minutes, at 32 about 30 s.
