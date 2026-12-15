---
type: project-node
summary: "Open when building or judging a structure (phase 8) — parts in cells, joints, the recipes and the axle, the joint rule, the held-still, locked-loop and overlap checks, the parts list, saving to a file. Four children — proofs, locking-loops, stiffening-plates, printer-stand."
verified: 2026-12-15
---

# Structures, joints and recipes (phase 8)

The model is `PLAN.md`'s "The model behind phases 7–9", layers 2–4. Code: `SmartCubes/src/main/java/org/abstractica/smartcubes/structure/`.

## The model

- Described in cells and quarter cells (`Vec3i`); millimetres only from the grid size, `Structure.cellSize()` = 16 · scale (quarter 4 · scale). The parts must be made at the structure's scale.
- `Rotation`: the 24 turns that keep the axes on the axes. `zTo(d)` is the fixed choice that turns +z onto d (for parts made standing along +z: clickers, plates).
- `Placement`: a structural part (bar, brace) in whole cells. The part is made in the bars' frame, its first cell centred on (12, 12, 12) · scale mm; the placement turns it about that centre and moves it by whole cells, so structure cell c is centred on (16c + 12) · scale. `PlacedPart`: any part on the quarter-cell lattice (turned about its own origin, moved in quarters): what the recipes place; `lift` (mm along its own +z, first) is for the bearing parts, whose heights are fixed millimetres off the lattice.
- `Joint`: parts a and b, a's cell on the axis, the direction from a to b, and the kind (`FIXED`, `ROTATING_PLAIN`, `ROTATING_BEARING`). It runs from a's face (12 · scale from the cell's centre) across the half cell to b's face; b's cell is the cell + 2 · direction. For a rotating kind b turns: the turn plate goes toward b. The quarter turn is not stored: the placements already hold it (with a placed, the four quarter turns are four placements of b), and the recipes do not need it (the square plate and the cross pocket are the same at each). A saved file does not store it either (ruled 2026-12-13, `decisions/2026-12-11-should-a-joint-in-a-saved-structure.md`). Its stiffening plates are a list of choices; flat plates over several joints (`FlatPlate`) are the structure's, and `PlateChooser` chooses the best set of both: `stiffening-plates/`.
- `JointRecipes`: fixed = double clicker + square plate (`SinglePlate`) on each side; plain rotating = double clicker + square plate on a + turn plate on b. Bearing (run 19) = `BBPlate` + free insert on each side, `BBDummy` between; 16 mm grid only (`BEARING_SCALE`), other scales are reported. The bearing has 0.1 mm of play to each seat, which `JointRule`'s `MATES` allows along the axis. No driven joint (lock insert) yet.
- `JointRule`, moved from test code (run 9) into `structure/`: two parts turn about an axis only if every contact between them is on it and one side of each is free; parts that hold merge into bodies. `Structure.rule` feeds it every part's points; `Structure.check` reports a joint whose holes are not where it says, and a rotating joint whose two parts end up in one body (held by a fixed joint, by a second rotating joint on another axis, or through a third part), and (run 19) every two solids that share volume (`overlaps`, Manifold, limit 1e-6 mm³; all pairs, so slow for a large structure at fine resolution; make the parts at resolution 32 or finer and alike, as coarser bars give false overlaps, up to 0.5 mm³ measured). Hole positions are compared within 1e-6 mm. Turns about one axis add up through other parts, so the two sides of a bearing joint, which never touch each other, turn about its axis; two bodies joined about two different axes, directly or through others, are one body. A placed part may not be named like a joint's own parts ("joint 0: …").
- `TurningLoops` (run 20): `check` also reports a rotating joint in a loop of rotating joints that locks (a triangle, or three axes in one line; a four-sided frame moves). How it works, its limits and what went wrong on the way: `locking-loops/`.
- `PartsList` (run 20): each different part with its count, the placed parts and the joints' own, the thrust bearing as bought; `save` writes one STL per printed part (`printShape`) and `parts.txt`. Parts are told apart by name and two shapes under one name are refused (the older and the newer axles share names with different lengths). It is not a lookup in the catalogue, for that reason. A bar made as 1 by 3 by 1 is its own row: place `Cube3x1x1` turned. It says when bearing joints lack their axle.

## The axle (ruled 2026-12-13, built in run 23)

Ruled: a `BBPlate` and a bearing on each outer face, the axle's ends on those bearings (`decisions/2026-12-12-what-holds-the-ends-of-the-axle.md`). The axle cannot end inside the joint (the hole narrows to 9 mm, the head is 10.1 mm), so it runs through the parts.

- `Structure.axles()`: one `Axle` per line of bearing joints on one axis (a far face that is another bearing joint's face continues the line), named "axle k: ...". It leaves the outermost parts by their nearest hole opening facing away; `JointRecipes.axleParts` puts a `BBPlate` (balls into the part) and a bearing (on the seat, 1.4 mm out) on each, and the newer axle (`axlePart(n, false)`) along the first joint's direction, its head on the bearing on a's side.
- Length: `axleLength(stack)`, head to snap lip 8n − 2.8 = stack + 2·(1.4 + 5) + 0.4. Two one-cell parts: Axle9; any line of whole-cell parts fits a whole length.
- `JointRule` mates the head with a bearing face (0 play) and the snap lip with one (0.4): the axle touches both far bearings and turns with them.
- `jointProblems` (16 mm grid only) reports a line with no hole through, no whole length, a far face another joint or a plate tile takes, or a part whose hole opens back at the far face across the half cell: the head reaches 8.2 mm out and the snap tip 9, past the half cell, into that hole's mouth without sharing volume (so the overlap check alone misses it), and Tog's ruling says nothing else may sit there. Such a line has no axle; `PartsList` counts it as a bearing joint without one. A newer axle whose number an older printed axle has (Axle11; `Generate`'s 6, 7, 8, 11) is named `Axle<n>-newer`.
- Decided for Tog (run 23): bearing joints on one axis share one axle rather than one each, which could not both pass through; the `-newer` name.
- A part named like a catalogue part but made otherwise is saved under that name and read back as the catalogue's part.

## Saving (built in run 23)

`StructureFile`: plain text, one line per part (quoted name, catalogue name, first cell, turn as the images of +x and +y), joint (a, b, cell, toward, kind), stiffener (after its joint: shape, corner a or b, along, side, `-` for none) and flat plate (facing, then part and face per tile). No quarter turn and no recipe parts: loading makes them again. `PartCatalogue` remakes a part from its name: bars (`Cube<x>x<y>x<z>`), braces (`CrossBrick<l>x<w>x<h>`) and `PrinterStand`; saving refuses other parts. Errors on reading name the line.

The proofs, and what was shown to fail: `proofs/`.
