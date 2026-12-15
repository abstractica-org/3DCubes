---
id: 2026-12-15-should-the-saved-printer-stand-use-the
title: Should the saved printer stand use the plates you printed, or the plates the chooser picks?
status: done
stakes: medium
confidence: 75
opened: 2026-12-15
ruled: 2026-12-15
repo: 3dcubes
by: cb1a6186-8b95-4882-a147-420ab78ddcf5
recommends: teach-the-chooser-your-printed-plates-and-let-it-prefer-them
---

## Problem

The printer stand now exists as a saved structure file and passes every check: the same bars, braces and feet as your stand, joined by 104 fixed joints (your 104 double clickers). The plan says phase 8 (structures saved as files) is done when this is true.

The stiffening plates differ, though. The plate chooser you asked for on 2026-12-15 picked them. It only knows the new flush plates (straight 2 and 3 tiles, L, T), so the parts list asks for 14 FlatPlate2, 68 FlatPlate3, 54 FlatPlateL and 12 FlatPlateT, plus 334 base clickers. You have printed none of those. Your stand uses SquarePlate (2 by 2 tiles), LongPlate2_el on the middle of every edge, side corner plates on the front and inside corners in the front opening. The code cannot place a SquarePlate yet, and the chooser does not offer LongPlate2_el or the printed LongPlate2. The four feet's 16 joints get no stiffening plate (none fits beside a 16 mm foot). Each keeps its own two small plates, where you put two SquarePlates under each foot.

This decides whether phase 8 counts as done now, or after one more step, and what a parts list from the editor (phase 9) will ask you to print.

## Options

### Keep the chooser's plates: phase 8 is done

**Pros:**
- No more work: the next run can start on the editor (phase 9)
- One way of choosing plates, as you ruled, with your three rules (every side, never past the beam, L/T/X where they fit)

**Cons:**
- The saved stand is not the stand you built: its parts list asks for about 150 plates you have never printed
- Your printed SquarePlate and LongPlate2 never appear in any parts list

### Teach the chooser your printed plates and let it prefer them

**Pros:**
- Still one way of choosing, as ruled, but a stand comes out with parts you already have where they fit (SquarePlate, LongPlate2, LongPlate2_el where the beam goes on, the corner plates)
- The same holds for every later structure and for the editor's parts lists
- The feet can get their SquarePlates

**Cons:**
- One more run of work before phase 8 is done (SquarePlate lies over four joints, a new shape for the chooser; the longer plates reach 4 mm past their last tile)
- The chooser gets more candidates, so it runs slower (on the stand it takes about a minute today)

### Write your stand's plates into the file by hand, as you described them

**Pros:**
- The file is exactly your stand, plate for plate
- Holds the code against what you actually built

**Cons:**
- Needs the same new plate shapes in the code as the option above, without the chooser using them
- Two ways of putting plates on a structure: by hand for this one, chosen for the rest

## Recommendation

The point of the printer stand as a test was to hold the code against something that works in your makerlab. Today the frame matches and the plates do not. Teaching the chooser your printed plates keeps the one way of choosing that you ruled, and makes the stand, and later structures, ask for parts you already own. Writing your plates in by hand would match this one stand only and needs the same new shapes anyway. Keeping the chooser's plates as they are is the cheapest, and phase 8's wording is already met, but the parts list would ask you to print about 150 plates you do not need. I would also settle run 22's open choice the same way: the printed LongPlate2 instead of the new FlatPlate2.

## If nothing is decided

The stand stays saved with the chooser's plates, and it passes every check. Runs treat phase 8 as done in substance, and the next step is to put the editor's technology to you as its own decision record (the delegation keeps that decision for you). If you choose the printed plates later, the stand's file is made again by running one command.

## Ruling

**Teach the chooser your printed plates and let it prefer them** (`teach-the-chooser-your-printed-plates-and-let-it-prefer-them`). Tog, 2026-12-15, from the project pages.

## Done

2026-12-16, run 25: the chooser now offers LongPlate2 (in place of FlatPlate2), SquarePlate, LongPlate2_el and SideCornerPlate2x2, and prefers printed plates after joints and sides covered; the stand was regenerated (48 LongPlate2_el and 4 side corners as yours, 38 SquarePlates, 30 LongPlate2 and 4 L on sides you left bare). The feet's second SquarePlate is asked in `decisions/2026-12-15-should-a-plate-that-takes-the-place.md`.
