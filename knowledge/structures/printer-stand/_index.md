---
type: project-node
summary: "Open when building the printer stand as a saved structure — its layout cell by cell as Tog confirmed it, the parts counts, joining stands, what fits inside, and what the structure code cannot place yet."
verified: 2026-12-15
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

The chooser's plates are not Tog's: 14 `FlatPlate2`, 68 `FlatPlate3`, 54 `FlatPlateL`, 12 `FlatPlateT` and 334 base clickers, where Tog has `SquarePlate`s, `LongPlate2_el`s and corner plates. It leaves the feet's 16 joints bare (no plate fits beside a 16 mm foot); each keeps its two `SinglePlate`s, where Tog has two `SquarePlate`s per foot. Whether the stand's file should hold Tog's own plates is open for Tog.

## What fits inside (session dfda3a33, 2026-12-15)

- **Inside, 360 mm each way** (408 mm outer less the bars): one row of about five spools, not two.
- **An AMS is 368 mm wide** and does not fit; it would need a stand about 440 mm wide.
- **A P1S is 389 × 389 × 458 mm.** Two stacked would need a new frame of about 47 × 54 × 107 cm (wide, deep, high), about 10 cm behind each printer, fastened to the wall (two printers weigh about 26 kg and shake).
- The AMS and P1S sizes were Claude's, not measured or confirmed by Tog: check them with a caliper before modelling. Open: whether to model that frame, and whether each printer gets its own AMS.

## What the structure code cannot place yet

- `SquarePlate` (`stiffening-plates/` leaves it out: it lies over several joints).
- `LongPlate2_el`: `Stiffener`'s long plate is `LongPlate2`, without the 4 mm at each end.
- One `SquarePlate` standing in for the plates of the four joints under a foot.
- Several structures joined by double clickers through their plates.
