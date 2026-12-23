---
type: project-node
summary: "Open before changing the flat plates (printed TWO, SQUARE, LONG_EL, SIDE_CORNER; new THREE, L, T, X) or `PlateChooser` — shapes and weights, candidate rules, collisions, the exact choice (printed first), its bound and cost."
verified: 2026-12-23
---

# The flat plates and the plate chooser (runs 22, 25 and 35)

Code: `structure/FlatPlate.java`, `JointRecipes.flatPlate`/`flatPlateParts`, `Structure.addPlate`, `structure/PlateChooser.java`. Tests: `FlatPlateTest`, `PlateChooserTest`. Rulings: `decisions/2026-12-15-how-should-a-structure-s-stiffening-plates-be-chosen.md`, and `decisions/2026-12-15-should-the-saved-printer-stand-use-the.md` (printed plates first, run 25), `decisions/2026-12-15-should-a-plate-that-takes-the-place.md` (a plate standing in counts, run 35). Tog's plate rules: the parent node.

## The flat plates over several joints

`FlatPlate`: a flat plate, its shape, its faces looking `facing`, its tiles on cells' faces two cells apart in one plane. A structure holds a list of them (`Structure.addPlate`, `plates()`); their parts are named "plate k: ..." (a placed part may not be named so). The structure file writes the shape (`plate LONG_EL Y_MINUS ...`); a line without it (before run 25) is the first shape with those tiles.

| Shape | Part | Printed | Tiles | Ends | Weight |
|---|---|---|---|---|---|
| TWO | `LongPlate2` | yes | 2 in a line | flush | 1 |
| LONG_EL | `LongPlate2_el` | yes | 2 in a line | 4 mm past each end | 2 |
| SIDE_CORNER | `SideCornerPlate2x2` | yes | an L: a corner and 2 arms | 4 mm past each arm | 3 |
| SQUARE | `SquarePlate` | yes | 2 by 2, all 3 by 3 cells filled | flush | 4 |
| THREE | `FlatPlate3` | new | 3 in a line | flush | 2 |
| L | `FlatPlateL` | new | a centre and 2 arms at a right angle | flush | 3 |
| T | `FlatPlateT` | new | a centre and 3 arms | flush | 4 |
| X | `FlatPlateX` | new | a centre and 4 arms | flush | 5 |

- The printed ones are made by their printed generators (`PlatesOld.longPlatePart(2, false)`, `longPlatePart(2, true)`, `sidePlatePart(0, 1, 0, 1)`, `squarePlatePart()`); no generator changed. The new ones are `SimplePlates.plate(filled, holes)`: the tiles and the cell between each two neighbouring tiles filled, a cross pocket at every tile.
- `LongPlate2` has the same outline (56 by 24 mm), pockets and balls as run 22's `FlatPlate2`, which it replaces; it places and checks the same.
- Placed by matching the made tiles' pockets to a quarter cell out from each tile's face, +z into the parts; each shape says where its first pocket is as made (12, 12 mm for the flush ones, 16, 12 for `LongPlate2_el`, 0, 0 for the side corner, whose corner tile is centred on the origin). TWO and LONG_EL have the same tiles, as L and SIDE_CORNER do, so the plate says its shape.
- Their tiles go through the same checks as a stiffening plate's (`jointProblems`: hole, dimples, a face covered twice, standing in), with a cross pocket. Each tile gets a base clicker, but a tile on a joint's face stands in for its square plate and the joint's double clicker goes through it.
- 16 mm grid only (`JointRecipes.FLAT_PLATE_SCALE`). At another scale `jointProblems` says so and the chooser offers only corners.

## The plate chooser

`PlateChooser` does what the ruling asks, in three steps.

