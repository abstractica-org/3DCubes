---
id: 2026-12-11-should-a-joint-in-a-saved-structure
title: Should a joint in a saved structure store its quarter turn, or take it from where the two parts are placed?
status: done
stakes: low
confidence: 80
opened: 2026-12-11
ruled: 2026-12-13
repo: 3dcubes
by: 0dad3321-5cd3-4399-a35b-fbca5a48aaae
recommends: each-part-is-placed-the-quarter-turn-is-read-from-the-placements-as-built
---

## Problem

Phase 8 will save a structure (for example the printer stand) as a file. The plan says the file holds the parts and each joint's choices: "kind, quarter turn, plain or bearing, stiffening plates". The quarter turn is which of the four 90-degree turns the second bar sits at around the joint's axis. Run 18's first step gives every bar its own place in the file: its grid cell and which way it is turned. A joint then names its two bars, where it is and its kind (fixed, turning plain, turning with a bearing). With both bars already placed, the quarter turn follows from the second bar's placement, so run 18 does not store it a second time. Storing it twice would let the file say two things that disagree. This differs from the plan's wording, and the file format will be built on it, so it is your call before saving is built.

## Options

### Each part is placed; the quarter turn is read from the placements (as built)

**Pros:**
- Nothing is said twice, so the file cannot contradict itself
- Works for frames with closed loops (like the printer stand), where a part is joined to several others
- Already built and tested

**Cons:**
- Departs from the plan's list of what a joint holds
- Moving one bar does not drag the bars joined to it along; the editor has to do that

### The joint stores the quarter turn; the second part's place is worked out from the first part and the joint

**Pros:**
- Matches the plan's wording
- Moving or turning a part carries the parts joined to it along

**Cons:**
- In a closed loop a part's place is worked out twice, along two paths, and the two may disagree, so a check is needed anyway
- Needs a first part to start from, and an order to work in

### Store both and check that they agree

**Pros:**
- The file reads the way the plan describes it
- Any disagreement is reported

**Cons:**
- Every saved file carries a fact twice, and every edit must keep both right
- More code for no new ability

## Recommendation

Place each part and read the quarter turn from the placements. Frames like the printer stand close loops, and in a loop a stored quarter turn says something the placements already say, so the file can contradict itself. Placing each part keeps the file to one fact per thing. The editor in phase 9 can still offer "turn this joint a quarter" as a button that moves the second bar. The plan's line would be reworded to say the quarter turn is read from the placements.

## If nothing is decided

Runs keep the model as built (each part placed, no stored quarter turn) and do not build saving to files on it until this is ruled.

## Ruling

**Each part is placed; the quarter turn is read from the placements (as built)** (`each-part-is-placed-the-quarter-turn-is-read-from-the-placements-as-built`). Tog, 2026-12-13, from the project pages.

## Done

2026-12-14: nothing to change in the code, which already reads the quarter turn from the placements; `PLAN.md` (phase 8), `Joint`'s description and `knowledge/structures/` now say so. Saving to files (not built yet) stores each part's placement and no quarter turn.
