---
type: project-node
summary: "Open before choosing or adding a stiffening plate — Tog's rules (every side that fits, none past its beam, printed plates first), the four plates round a joint, tiles standing in, what is left out. Child: flat plates and the chooser."
verified: 2026-12-23
---

# Stiffening plates (runs 21, 22 and 25)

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
4. **The plates Tog has printed first** (Tog's ruling, 2026-12-15, `decisions/2026-12-15-should-the-saved-printer-stand-use-the.md`: "Teach the chooser your printed plates and let it prefer them"). Among sets that plate the same joints and sides, the one with the fewest plates not printed wins. A new L, T or X still wins where it plates more.
5. **A plate standing in for joints' small plates stiffens them** (Tog's ruling, 2026-12-23, `decisions/2026-12-15-should-a-plate-that-takes-the-place.md`): a fixed joint counts as plated when a plate's tile takes the place of its own `SinglePlate`, though the plate bridges nothing. It is what puts the second `SquarePlate` under a foot. `PlateChooser.platedJoints` is the one place that counts it; the editor asks it too.

The code makes them, and the code is the source of truth, not the STL files (Tog, 2026-12-15). `PlatesOld.sidePlatePart(xNeg, xPos, yNeg, yPos)` makes a centre tile with arms of tiles in four directions: L (0,1,0,1), which is `SideCornerPlate2x2`; T (1,1,0,1); X (1,1,1,1). Every arm ends with the 4 mm extra. `SimplePlates.plate(filled, holes)` makes any shape on the grid, flush. `BasePlates.basePlatePart` makes rectangles with the 4 mm extra chosen per side.

How a structure's plates are chosen: `decisions/2026-12-15-how-should-a-structure-s-stiffening-plates-be-chosen.md`.

`stiffenersThatFit` lists each place alone and checks neither rule. `PlateChooser` (below) does both. A throwaway check that measures a plate's area outside the parts under it (limit 15 mm²) is `over` in `~/incoming/buggy/Buggy.java` on Tog's machine. On the five ideas-page models it found no plate past its beam, and 6 of 165 fixed joints without plates.

## The flat plates and the plate chooser (runs 22 and 25)

The flat plates over several joints, printed (`LongPlate2`, `SquarePlate`, `LongPlate2_el`, `SideCornerPlate2x2`) and new (THREE, L, T, X), and `PlateChooser`, which lists every possible plate and chooses the best set as a whole (Tog's ruling, 2026-12-15): child `plate-chooser/`.

## Left out

- `LongPlate3_el`, `LongPlate4_el` (not named in Tog's ruling; at an edge's middle they would outweigh his `LongPlate2_el`) and `sidePlatePart`'s T and X with the 4 mm extra.
- Flush straight plates of four or more tiles: the chooser does not offer them yet.
- The chooser offers no `Stiffener` LONG or SIDE_CORNER: its flat TWO and SIDE_CORNER are the same printed plates, over several joints.
- An extra edge where another plate meets it ("or another plate meets them", rule 2) is not allowed: only a part's face under it.
- The weights (SQUARE 4, SIDE_CORNER 3, LONG_EL 2, TWO and corners 1; X 5, T 4, L 3, THREE 2) are a judgement Tog may want to tune; they decide only between sets that plate the same joints and sides with as many printed plates.
- A tile's face must belong to one of the joint's two parts (a `Stiffener`); a flat plate's tiles may lie on any parts fixed to each other.
