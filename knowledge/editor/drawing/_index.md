---
type: project-node
summary: "Open when the editor's view is slow, looks wrong, or a new kind of part must be drawn — the simplified display shapes (DisplayShapes), how the page keeps turning smooth (one picture at a time, fewer pixels when slow), and how to measure frames a second."
verified: 2026-12-23
---

# Drawing the view fast

Tog's ruling, 2026-12-23 (`decisions/2026-12-16-is-the-editor-ready-for-you-to.md`): measure and fix the framerate with low-poly display shapes; print files stay exact. Run 34.

**What was slow** (the stand, 624 parts): 1,997,752 triangles a frame, 73 % of them bars and braces (one `Cube12x1x1` 43,088: dimples, snap ridges and the hollow at each crossing); a new material at every pick, so the browser rebuilt its drawing program; and frames asked for faster than they were made, so they queued and the view went on for seconds.

**Now:** 152,624 triangles, same 12 draw calls. In software drawing on this busy machine: about 3.3 s a frame before, 3–4 frames a second after; a pick 4.9 s before, about 0.2 s after. Not measured on Tog's laptop (no graphics card here), nor is it known whether his browser used one.

## Display shapes (`DisplayShapes`)

The part made again by its own generator at 8 segments a circle; its declared connection points say what to leave out:

- bar, brace: the hull (they are convex but for holes), a plain 12-sided hole at each `HOLE`, no dimples;
- clicker: one hull for the base and one for each tip;
- plate with all balls on one face: no balls; `SinglePlate` is a plain tile (its pocket is never seen);
- anything else: the coarse part as it is. A new kind of part needs nothing here.

The coarse parts come from `Structure.parts` with coarse recipes, in the same order as the exact ones; `EditorStructure.show` stops if the names differ. Outer faces stay in place, so clicks mean the same. The coarse part is worked out before anything is cut from it, or its triangles would depend on the garbage collector (`known-problems/`). Coarse circles alone gave only 400,000–800,000 triangles: the structure of the holes costs more than their roundness.

## The page

- Lambert material, a normal per face: faster here than Phong with fewer corners. The browser's own edge smoothing cost over half a frame, so edges are smoothed by drawing 2 pixels each way (`RATIOS`), dropped to 1, then 0.6, while turning, after three pictures slower than 45 ms, and back up after a run of quick ones; sharp again 250 ms after the turn. The numbers are times the screen's own pixel ratio, with a most for very fine screens (`MOST`).
- `whenDrawn` waits on a WebGL fence: `requestAnimationFrame` alone does not wait for the picture to be made.
- The status line says so when the browser draws without the graphics card.

## Measuring

`node tools/pictures/editor-frames.mjs [url] [seconds]` against a server on a copy of the stand. Compare versions on one machine only; other projects' builds change the numbers two- or threefold.
