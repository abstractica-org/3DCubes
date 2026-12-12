---
type: project-node
summary: "Open before changing or adding a stiffening plate round a joint — the four plates and where each sits, what can block one, how its tile stands in for another joint's plate, and what is left out."
verified: 2026-12-12
---

# Stiffening plates round a joint (run 21)

Code: `structure/Stiffener.java`, `JointRecipes.stiffenerParts`, `Structure.stiffen` and `Structure.stiffenersThatFit`. Tests: `StiffenerTest`.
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

## Left out

- The longer plates (`LongPlate2_el`, `LongPlate3_el`, `LongPlate4_el`, `SquarePlate`): they lie over more than one joint, so they are not one joint's choice. How a structure names them is open until a real structure needs one.
- A tile's face must belong to one of the joint's two parts.
