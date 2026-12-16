---
type: project-node
summary: "Open before changing what an editor click does — how add finds the face and the new bar's cell, turn, remove (with its joints and plates), undo, and the quick check after each click."
verified: 2026-12-16
---

# The editor's clicks

Built in run 27 (phase 9, step 2), in `EditorStructure`; the routes are in `../` (the editor node). Tests: `EditingTest`, `ClickRoutesTest`; the page end to end: `tools/pictures/editor-clicks.mjs`.

- **Add**: the page sends the hit point and the view ray (`raycaster.ray.direction`); the face is where that ray enters the picked part's bounding box (`entryFace`: the slab entered last). The hit face's own normal is useless: clicks land on chamfers, dimples and hole walls, and a hole wall faces sideways (run 27's first review found a click into a top hole would have put the bar beside the part). The hit part's cell is `round((entry − 12·n − 12) / 16)` per axis (a bar's faces are 12 mm off its cells' centres); the new bar's first cell is that + 2·n, its length (+x as made) along n, the first of `Rotation.all()` doing so. Named `bar k`, the first free k. The `Cube<n>x1x1` already in the structure is reused (else `PartCatalogue`), so its mesh is too. Not joined. For a part that is not box-like (a brace, a foot) the box's face is only roughly the one clicked.
- **Turn**: `Rotation.about(axis, 1).after(rotation)`, same cell: about the part's first cell. Joints and plates stay; a joint whose cell moved is reported by the check.
- **Remove**: the placement, every joint naming it, every flat plate with a tile on it (a stiffening plate's tiles are only on its joint's two parts, so it goes with the joint). Joints after it are renumbered, so their parts' names change: they come back as removed and added.
- **Quick check** after each click: `Structure.check(recipes, changed)` (run 27, in SmartCubes), with `changed` the names of the added parts: everything but overlaps in full, overlaps only for pairs with a changed part (about 0.5–1.5 s on the stand). The full check is the button.
- A click that fails part-way (an exception while making the parts or checking) shows the structure before it again and pushes no undo step.
- **Undo**: a stack of the earlier `Structure`s (they are immutable enough: `copy()` shares the immutable records), 200 deep; undo shows the popped one and answers the same kind of change.
