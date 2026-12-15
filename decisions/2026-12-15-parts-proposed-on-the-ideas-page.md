---
id: 2026-12-15-parts-proposed-on-the-ideas-page
title: Should the parts proposed on the ideas page become SmartCubes parts now?
status: done
stakes: low
confidence: 80
opened: 2026-12-15
ruled: 2026-12-15
repo: 3dcubes
by: session dfda3a33
recommends: keep-them-on-the-ideas-page-until-the-editor-is-done
---

## Problem

On 2026-12-14, in conversation, Tog asked for a car that can steer, bigger motors with a brick for them, and wheels in more sizes. Claude drew them on a private ideas page (https://claude.ai/artifact/45KL2V4rXKpCakSm4EtuJe): a buggy with servo steering, a brick for a 37 mm geared motor (the Pololu 37D was the best fit found), wheels of 80, 120, 160 and 240 mm, and printed gears. The code is in ~/incoming/buggy/ (Motor37Brick.java, BuggyParts.java, Gears.java), outside the repo. None of it has been printed. The weakest point is untested: a printed gear's hole on the motor's 6 mm D-shaft is estimated to carry about 5 kg·cm, and a 6 kg car on a 20 % slope needs about 3 at the motor. The goals are the plan's nine phases, with the browser editor last, and these parts are in none of them. Driven runs only build what the goals say. So putting these parts in the repo means changing the goals. The question is whether to do that now or after the editor.

## Options

### Keep them on the ideas page until the editor is done

**Pros:**
- The runs stay on phase 8 and the editor, which Tog wants before anything else
- The parts can be judged in the editor, built into real structures, before they are committed
- Nothing to undo if a test print shows the design is wrong

**Cons:**
- The car stays a picture for weeks
- The code sits outside the repo, in ~/incoming/buggy/, with no tests

### Tog test-prints the motor gear's hole first, then decides

**Pros:**
- Answers the one question that decides whether the 37 mm motor brick works at all
- Needs no change to the repo or the goals: one small print from the code on the page

**Cons:**
- Costs Tog a print and a motor (about €31) before the editor exists
- Still leaves the other parts uncommitted

### Add them now as a new phase in the goals

**Pros:**
- The parts get the same tests and pins as the rest
- A run can do the work

**Cons:**
- Comes before the editor, against Tog's order: editor first
- Commits printed parts nobody has printed, against the rule that a printed part is the final test
- The motor's mounting has only been checked against its drawing

## Recommendation

Tog's order is the editor first, and these parts have not been printed, which the project treats as the final test. The page keeps them visible and the code is saved. If Tog wants to know sooner whether the 37 mm motor will work, the test print of the gear's hole fits beside this option: it needs no repo change.

## If nothing is decided

The parts stay on the ideas page and in ~/incoming/buggy/. No run touches them, and the plan goes on to the editor.

## Ruling

**Keep them on the ideas page until the editor is done** (`keep-them-on-the-ideas-page-until-the-editor-is-done`). Tog, 2026-12-15, from the project pages.

## Done

2026-12-15, driven run 22: nothing to build now. The buggy, the 37 mm motor brick, the wheel sizes and the gears stay on the ideas page and in `~/incoming/buggy/`; no run touches them until the editor (phase 9) is done.
