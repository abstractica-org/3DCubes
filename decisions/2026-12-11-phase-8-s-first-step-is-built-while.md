---
id: 2026-12-11-phase-8-s-first-step-is-built-while
title: "Phase 8's first step is built while phase 7 still waits on the motor bricks — may it be merged now?"
status: proposed
stakes: low
confidence: 80
opened: 2026-12-11
repo: 3dcubes
by: 0dad3321-5cd3-4399-a35b-fbca5a48aaae
recommends: merge-it-now-phase-8-runs-alongside-the-motor-bricks
---

## Problem

The plan (PLAN.md) says the phases go in order, and that a phase waiting on your decision holds back the phases after it. Phase 7 (every part says where it joins other parts) is finished except for the two motor bricks. Those wait on your answer to decisions/2026-12-11-the-two-motor-bricks-are-each-printed.md, which asks how a print file holding several bolted pieces should declare its joins. Run 18 went ahead and built the first step of phase 8 anyway. That step is a "structure" of bars placed in 16 mm grid cells and joined by joints. It turns a fixed joint into a clicker and two square plates, and a plain turning joint into a clicker, a square plate and a turn plate. Tests prove that each joint lands on the grid and comes out rigid or turning as its kind says. A structure check also reports a turning joint that another join holds still. Nothing about any printed part changes: all 110 parts come out the same bytes, and 518 tests pass. Neither the motor bricks nor the printer stand (phase 8's test case) depend on this step. The fresh reviewer found the code correct but rejected merging it on process alone, because the plan's gate is yours to open. The work waits on its pull request (the autopilot-run-18 branch).

## Options

### Merge it now, phase 8 runs alongside the motor bricks

**Pros:**
- Phase 8 keeps moving: the next runs can build the bearing joint, saving to files and the printer stand
- The motor bricks are not used by phase 8's first steps, so nothing is built on an open question
- The code is already reviewed as correct

**Cons:**
- Bends the plan's own rule that phases go strictly in order
- If the motor-brick ruling changes how a part is modelled, phase 8 code may need a small change later

### Wait until the motor-brick record is ruled and carried out

**Pros:**
- Keeps the plan's order exactly
- Phase 7 is closed cleanly first

**Cons:**
- Runs have nothing toward the goals to do until you rule; the branch sits idle
- Costs a run or two of delay for a question phase 8 does not depend on

### You review the pull request yourself and merge it if you like it

**Pros:**
- You see phase 8's first shape (bars in cells, joints, recipes) before anything builds on it

**Cons:**
- Takes your time on code you would rather not read
- Same waiting as the option above until you get to it

## Recommendation

Merge now. The plan's rule protects against building on an unanswered question, and phase 8 does not build on the motor bricks. The motor-brick record already says that if nothing is decided they declare no joins and phase 8 goes ahead, but that was a run's own proposal, so it is your call. Waiting costs runs and gains nothing concrete. If you agree, the next run merges this pull request and goes on with phase 8. That run would treat phases 7 and 8 as running side by side until the motor bricks are ruled.

## If nothing is decided

The pull request stays open and the runs do only housekeeping (phase 8 does not move) until you rule this record or the motor-brick record.
