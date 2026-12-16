---
type: project-node
summary: "Open before changing what an editor click does — how add finds the face and the new bar's cell, turn, remove (with its joints and plates), undo, and the quick check after each click."
verified: 2026-12-16
---

# The editor's clicks

Built in run 27 (phase 9, step 2), in `EditorStructure`; the routes are in `../` (the editor node). Tests: `EditingTest`, `ClickRoutesTest`; the page end to end: `tools/pictures/editor-clicks.mjs`.

- **Add**: the face is the axis nearest the hit face's normal (clicks land on chamfers, dimples and hole walls: a raw normal like (0.45, −0.7, 0.55) is common). The hit part's cell is `round((point − 12·n − 12) / 16)` per axis (a bar's faces are 12 mm off its cells' centres); the new bar's first cell is that + 2·n, its length (+x as made) along n, the first of `Rotation.all()` doing so. Named `bar k`, the first free k. The `Cube<n>x1x1` already in the structure is reused (else `PartCatalogue`), so its mesh is too. Not joined.
- **Turn**: `Rotation.about(axis, 1).after(rotation)`, same cell: about the part's first cell. Joints and plates stay; a joint whose cell moved is reported by the check.
- **Remove**: the placement, every joint naming it, every flat plate with a tile on it (a stiffening plate's tiles are only on its joint's two parts, so it goes with the joint). Joints after it are renumbered, so their parts' names change: they come back as removed and added.
- **Quick check** after each click: `Structure.check(recipes, changed)` (run 27, in SmartCubes), with `changed` the names of the added parts: everything but overlaps in full, overlaps only for pairs with a changed part (about 0.5–1.5 s on the stand). The full check is the button.
- **Undo**: a stack of the earlier `Structure`s (they are immutable enough: `copy()` shares the immutable records), 200 deep; undo shows the popped one and answers the same kind of change.
