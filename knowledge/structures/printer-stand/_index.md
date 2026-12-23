---
type: project-node
summary: "Open when building the printer stand as a saved structure — its layout cell by cell as Tog confirmed it, the parts counts, the chooser's plates beside Tog's, joining stands, what fits inside, and what the structure code cannot place yet."
verified: 2026-12-23
---

# The printer stand (Tog, 2026-12-14)

Read from Tog's photo of three joined stands, then corrected by Tog on a 3D model: https://claude.ai/artifact/M7ivx8u54UWcugzeoNSWeq (Tog's, private). Ruling: `decisions/2026-12-12-what-does-your-printer-stand-look-like.md`.

## Layout

A cube, 408 mm a side: cells 0 to 24 each way (x right, y back, z up; the front is y = 0). An edge's cells are 0 to 11 and 13 to 24, with a joint over each empty cell.

- **Edges:** two bars each, meeting in the middle. In one direction they are 12 long (cells 0–11, 13–24) and run through the corners; in the other two they are 10 long (2–11, 13–22). Tog remembers it so; a cube in each corner with 10-long bars all round works too. **Open question:** which direction the 12-long bars run. The model shows the uprights; every direction fits.
- **Braces:** four `CrossBrick10x1x1` as an X in five faces (the front is open), from cell 2 or 22 to 11 or 13. Fixed joints to each other and, at the outer end, to both bars.
- **Feet:** `PrinterStand` on each top corner, its first cell at z = 26, on four joints, the recess turned inwards. The joints' plates are two `SquarePlate`s.
- **Plates outside the joints,** a base clicker in every tile:
  - `LongPlate2_el` on all four sides of every edge's middle.
  - `SquarePlate` on both sides of every X's middle.
  - `SquarePlate` on the outside of each corner of the two sides, the back and the bottom: corner, two bars and the brace's end.
  - `SideCornerPlate2x2` on the front's four corners, outside.
  - `InsideCornerPlate1x1` in the front opening's four corners (missing on the stands in the photo; Tog: they should be there).
- **Side by side:** stands sit 416 mm (26 cells) apart, the 4 mm plates of both filling the half cell. A double clicker takes the place of the two base clickers in every plated hole of the facing sides: 28 per pair of stands.

One stand: 8 `Cube12x1x1`, 16 `Cube10x1x1`, 20 braces, 4 feet, 104 double clickers, 176 `SinglePlate`, 34 `SquarePlate`, 48 `LongPlate2_el`, 4 side and 4 inside corner plates, 220 base clickers (638 parts).

## Checked

Built from the real parts in a throwaway script, all three directions and the cube version: `jointProblems()` is empty and no two parts share volume (parts at resolution 32; a brace moved 4 mm was reported). Not checked: the overlaps between joined stands, and `check()`'s other rules.

## As a saved structure (run 23)

`PrinterStandStructure` (main code) builds it from this layout, the 12-long bars as the uprights (z), and its `main` lets `PlateChooser` choose the plates and writes `SmartCubes/structures/printer-stand.txt`; `PrinterStandStructureTest` checks that the file holds the builder's parts and joints, passes `check` and is one rigid body. 48 parts, 104 fixed joints (Tog's 104 double clickers). `check` on the bare stand takes 6 s (the overlap check skips pairs whose bounding boxes are apart).

Since run 25 the chooser prefers Tog's printed plates (his ruling, `decisions/2026-12-15-should-the-saved-printer-stand-use-the.md`). Its plates beside Tog's:

| Plate | Chooser | Tog |
|---|---|---|
| `SquarePlate` | 42: 10 on the X middles, 16 outside the corners, 8 inside the corners, 8 under the feet (2 each, as Tog's) | 34: 10 X middles, 16 outside corners, 8 under the feet (2 each) |
| `LongPlate2_el` | 48: all four sides of every edge's middle | 48, the same |
| `SideCornerPlate2x2` | 4: the front's corners, outside | 4, the same |
| `InsideCornerPlate1x1` | 0: offered at the front opening's 4 corners, beaten by sets that cover more sides | 4 |
| `LongPlate2` | 38: 30 inside, beside the braces' ends and middles; 8 on the uprights' ends, each in the place of two joints' small plates (run 35) | 0 |
| `FlatPlateL` (new) | 4: at the back's corners, inside, standing in for joints' plates in the gap between the back and the sides | 0 |

And 236 base clickers, 80 `SinglePlate`s (Tog: 220 and 176). The chooser puts plates on every side that fits (Tog's rule 1), so it plates inner sides Tog left bare; that is where 30 of the `LongPlate2`, 8 inner `SquarePlate`s and 4 Ls come from.

**The feet** (run 35, Tog's ruling of 2026-12-23): no plate fits beside a 16 mm foot, so its four joints are held only by plates in the place of their small ones, which now count (`../stiffening-plates/plate-chooser/`). The chooser puts the second square on the foot's own faces, and no joint of the stand is bare. Against run 25's file the stand gained those 4 squares and the 8 `LongPlate2` on the uprights, 136 plates in all; nothing was moved or taken away. `main` takes as long as before (112 s of processor time before, 110 s after).

## What fits inside (session dfda3a33, 2026-12-15)

- **Inside, 360 mm each way** (408 mm outer less the bars): one row of about five spools, not two.
- **An AMS is 368 mm wide** and does not fit; it would need a stand about 440 mm wide.
- **A P1S is 389 × 389 × 458 mm.** Two stacked would need a new frame of about 47 × 54 × 107 cm (wide, deep, high), about 10 cm behind each printer, fastened to the wall (two printers weigh about 26 kg and shake).
- The AMS and P1S sizes were Claude's, not measured or confirmed by Tog: check them with a caliper before modelling. Open: whether to model that frame, and whether each printer gets its own AMS.

## What the structure code cannot place yet

- Several structures joined by double clickers through their plates.
