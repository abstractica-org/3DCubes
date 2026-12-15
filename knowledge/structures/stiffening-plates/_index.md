---
type: project-node
summary: "Open before choosing or adding a stiffening plate — Tog's rules (plates on every side that fits, none past its beam), the four plates round a joint, the flush flat plates over several joints (TWO, THREE, L, T, X), the plate chooser (candidates, collisions, exact choice, bare joints), tiles standing in, what is left out."
verified: 2026-12-15
---

# Stiffening plates (runs 21 and 22)

Code: `structure/Stiffener.java`, `JointRecipes.stiffenerParts`, `Structure.stiffen` and `Structure.stiffenersThatFit` (run 21); `structure/FlatPlate.java`, `JointRecipes.flatPlateParts`, `Structure.addPlate`, `structure/PlateChooser.java` (run 22). Tests: `StiffenerTest`, `FlatPlateTest`, `PlateChooserTest`.
Picture of the four: `docs/pictures/phase-8/stiffening-plates.png`.

## Why the fit was clear from the plates

- Every stiffening plate is made of 24 mm tiles 32 mm apart. That is two cells, the distance between two joined parts. A tile covers one cell's face: four balls in the dimples, and a base clicker through its pocket into the hole.
- The inside corner's tiles start 8 mm from its edge, the half cell of the joint. Tog's third assembly (`ThreeAssembliesTest`, case 3) places it so.

## The four

| Plate | Where | Pocket |
|---|---|---|
| `LongPlate2` | flat across the joint, on both parts' faces on one side | cross |
| `SideCornerPlate2x2` | the same, and one tile more along one part | cross |
| `InsideCornerPlate1x1` | in the angle between the parts | round |
| `OutsideCornerPlate2x2` | round the outside, where the two parts are flush | round |

A joint along one axis has 36 such places (4 long, 16 side, 8 inside, 8 outside). A cube on a bar's end leaves room for 7, a cube on the middle of a 3-long bar for 2.

## Facts

- Plates are chosen by whoever builds, never added by the recipe. `stiffenersThatFit` lists what there is room for, each alone; none for a rotating joint, which any of them holds still (`check` says so if one is put there).
- A bar placed in whole cells is never in a plate's way: one that reached into the plate would also reach into the bar under it. A diagonal brace can: its 45° face reaches into the half cell (run 21's reviewer built one that overlaps a long plate by 192 mm³). So can another joint's own parts an odd number of cells along, and another stiffening plate.
- A tile may lie on a face another joint uses, if its pocket is the one that joint's own plate has there. The tile then replaces the plate, and the joint's double clicker goes through it instead of a base clicker. A cross tile replaces a square plate (the same shape), a round one the turn plate, which still turns. Nothing replaces a bearing plate. `check` names every other case.
- A base clicker in a round pocket can spin in its hole. It is its own body in the joint rule, and that is harmless: the plate's balls hold the parts.
- The side, inside and outside corners reach 4 mm past their last tile, so two of them meet halfway across the 8 mm between neighbouring tiles.

## Tog's rules for a model (2026-12-14 and 15)

Said in conversation while Claude built models on the ideas page; they bind whoever chooses plates:

1. **Every joint that does not turn gets plates on as many sides as there is room for** (Tog, 2026-12-15: "All non-turn connections should have plates on as many sides as it is possible"). Clickers alone break very easily. Not one plate per joint: every side where a plate fits gets one.
2. **No plate reaches past the beam it lies on.** "It does not look nice"; there are plate sizes to avoid it. `LongPlate2` and `SquarePlate` (56 mm) end flush. `LongPlate2_el` and the side, inside and outside corners reach 4 mm past their last tile: use them only where the beam goes on, or where another plate meets them.

3. **L, T and X plates wherever they fit** (Tog, 2026-12-15: "We should also use T and X plates everywhere they fit"; "L, T and X plates are those giving the most stability").

The code makes them, and the code is the source of truth, not the STL files (Tog, 2026-12-15). `PlatesOld.sidePlatePart(xNeg, xPos, yNeg, yPos)` makes a centre tile with arms of tiles in four directions: L (0,1,0,1), which is `SideCornerPlate2x2`; T (1,1,0,1); X (1,1,1,1). Every arm ends with the 4 mm extra. `SimplePlates.plate(filled, holes)` makes any shape on the grid, flush. `BasePlates.basePlatePart` makes rectangles with the 4 mm extra chosen per side.