1. **Candidates.** Every flat plate of each shape and turn whose tiles all lie on faces with a hole and four dimples; each two neighbouring tiles on one part, or on the two parts of a fixed joint at its two cells on the axis (the plate spans that joint); at least one joint spanned, or the small plates of at least two fixed joints replaced (run 35, below); every filled cell over a face with a hole or over a spanned joint's gap, or amid such cells on all four sides (the square's centre, which reaches past no beam; rule 2, on the lattice); each 4 mm extra edge of a `LongPlate2_el` or side corner over the next cell's face of a part (rule 2, "only where the beam goes on"); all its parts fixed to each other through fixed joints. Plus each fixed joint's inside and outside corner, kept only where both 4 mm extra edges lie over the next cell's face of a part: for the inside corner the cell past its tile along the corner's part (facing n) and the cell past the other part's tile (facing along); the outside corner the same, facing -n and -along. Each candidate alone must add no `jointProblems` line and overlap nothing (Manifold, against the parts whose boxes meet its own).
2. **Collisions** between every two: a shared tile face, shared volume, or together a `jointProblems` line.
3. **The exact choice.** The set, no two colliding, that has first the most fixed joints with a plate (not counting those the structure's plates hold already), then the most (joint, side) pairs covered, then the fewest plates not printed (THREE, L, T, X; Tog's ruling, run 25), then the largest weight sum (table above; corners 1). A flat plate covers each joint it spans on its `facing` side; a corner covers its own joint, the inside one on side `along`, the outside one on `-along`. Branch and bound, take or leave each candidate, heaviest first. Its bound splits the free candidates into cliques that all collide with each other (at most one of each can be taken) and adds up each clique's best for each part of the score; a plate not printed only takes away, so that part's bound is 0. `PlateChooserTest` checks it against trying every set on 400 made-up groups, printed or not. Groups that share no collision and no uncovered joint or side are solved apart, at the top and again inside the search.

**Plates that only stand in** (run 35, Tog's ruling of 2026-12-23). A plate plates every fixed joint it spans and every one whose own small plate a tile of it replaces. How the ruling was read, where it left room:

- Such a plate covers no *side*, so it never displaces one that lies across a joint; it fills room left. Measured on the stand: counting it as a side too broke eight `SquarePlate`s that bridge into smaller plates and added four new Ls.
- One that spans nothing must replace two joints' small plates or more. With one it is that joint's small plate made longer on the same part and holds nothing more (on the stand it moved plates and helped no joint).
- Rule 2 under it: a cell between two tiles on one part needs no hole there (a foot has none), but the part must be solid; the 8 mm strip between the tiles is measured, because hole and dimple points cannot show a gap.
- A second choice on a structure with plates must know which joints they hold (`platedJoints`), or it adds new plates the first one weighed and left out. `PlateChooserTest.assertApplies` checks on every structure that a second choice adds nothing.

Then `choose()` names each fixed joint left bare: "no candidate at all" or "every candidate is taken by a better set". `Choice.applyTo` adds the chosen plates and corners to a structure.

What it costs (resolution 32, on this machine): two cubes 4 candidates; a cross (a cube with four 3-long bars) 58 candidates in 2.3 s, their collisions 1 s, the choice 15 ms; a 3 by 3 grid of cubes, 12 joints, 122 candidates in 4.8 s, collisions 2.5 s, the choice 1.5 s (0.45 million nodes). The choice grows fast with one large group of candidates that all touch each other: a 4 by 4 grid of cubes (24 joints) did not finish in 14 minutes, also with a table of free sets already solved (tried, not kept: it halved the nodes on the 3 by 3 and saved no time). Before the clique bound the 3 by 3 took 124 million nodes and 76 s. A weaker bound by tile faces and the cubes a plate fills between its tiles (each taken by one plate at most) was tried too and pruned no more. Where the gap is: on the 3 by 3 the root's bound says 44 sides, the best set covers 28. A structure of bars is sparser than a grid of cubes. The first real one, the printer stand (run 23, 104 fixed joints, 48 parts): 760 candidates in 41 s, the choice in 20 s more (25 groups, the largest 75 candidates, 35 thousand nodes), 148 plates; `check` on the result 14 s. With the printed plates (run 25): 890 candidates in 47 s (264 TWO, 48 LONG_EL, 40 SIDE_CORNER, 42 SQUARE, 144 THREE, 276 L, 64 T, 4 inside and 8 outside corners), collisions 28 s, the choice 0.5 s (25 groups, the largest 85, 163 thousand nodes), 124 plates; `PrinterStandStructure.main` in 106 s all told. Fast enough: no bound tuning or time limit needed for it. The buggy (92 fixed joints) is not yet measured.

On the cross it found a pinwheel of THREEs on the sides (run 22); with printed plates first (run 25) it is an X on top and bottom and a printed TWO on each side. On two bars end to end it puts a `LongPlate2_el` on each side, not a THREE; on a cube with two bars at a right angle, a side corner, not an L.

