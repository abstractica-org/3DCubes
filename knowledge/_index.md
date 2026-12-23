---
type: project-node
summary: "SmartCubes: a 3D-printed building system of 24 mm bars on a 16 mm grid, joined by split pins, generated with JavaCSG"
---

# 3dcubes

SmartCubes: a 3D-printed building system of 24 mm bars on a 16 mm grid, joined by split pins, generated with JavaCSG

It belongs to the CSG family in abstractica-org, coordinated by the private project `csgworkshop` (its `PLAN.md`, phase 3, and `survey/2026-12-10/building.md`, the full catalogue of parts).

## Where things are

- `SmartCubes/` — the live system, a Maven project (Java 22 since 2026-12-11, as JavaCSG `main` — pinned by commit `350693f` through JitPack — needs; Manifold backend in-process, no OpenSCAD needed since phase 6).
  - `src/main/java/org/abstractica/smartcubes/base/` — `Features` (clickers and every hole, dimple and ball feature), `bricks/` (`BasicBricks`, `CrossBricks`), `plates/` (`BasePlates`, `PlatesOld` — despite its name the generator of the committed plate STLs — `SimplePlates`, and 15 fixed-size `instances/`).
  - `.../scale1/` — ball bearings and axles (`BBAxlesAndPlates`), motor bricks (TT gear motor, MG996R servo); `.../wheels/`; `.../bambustuff/` — makerlab parts (printer-stand foot, printer name plates).
  - `src/main/java/org/abstractica/sourced/` — cut-out models of bought parts (motors, bolts and nuts).
  - `FinalParts/` — the Bambu Studio print projects (`.3mf`, 21), by kind. The 91 printed STLs left git in phase 5 (2026-12-10): byte for byte in the release `printed-baseline-2026-12` (unzip at the repo root; `*.stl` there is ignored), made on demand by `Generate`.
  - `out/html/` — an old STL viewer page (three.js, MIT-licensed copies in `deps/`); its sample STL is in the release.
- `docs/parts.md` — the catalogue: every part, its size, which file to print; pictures by `tools/pictures/render.py` (from `build/parts/`, or `--from SmartCubes/FinalParts`).
- `tools/pictures/points.py` — draws a part with its connection points, one colour for each of the 21 kinds; a new kind stops it with a plain message until it gets a colour.
- FunWithCubes — three earlier tries (32, 8 and 6 mm units), superseded 2023-10-24; removed from `main` by Tog's ruling (2026-12-10), kept at the tag `funwithcubes-final` — an archive only, never moved or deleted (the delegation keeps it for Tog). Its one live trace is `BBPlate`, carried forward from `getThrustBBPlate` (see `connections/`).
- `decisions/` — decision records for the owner; the open ones are listed in `STARTUP.md`.
- `connections/` — phase 7's connection points: the model; its children the proofs (probes, scans, the before/after shape check) and the bearing facts.
- `structures/` — phase 8, begun in run 18: the structure model (parts in grid cells, joints), the fixed, plain and bearing recipes, the joint rule in main code, the held-still, locked-loop and overlap checks, the stiffening plates round a joint, the parts list and print files, and their proofs.
- `known-problems/` — what the survey of 2026-12-10 and phases 1–6 found wrong or odd, and how each stands.
- Phase 9, the editor (technology ruled by Tog, 2026-12-15, `decisions/2026-12-15-what-should-the-editor-s-server-be-built.md`): a Java server on Javalin with Jackson for JSON, in its own Maven module beside `SmartCubes/`; a plain-JavaScript page with no npm or build step; three.js release 128 and its two add-ons kept in the repo (MIT). Rejected: Java's built-in server, Spring Boot, deciding later. The module, how to build and run it, its routes and conventions: `editor/`.

The design model behind phases 7–9 is in `PLAN.md` ("The model behind phases 7–9"): 16 mm cells, points on a 4 mm lattice, the grid size a parameter; a structure is parts in cells joined by fixed joints (one of four quarter turns) or rotating ones (turn plate or thrust bearing), each taking 8 mm between the bars; recipes turn each joint into real parts, and the joint rule checks every recipe.

## Shape

Square bars 24 mm thick on a 16 mm grid (an n-long bar is 16·n + 8 mm), with an 11 mm hole along all three axes in every cell and 4 mm dimples at the grid corners. Split snap pins (clickers, 9 mm) join parts; 4 mm plates whose balls seat in the dimples stop parts turning. 8 mm axles turn in 16 mm ball bearings. Every dimension takes a `scale` argument; the code always passes 1.0. Every class has its own `main` that views one part; only `BasicBricks` and `CrossBricks` write files (paths relative to `SmartCubes/`). Most committed STLs were exported by hand from the OpenSCAD view. Since phase 1, `org.abstractica.smartcubes.Generate` makes every one of them into `build/parts/`, and `SmartCubes/baseline/` holds their numbers and the comparison (README there). Since phase 2, `mvn -o verify` (since phase 6 no OpenSCAD; 684 tests in run 35; about 20 minutes on a quiet machine, 40 with other work running) pins all 91 parts: the 75 that agree against `baseline/parts.tsv` (the printed files' numbers), and 16 against `baseline/code-pins.tsv` (today's code): the five bearing parts (Tog's ruling, 2026-12-10) and the 11 name-plate texts (2026-12-11). The pins compare only volume, area and bounding box, so a hole cut 4 mm off its place still passes: a refactoring of how features are placed needs a before/after shape check with zero difference (run 7). Since phase 6, `Generate --backend openscad` and `Backends` compare the two backends (`baseline/backends.tsv`: all 91 agree).

**Code over files:** a part exists if a generator in `SmartCubes/src/main/java` makes it; never judge by STL files or `baseline/parts.tsv` alone (Tog, 2026-12-15).

This tree holds what is learned about the system as work proceeds; the survey is the starting point.
