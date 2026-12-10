---
id: 2026-12-10-approve-the-autopilot-delegation-for-3dcubes
title: Approve the autopilot delegation for 3dcubes
status: done
stakes: medium
confidence: 85
opened: 2026-12-10
ruled: 2026-12-10
repo: 3dcubes
by: 86265b00
recommends: approve-as-drafted
---

## Problem

3DCubes (SmartCubes, the building system you print) was onboarded into the foundation on 2026-12-10, as phase 3 of csgworkshop's plan. A driven run may only work inside a written delegation that says what it may decide by itself and what always comes back to you; without one the project stays parked. The draft below lets runs build the generate command and the tests, fix the two named bugs (only where the result matches the committed STL or no STL exists), and do housekeeping, and keeps every change to a printed part's geometry, the committed files, the 422 MB question and the build with you. Approving it as drafted writes it to tools/autopilot/DELEGATION.md; nothing runs until you also set the project to driven.

### The draft

```markdown
# Delegation — 3dcubes

3DCubes holds SmartCubes, the 3D-printed building system Tog actually
prints, and FunWithCubes, its frozen predecessor. What is consumed is
the STL files a slicer reads: the committed parts in
`SmartCubes/FinalParts/` are printed and fit together today. What is
expensive to undo here is a silent change to the geometry of a part
people have printed, because new prints would no longer fit old ones.

## A driven run may decide on its own

- Housekeeping: the knowledge tree, `README.md` Status, `STARTUP.md`,
  crystallizing session logs, decision-record shape, `kt check` fixes.
- Add JUnit 5 as a test-scoped dependency (with the Surefire plugin),
  and nothing else in the build.
- A generate command that writes every part into a separate output
  folder (never into `FinalParts/`), and a comparison of each generated
  part with its committed STL (volume, bounding box, area), reported in
  the repo.
- Tests that pin each part's numbers, each proven able to fail by a
  one-line change.
- Fix the two named bugs: `Plate8x1` building a 2×1 plate (it has no
  committed STL), and `axle(1)` throwing — fixed so that it reproduces
  the committed `Axle1.stl`.
- Move demo `main`s that only view a part into the generate command or
  tests, without changing any part.
- Pictures of parts for the README, rendered from the committed STLs.
- The phases of `PLAN.md` that Tog has ruled (STL files out of git after
  the release-asset archive; the move to Manifold), exactly as the plan
  states them.
- Carry out a ruling already made, exactly as ruled.
- Write decision records proposing the next cleanup or design step.
- Work on a branch, open a pull request, and merge it into `main` once
  a fresh-context review approves it.

## Always goes to Tog

- Any change to the geometry of a part that has a committed STL or
  print project, and deleting any committed file other than as the
  plan's phase 5 states.
- The `.3mf` print projects, and rewriting the git history.
- The decision records the plan names: the part/connection model, the
  editor's technology.
- The Java version, the group id, and any dependency or build change
  beyond JUnit and the plan's move to JavaCSG `main`.
- Deleting or weakening a test, or marking one as skipped.
- FunWithCubes beyond keeping it building.
- The licence.
- Anything in another repository.
```

## Options

### Approve as drafted

**Pros:**
- Runs can build the generate command and tests, which only add safety
- The two known bugs get fixed without changing any printed part
- Every geometry change, file deletion and build change still comes to you

**Cons:**
- Runs cost money from your pool
- Merges happen after an AI review, not yours

### Keep the project parked

**Pros:**
- No spend and no unattended changes

**Cons:**
- Phase 3 waits for an interactive session

## Recommendation

Approve as drafted. Everything it allows either adds safety (the generate command, comparisons, tests) or fixes a named bug in a way that is checked against the committed files; nothing a printed part depends on can change without you.

## If nothing is decided

3dcubes stays parked: no driven run touches it, and the plan waits at phase 3.

## Ruling

**Approve as drafted** (`approve-as-drafted`). Tog, 2026-12-10, from the project pages.

## Done

2026-12-10 — carried out: `tools/autopilot/DELEGATION.md` holds the delegation as drafted, and run 1 (the first driven run) started under it.
