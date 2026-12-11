---
id: 2026-12-11-approve-the-autopilot-delegation-for-3dcubes-reworded
title: "Approve the autopilot delegation for 3dcubes, reworded for today's repository"
status: done
stakes: low
confidence: 85
opened: 2026-12-11
ruled: 2026-12-11
repo: 3dcubes
by: f31c9028-a9f2-4d52-9856-224967d478b8
recommends: approve-as-drafted
---

## Problem

The delegation file (`tools/autopilot/DELEGATION.md`) says what a driven run may do here without you. You approved it on 2026-12-10, but its wording describes the repository as it was that morning: it says FunWithCubes is in the tree and talks about "committed STL" files. Since then FunWithCubes moved to the tag `funwithcubes-final` (your ruling) and the printed STL files left git for the release `printed-baseline-2026-12` (phase 5). The rules still work, because a reader can tell what was meant, but a driven run reads this file literally at the start of every run, and "a part that has a committed STL" now matches no part at all. The redraft below changes wording only: every permission and every item that goes to you stays the same. It names the printed parts by where they now live, says FunWithCubes is dead and only archived at its tag (so the one thing kept for you is that tag, never moved or deleted), and marks the connection model as ruled. Nothing waits on this; it is worth fixing before the project is driven again.

### The draft

```markdown
# Delegation — 3dcubes

3DCubes holds SmartCubes, the 3D-printed building system Tog actually
prints. FunWithCubes, its predecessor, is dead: no longer in the tree,
only archived at the tag `funwithcubes-final`. What is consumed is the STL
files a slicer reads. The printed parts are kept byte for byte in the
release `printed-baseline-2026-12`, `Generate` makes them on demand, and
the Bambu Studio print projects are in `SmartCubes/FinalParts/`; those
parts are printed and fit together today. What is expensive to undo here
is a silent change to the geometry of a part people have printed,
because new prints would no longer fit old ones.

## A driven run may decide on its own

- Housekeeping: the knowledge tree, `README.md` Status, `STARTUP.md`,
  crystallizing session logs, decision-record shape, `kt check` fixes.
- Add JUnit 5 as a test-scoped dependency (with the Surefire plugin),
  and nothing else in the build.
- A generate command that writes every part into a separate output
  folder (never into `FinalParts/`), and a comparison of each generated
  part with its printed STL (volume, bounding box, area), reported in
  the repo.
- Tests that pin each part's numbers, each proven able to fail by a
  one-line change.
- Fix the two named bugs: `Plate8x1` building a 2×1 plate (it has no
  printed STL), and `axle(1)` throwing — fixed so that it reproduces
  the printed `Axle1.stl`.
- Move demo `main`s that only view a part into the generate command or
  tests, without changing any part.
- Pictures of parts for the README, rendered from the printed STLs or
  from what `Generate` makes.
- The phases of `PLAN.md` that Tog has ruled (STL files out of git after
  the release-asset archive; the move to Manifold; parts that know their
  connections), exactly as the plan states them.
- Carry out a ruling already made, exactly as ruled.
- Write decision records proposing the next cleanup or design step.
- Work on a branch, open a pull request, and merge it into `main` once
  a fresh-context review approves it.

## Always goes to Tog

- Any change to the geometry of a printed part (one in the release
  `printed-baseline-2026-12`, or one in a print project), and deleting
  any committed file other than as the plan's phase 5 states.
- The `.3mf` print projects, and rewriting the git history.
- The decision records the plan names: the part/connection model (ruled
  2026-12-11), the editor's technology.
- The Java version, the group id, and any dependency or build change
  beyond JUnit and the plan's move to JavaCSG `main`.
- Deleting or weakening a test, or marking one as skipped.
- The tag `funwithcubes-final`, the archive of the earlier designs:
  never moved or deleted.
- The licence.
- Anything in another repository.
```

## Options

### Approve as drafted

**Pros:**
- The file says what is true today, so a run reading it literally finds the parts the rules mean
- No permission changes, so nothing new to weigh

**Cons:**
- One more thing to read

### Keep the current wording

**Pros:**
- Nothing to do; the rules' intent is still clear to a careful reader

**Cons:**
- "A part that has a committed STL" literally matches nothing now, so the most important protection (no silent geometry change) rests on the run reading intent rather than words

### Approve with changes

**Pros:**
- You can also change what a run may do, for example the plates step or the new model in PLAN.md

**Cons:**
- Another round before the next driven run

## Recommendation

Approve as drafted. It costs nothing and closes the one gap that matters: the rule against silently changing a printed part's shape should name the printed parts where they actually are. Everything else is the same text you already approved.

## If nothing is decided

The file keeps its 2026-12-10 wording. Driven runs keep working from it, reading "committed STL" as "printed part".

## Ruling

**Approve as drafted** (`approve-as-drafted`). Tog, 2026-12-11, from the project pages.

## Done

2026-12-11: `tools/autopilot/DELEGATION.md` carries the drafted wording (written with the ruling, commit ac1f221); run 9 confirmed it word for word and closed the record.
