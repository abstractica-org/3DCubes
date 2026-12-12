---
type: project-node
summary: "Open when building or judging a structure (phase 8) — parts in grid cells at 24 rotations, joints and their choices, the fixed, plain and bearing recipes (the axle waits on Tog), the joint rule, the held-still and overlap checks, their proofs."
verified: 2026-12-12
---

# Structures, joints and recipes (phase 8)

The model is `PLAN.md`'s "The model behind phases 7–9", layers 2–4. Code: `SmartCubes/src/main/java/org/abstractica/smartcubes/structure/`.

## The model

- Described in cells and quarter cells (`Vec3i`); millimetres only from the grid size, `Structure.cellSize()` = 16 · scale (quarter 4 · scale). The parts must be made at the structure's scale.
- `Rotation`: the 24 turns that keep the axes on the axes. `zTo(d)` is the fixed choice that turns +z onto d (for parts made standing along +z: clickers, plates).
- `Placement`: a structural part (bar, brace) in whole cells. The part is made in the bars' frame, its first cell centred on (12, 12, 12) · scale mm; the placement turns it about that centre and moves it by whole cells, so structure cell c is centred on (16c + 12) · scale. `PlacedPart`: any part on the quarter-cell lattice (turned about its own origin, moved in quarters): what the recipes place; `lift` (mm along its own +z, first) is for the bearing parts, whose heights are fixed millimetres off the lattice.
- `Joint`: parts a and b, a's cell on the axis, the direction from a to b, and the kind (`FIXED`, `ROTATING_PLAIN`, `ROTATING_BEARING`). It runs from a's face (12 · scale from the cell's centre) across the half cell to b's face; b's cell is the cell + 2 · direction. For a rotating kind b turns: the turn plate goes toward b. The quarter turn is not stored: the placements already hold it (with a placed, the four quarter turns are four placements of b), and the recipes do not need it (the square plate and the cross pocket are the same at each). (Whether a saved file stores it is open: `decisions/2026-12-11-should-a-joint-in-a-saved-structure.md`; only saving waits on it.) Stiffening plates: not yet.
- `JointRecipes`: fixed = double clicker + square plate (`SinglePlate`) on each side; plain rotating = double clicker + square plate on a + turn plate on b. Bearing (run 19) = `BBPlate` + free insert on each side, `BBDummy` between; 16 mm grid only (`BEARING_SCALE`), other scales are reported. The bearing has 0.1 mm of play to each seat, which `JointRule`'s `MATES` allows along the axis. No driven joint (lock insert) yet.
- `JointRule`, moved from test code (run 9) into `structure/`: two parts turn about an axis only if every contact between them is on it and one side of each is free; parts that hold merge into bodies. `Structure.rule` feeds it every part's points; `Structure.check` reports a joint whose holes are not where it says, and a rotating joint whose two parts end up in one body (held by a fixed joint, by a second rotating joint on another axis, or through a third part), and (run 19) every two solids that share volume (`overlaps`, Manifold, limit 1e-6 mm³; all pairs, so slow for a large structure at fine resolution). Hole positions are compared within 1e-6 mm. Turns about one axis add up through other parts, so the two sides of a bearing joint, which never touch each other, turn about its axis; two bodies joined about two different axes, directly or through others, are one body. A placed part may not be named like a joint's own parts ("joint 0: …"). Not found yet: a loop of rotating joints that locks.

## The axle (open, run 19)

Nothing in the bearing recipe holds the two parts together along the axis, and `check` does not say so. The axle cannot end inside the joint: the clicker hole is 11 mm wide but narrows to 9 mm from 3 to 5 mm in, and the axle's head is 10.1 mm (its solid overlaps the bar there by 14 mm³). So it runs through both parts and its length comes from them. Head to snap lip is 8n - 2.8 mm (newer axles). Axle5, 9 and 13 (37.2, 69.2, 101.2) match a 24, 56 or 88 mm stack with a `BBPlate` and a bearing on each outer face (+12.8), 0.4 mm of play in all. That is a reading of the numbers: `decisions/2026-12-12-what-holds-the-ends-of-the-axle.md`.

## The proofs (run 18; bearing and overlaps run 19)

- `JointRecipesTest`: two bars (`bar(2, 1, 3)` and `bar(1, 2, 3)`, not cubes, so each quarter turn moves b) joined along each axis, both ways, at each quarter turn, at scale 1 and 0.5 (192 cases in all, 48 per recipe and test). (a) Every point on the lattice, the bars' holes on cell centres, the joint's points on its axis, faces or middle, each plate filling its quarter of the half cell within the bar's face (as-made bounding box from the mesh, turned; a square plate's balls reach 2 · scale on into the dimples), and exactly the expected contacts. (b) By the joint rule fixed is one body; plain leaves the clicker with a and b turning about the joint's axis, the turn plate on b's side.
- Shown to fail: a square plate a quarter (4 mm) off (all 192); the turn plate turned onto a's side (its bounding box, 96; the joint rule alone does not see it, since the square plate still holds the clicker to a); square and turn plates swapped (clicker held to b, 96); the cell size hardcoded to 16 mm (the 96 at scale 0.5); placements turned about the part's origin (all 192, and `RotationAndPlacementTest`); the held-still check switched off (`StructureCheckTest`, 3).
- `RotationAndPlacementTest`: 24 distinct right-handed rotations; a placement's points against the formula written from the drawing, for every rotation, at scale 1 and 0.5.
- The motor bricks place and join like bars (`MotorBrickConnectionsTest`).
- Known gap: two assertions in `JointRecipesTest` (the joint takes two quarters; b's cell) restate the set-up and cannot fail.
- No part's geometry changed: `ShapeCheck`, all 110 the same bytes.
- Run 19: `BearingRecipeTest` (each axis, way and quarter turn: heights, contacts, what turns), `OverlapTest`, four bearing cases in `StructureCheckTest`. `check` includes the overlap check, so every recipe case proves its solids share nothing (volume exactly 0, also at scale 0.5 and resolution 128). Shown to fail: plates or bearing 0.2 mm off, no play allowed, the two-axes rule off, the overlap check off, solids 2 % too big, solids turned the wrong way.
