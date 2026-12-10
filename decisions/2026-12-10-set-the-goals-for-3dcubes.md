---
id: 2026-12-10-set-the-goals-for-3dcubes
title: Set the goals for 3dcubes
status: done
stakes: medium
confidence: 85
opened: 2026-12-10
ruled: 2026-12-10
repo: 3dcubes
by: 86265b00
recommends: baseline-first-generate-compare-pin-then-fix-and-document
---

## Problem

A driven run works toward the project's goals, and you set them. 3DCubes is phase 3 of csgworkshop's plan: SmartCubes is used for real prints, but there is no command that regenerates its parts (most committed STLs were exported by hand), no tests, two known bugs, a one-line README, and 422 MB of STL files in git. The question is what its runs should work toward, and in what order.

## Options

### Baseline first: generate, compare, pin, then fix and document

**Pros:**
- 1. One generate command that makes every part, compared against the committed STLs as the first baseline, with every difference explained
- 2. Tests that pin each part's numbers
- 3. The two bugs fixed (Plate8x1, Axle1)
- 4. A README with pictures of the parts and what they build
- 5. A decision record proposing what to do with the 422 MB of STL files
- Nothing printed can drift, because the baseline comes before any change

**Cons:**
- The first weeks produce safety, not new parts
- Parts that cannot be regenerated exactly need explaining one by one

### Documentation first

**Pros:**
- A newcomer can see and print the system soonest

**Cons:**
- Pictures and docs of parts that may still change once the baseline finds differences

### Move to Manifold first

**Pros:**
- No OpenSCAD needed for runs

**Cons:**
- Waits on a JavaCSG release; the comparison should be made on the backend that made the printed parts first

## Recommendation

Baseline first. It is the plan's order and your rule of quality over progress: the committed STLs are what people have printed, so the first job is to prove the code still makes them, and only then change or document anything.

## If nothing is decided

No run starts in 3dcubes: the shared brief has a run propose goals first and do only housekeeping until you rule.

## Ruling

Tog, 2026-12-10, in conversation with session 86265b00: Baseline first as steps 1-4 (generate and compare, pin, the two bugs, README with pictures), then: remove the STL files from git, move to Manifold, and continue to the editor (the graphical builder) before the system goes online. The goals are the phases of 3dcubes' PLAN.md.

Tog's words: “Lets remove stl files from git. And make a plan. I want the editor before we go online. So make the plan all the way up to the editor. But 1-4 sounds like the first steps of the plan still. And I want to move to manifold.”

## Done

2026-12-10: written as `PLAN.md` (nine phases, baseline to the editor) and `tools/autopilot/GOALS.md`; the delegation draft aligned with it.
