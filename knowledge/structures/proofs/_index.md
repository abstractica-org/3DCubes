---
type: project-node
summary: "Open before changing the recipes, the joint rule or the structure check — what each test in structure/ proves, what was broken on purpose to show it can fail, and the known gaps."
verified: 2026-12-12
---

# The proofs of structures and recipes (runs 18–19)

- `JointRecipesTest`: two bars (`bar(2, 1, 3)` and `bar(1, 2, 3)`, not cubes, so each quarter turn moves b) joined along each axis, both ways, at each quarter turn, at scale 1 and 0.5 (192 cases in all, 48 per recipe and test). (a) Every point on the lattice, the bars' holes on cell centres, the joint's points on its axis, faces or middle, each plate filling its quarter of the half cell within the bar's face (as-made bounding box from the mesh, turned; a square plate's balls reach 2 · scale on into the dimples), and exactly the expected contacts. (b) By the joint rule fixed is one body; plain leaves the clicker with a and b turning about the joint's axis, the turn plate on b's side.
- Shown to fail: a square plate a quarter (4 mm) off (all 192); the turn plate turned onto a's side (its bounding box, 96; the joint rule alone does not see it, since the square plate still holds the clicker to a); square and turn plates swapped (clicker held to b, 96); the cell size hardcoded to 16 mm (the 96 at scale 0.5); placements turned about the part's origin (all 192, and `RotationAndPlacementTest`); the held-still check switched off (`StructureCheckTest`, 3).
- `RotationAndPlacementTest`: 24 distinct right-handed rotations; a placement's points against the formula written from the drawing, for every rotation, at scale 1 and 0.5.
- The motor bricks place and join like bars (`MotorBrickConnectionsTest`).
- Known gap: two assertions in `JointRecipesTest` (the joint takes two quarters; b's cell) restate the set-up and cannot fail.
- No part's geometry changed: `ShapeCheck`, all 110 the same bytes.
- Run 19: `BearingRecipeTest` (each axis, way and quarter turn: heights, contacts, what turns), `OverlapTest`, four bearing cases in `StructureCheckTest`. `check` includes the overlap check, so every recipe case proves its solids share nothing (volume exactly 0, also at scale 0.5 and resolution 128). Shown to fail: plates or bearing 0.2 mm off, no play allowed, the two-axes rule off, the overlap check off, solids 2 % too big, solids turned the wrong way.