How a structure's plates are chosen: `decisions/2026-12-15-how-should-a-structure-s-stiffening-plates-be-chosen.md`.

`stiffenersThatFit` lists each place alone and checks neither rule. `PlateChooser` (below) does both. A throwaway check that measures a plate's area outside the parts under it (limit 15 mm²) is `over` in `~/incoming/buggy/Buggy.java` on Tog's machine. On the five ideas-page models it found no plate past its beam, and 6 of 165 fixed joints without plates.

## The flat plates over several joints (run 22)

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

## The plate chooser (run 22; Tog's ruling 2026-12-15)

`PlateChooser` does what the ruling asks, in three steps.

1. **Candidates.** Every flat plate of each shape and turn whose tiles all lie on faces with a hole and four dimples; each two neighbouring tiles on one part, or on the two parts of a fixed joint at its two cells on the axis (the plate spans that joint); at least one joint spanned; every filled cell over a face with a hole or over a spanned joint's gap (rule 2, on the lattice); all its parts fixed to each other through fixed joints. Plus each fixed joint's inside and outside corner, kept only where both 4 mm extra edges lie over the next cell's face of a part: for the inside corner the cell past its tile along the corner's part (facing n) and the cell past the other part's tile (facing along); the outside corner the same, facing -n and -along. Each candidate alone must add no `jointProblems` line and overlap nothing (Manifold, against the parts whose boxes meet its own).
2. **Collisions** between every two: a shared tile face, shared volume, or together a `jointProblems` line.
3. **The exact choice.** The set, no two colliding, that has first the most fixed joints with a plate, then the most (joint, side) pairs covered, then the largest weight sum (table above; corners 1). A flat plate covers each joint it spans on its `facing` side; a corner covers its own joint, the inside one on side `along`, the outside one on `-along`. Branch and bound, take or leave each candidate, heaviest first. Its bound splits the free candidates into cliques that all collide with each other (at most one of each can be taken) and adds up each clique's best for each part of the score. Groups that share no collision and no uncovered joint or side are solved apart, at the top and again inside the search.

Then `choose()` names each fixed joint left bare: "no candidate at all" or "every candidate is taken by a better set". `Choice.applyTo` adds the chosen plates and corners to a structure.

What it costs (resolution 32, on this machine): two cubes 4 candidates; a cross (a cube with four 3-long bars) 58 candidates in 2.3 s, their collisions 1 s, the choice 15 ms; a 3 by 3 grid of cubes, 12 joints, 122 candidates in 4.8 s, collisions 2.5 s, the choice 1.5 s (0.45 million nodes). The choice grows fast with one large group of candidates that all touch each other: a 4 by 4 grid of cubes (24 joints) did not finish in 14 minutes, also with a table of free sets already solved (tried, not kept: it halved the nodes on the 3 by 3 and saved no time). Before the clique bound the 3 by 3 took 124 million nodes and 76 s. A weaker bound by tile faces and the cubes a plate fills between its tiles (each taken by one plate at most) was tried too and pruned no more. Where the gap is: on the 3 by 3 the root's bound says 44 sides, the best set covers 28. A structure of bars is sparser than a grid of cubes, but the buggy (92 fixed joints) is not yet measured.

On the cross it finds a pinwheel: an X on top and bottom and on each side a THREE from the cube along one bar, each turned a quarter from the last, so the four side plates miss each other at the cube's corners.

## Left out

- The longer plates (`LongPlate2_el`, `LongPlate3_el`, `LongPlate4_el`, `SquarePlate`) and `sidePlatePart`'s L, T and X with the 4 mm extra: the flush flat plates do their work.
- The chooser does not offer `Stiffener` LONG or SIDE_CORNER: the flush TWO and L replace them.
- A corner's extra edge where another plate meets it ("or another plate meets them", rule 2) is not allowed: only a part's face under it.
- The weights (X 5, T 4, L 3, THREE 2, TWO and corners 1) are a judgement Tog may want to tune; they decide only between sets that plate the same joints and sides.
- A tile's face must belong to one of the joint's two parts (a `Stiffener`); a flat plate's tiles may lie on any parts fixed to each other.
