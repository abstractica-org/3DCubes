# Goals — 3dcubes

Ruled by Tog, 2026-12-10, in conversation
(`decisions/2026-12-10-set-the-goals-for-3dcubes.md`): "Lets remove stl
files from git. And make a plan. I want the editor before we go online.
So make the plan all the way up to the editor. But 1-4 sounds like the
first steps of the plan still. And I want to move to manifold."

The goals are the phases of `PLAN.md`, in order:

1. Generate and compare — every committed part made by one command and
   compared with its committed STL; `baseline/parts.tsv` holds the numbers.
2. Pin — tests against the baseline.
3. The two bugs — `Plate8x1`, `axle(1)`.
4. README with pictures.
5. STL files out of git (after a release-asset archive).
6. Manifold — JavaCSG main, both backends compared, no OpenSCAD needed.
7. Parts that declare their connection points (decision record first).
8. Assemblies and rules, saved as files (the printer stand as the test).
9. The editor, in the browser: a Java server with a thin 3D page
   (decision record on the page's technology first) — Tog builds the
   printer stand in it.

Going online comes after this plan.
