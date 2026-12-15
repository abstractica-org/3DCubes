---
type: project-node
summary: "Open before changing the flush flat plates (TWO, THREE, L, T, X) or `PlateChooser` — the shapes and weights, the candidate rules, collisions, the exact choice and its bound, what it costs and where it is slow."
verified: 2026-12-15
---

# The flat plates and the plate chooser (run 22)

Code: `structure/FlatPlate.java`, `JointRecipes.flatPlateParts`, `Structure.addPlate`, `structure/PlateChooser.java`. Tests: `FlatPlateTest`, `PlateChooserTest`. Ruling: `decisions/2026-12-15-how-should-a-structure-s-stiffening-plates-be-chosen.md`. Tog's plate rules: the parent node.

## The flat plates over several joints

`FlatPlate`: a flush flat plate, its faces looking `facing`, its tiles on cells' faces two cells apart in one plane. A structure holds a list of them (`Structure.addPlate`, `plates()`); their parts are named "plate k: ..." (a placed part may not be named so).

| Shape | Part | Tiles | Weight |
|---|---|---|---|
| TWO | `FlatPlate2` | 2 in a line | 1 |
| THREE | `FlatPlate3` | 3 in a line | 2 |
| L | `FlatPlateL` | a centre and 2 arms at a right angle | 3 |
| T | `FlatPlateT` | a centre and 3 arms | 4 |
| X | `FlatPlateX` | a centre and 4 arms | 5 |

- Each is `SimplePlates.plate(filled, holes)`: the tiles and the cell between each two neighbouring tiles filled, a cross pocket at every tile. They end flush: no 4 mm extra. New parts: no existing part's code changed.
- Placed by matching the made tiles' pockets to a quarter cell out from each tile's face, +z into the parts; the first of the four turns in the plane that matches is used (a TWO or THREE matches two, which give the same plate).
- Their tiles go through the same checks as a stiffening plate's (`jointProblems`: hole, dimples, a face covered twice, standing in), with a cross pocket. Each tile gets a base clicker, but a tile on a joint's face stands in for its square plate and the joint's double clicker goes through it.
- 16 mm grid only: `SimplePlates` gives its squares in millimetres, not through the scale. At another scale `jointProblems` says so and the chooser offers only corners.

## The plate chooser

`PlateChooser` does what the ruling asks, in three steps.

1. **Candidates.** Every flat plate of each shape and turn whose tiles all lie on faces with a hole and four dimples; each two neighbouring tiles on one part, or on the two parts of a fixed joint at its two cells on the axis (the plate spans that joint); at least one joint spanned; every filled cell over a face with a hole or over a spanned joint's gap (rule 2, on the lattice); all its parts fixed to each other through fixed joints. Plus each fixed joint's inside and outside corner, kept only where both 4 mm extra edges lie over the next cell's face of a part: for the inside corner the cell past its tile along the corner's part (facing n) and the cell past the other part's tile (facing along); the outside corner the same, facing -n and -along. Each candidate alone must add no `jointProblems` line and overlap nothing (Manifold, against the parts whose boxes meet its own).
2. **Collisions** between every two: a shared tile face, shared volume, or together a `jointProblems` line.
3. **The exact choice.** The set, no two colliding, that has first the most fixed joints with a plate, then the most (joint, side) pairs covered, then the largest weight sum (table above; corners 1). A flat plate covers each joint it spans on its `facing` side; a corner covers its own joint, the inside one on side `along`, the outside one on `-along`. Branch and bound, take or leave each candidate, heaviest first. Its bound splits the free candidates into cliques that all collide with each other (at most one of each can be taken) and adds up each clique's best for each part of the score. Groups that share no collision and no uncovered joint or side are solved apart, at the top and again inside the search.

Then `choose()` names each fixed joint left bare: "no candidate at all" or "every candidate is taken by a better set". `Choice.applyTo` adds the chosen plates and corners to a structure.

What it costs (resolution 32, on this machine): two cubes 4 candidates; a cross (a cube with four 3-long bars) 58 candidates in 2.3 s, their collisions 1 s, the choice 15 ms; a 3 by 3 grid of cubes, 12 joints, 122 candidates in 4.8 s, collisions 2.5 s, the choice 1.5 s (0.45 million nodes). The choice grows fast with one large group of candidates that all touch each other: a 4 by 4 grid of cubes (24 joints) did not finish in 14 minutes, also with a table of free sets already solved (tried, not kept: it halved the nodes on the 3 by 3 and saved no time). Before the clique bound the 3 by 3 took 124 million nodes and 76 s. A weaker bound by tile faces and the cubes a plate fills between its tiles (each taken by one plate at most) was tried too and pruned no more. Where the gap is: on the 3 by 3 the root's bound says 44 sides, the best set covers 28. A structure of bars is sparser than a grid of cubes. The first real one, the printer stand (run 23, 104 fixed joints, 48 parts): 760 candidates in 41 s, the choice in 20 s more (25 groups, the largest 75 candidates, 35 thousand nodes), 148 plates; `check` on the result 14 s. Fast enough: no bound tuning or time limit needed for it. The buggy (92 fixed joints) is not yet measured.

On the cross it finds a pinwheel: an X on top and bottom and on each side a THREE from the cube along one bar, each turned a quarter from the last, so the four side plates miss each other at the cube's corners.

