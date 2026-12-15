---
id: 2026-12-15-how-should-a-structure-s-stiffening-plates-be-chosen
title: "How should a structure's stiffening plates be chosen?"
status: done
stakes: medium
confidence: 80
opened: 2026-12-15
ruled: 2026-12-15
repo: 3dcubes
by: session dfda3a33
recommends: list-every-possible-plate-then-choose-the-best-set-as-a-whole
---

## Problem

Every joint that does not turn should get plates on as many sides as there is room for, and no plate may reach past the beam it lies on (Tog's rules, 2026-12-14 and 15, in `knowledge/structures/stiffening-plates/`). Tog also wants the L, T and X plates used wherever they fit, because they give the most stability. The code already makes them: `PlatesOld.sidePlatePart(xNeg, xPos, yNeg, yPos)` makes L, T and X with 4 mm extra at each arm's end, and `SimplePlates.plate(filled, holes)` makes any flush shape on the grid. Today `Structure.stiffenersThatFit` lists each place for one joint's plate on its own, from four shapes. Choosing the set is left to whoever builds.

Session dfda3a33 tried choosing plates for five models on Tog's ideas page (https://claude.ai/artifact/45KL2V4rXKpCakSm4EtuJe; the scratch code is `flat()` and `stiffen()` in `~/incoming/buggy/Buggy.java` on Tog's machine). It placed plates one at a time in an order. The plates block each other, through faces, clickers and moving parts, so the order decided the result. With big plates first, the buggy's steering pivots, which carry load, lost their only plate. With one plate per joint first, big plates were lost elsewhere. The best buggy got 47 L, T, X and three-long plates, and still left 2 of 92 fixed joints bare, one of them a pivot. A structure saved as a file (phase 8) and the editor (phase 9) both need a way to choose plates that does not depend on an order.

## Options

### Keep listing each plate alone and let the builder choose

**Pros:**
- Nothing to build
- Tog keeps full control in the editor

**Cons:**
- Tog has to find the best set by hand on every structure
- Breaks the rule "as many sides as there is room for" whenever he misses one
- The L, T and X plates are not offered at all

### Choose plates greedily, in an order, as the scratch code does

**Pros:**
- Simple, and already tried on five models
- Fast enough

**Cons:**
- The order decides the result. On the buggy every order left a load-carrying joint bare or lost big plates
- Every fix to the order breaks something else

### List every possible plate, then choose the best set as a whole

**Pros:**
- Finds the best set the rules allow, with no order to tune
- Every fixed joint gets a plate wherever any set allows it
- It can name the joints no set can plate, which are design problems for Tog: a bar moved or one cell longer
- The editor can show its choice and let Tog change it

**Cons:**
- More code: candidate plates, collisions between them, and a solver
- Checking which candidates collide is the slow part: maybe 15–30 minutes for a model the size of the buggy, once per structure
- Weights such as "T counts more than a long plate" are a judgement, and Tog may want to tune them

## Recommendation

Only this option meets Tog's rule without an order to tune. It works in three steps. (1) Candidates: every plate the generators make (X, T, L, three-long and long flat plates, flush, plus the corner plates) in every place where all its tiles lie on faces of parts that are fixed to each other. Each candidate is checked alone: nothing reaches past a beam, nothing overlaps, and no plate crosses a turning joint. Then every pair of candidates is checked for collisions. (2) Choice, by an exact solver. It must: pick no two colliding candidates, and give every fixed joint at least one plate wherever some set can. It aims for: the most sides covered, with X, T and L counting more than long plates and corner plates. (3) A report of the joints no set can plate. It belongs in `structure/`, beside `Stiffener`, with tests. The flush L, T and X are made with `SimplePlates.plate` and are new parts: no existing part changes.

## If nothing is decided

Plates stay one joint's choice at a time. The printer stand and later structures are plated by hand, and the editor has nothing to propose.

## Ruling

**List every possible plate, then choose the best set as a whole** (`list-every-possible-plate-then-choose-the-best-set-as-a-whole`). Tog, 2026-12-15, in conversation with session dfda3a33.

Tog's words: “Write it down and let the driven runs build it”

## Done

2026-12-15, driven run 22: built as recommended. `structure/FlatPlate.java` (flush TWO, THREE, L, T, X from `SimplePlates.plate`), `structure/PlateChooser.java` (every candidate checked alone, collisions between every two, an exact branch-and-bound choice, the bare joints named with why), with `FlatPlateTest` and `PlateChooserTest`; facts in `knowledge/structures/stiffening-plates/plate-chooser/`. Run 22's report lists the choices it made on Tog's behalf.
