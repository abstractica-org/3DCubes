---
id: 2026-12-10-how-should-a-smartcubes-part-declare-where
title: How should a SmartCubes part declare where it connects to other parts?
status: done
stakes: high
confidence: 78
opened: 2026-12-10
ruled: 2026-12-11
repo: 3dcubes
by: 8434c5e5-a16c-475c-839a-074d29ffa42a
recommends: a-written-by-the-code-that-cuts-the-feature
---

## Problem

Phase 7 of the plan comes after Manifold, which is done. In phase 7 every part says where it can be joined to other parts. Phase 8 needs that to check an assembly, and phase 9 needs it so the editor can snap parts together. The plan says you decide the model first, and this record is that decision. It settles two things the rest of the plan builds on:

1. what a "connection point" is;
2. where in the code each point is written down, and how the tests prove it is true.

**What the parts have today** (read from the code):

- **Bars:** every bar cell has an 11 mm hole along all three axes. The hole is built from 8 mm sections, each with a snap ridge, so a clicker (the split snap pin) can snap in every 8 mm along it.
- **Dimples:** on every face of a bar, 4 mm-wide dimples sit at the grid corners: 4 mm in from each edge, then every 16 mm.
- **Plates:** plates have balls that seat in the dimples, and pockets for a clicker's flat base. Most pockets are a cross of two 7 mm slots, so the clicker sits at any of four quarter turns. The turn plate and the bent corner plates have round pockets, so the clicker can turn freely.
- **Clickers** are the pins.
- **Bearing parts** have 16 mm bearing seats, and the axles are 8 mm.

In these core parts (bars, braces, plates, clickers, bearing plates), every hole, pocket, dimple and ball sits on a 4 mm lattice across the face it is on, and points along one of the six axis directions. That holds for the 45° braces too: their holes stay on the grid. (A ball's height follows its plate: the bearing plates' balls sit 3.4 mm up.) Axles are different: an axle slides in its bearing, and the older axles' lengths (8n + 17.2 mm) are not on the lattice. So an axle is better described as a line with a position along it than as a fixed point.

Four more things are special.

- **The print sheet.** It breaks the lattice and axis rule. `PlateOfCorners` is a print sheet: 32 corner plates turned to many angles so they fit on one print bed. It is better treated as copies of the corner plates than as a part of its own.
- **The old bearing generator.** It does not break the rule, but it matters for where the points are written. Ten printed bearing parts come from an older generator, `BBAxlesAndPlatesOld`, which the plan has kept unchanged so far. Nine are made by calling it directly. `Axle1` is made through the newer `BBAxlesAndPlates`, which hands it on to the old code.
- **The parts that hold bought things.** These are the TT motor brick, the servo brick, the printer stand, and the motor adapters (`TTMotorAxle2`, `ServoMotorAdapter`, `ServoMotorClicker`, `ServoBallBearingClicker`). Each joins other SmartCubes parts through grid holes or a clicker end. They also have joins to things SmartCubes does not make. Those sit off the lattice and come in kinds of their own: the motor cavities and shaft holes, the bolt and nut holes (6 mm either side of the TT brick's centre line), the servo brick's 22 mm bearing seat, and the printer foot's recess. Two of these files, `TTMotorBrick` and `ServoBrick`, hold several pieces laid out side by side for printing. Like the print sheet, they are better treated as several parts with one print layout.
- **The wheel and its tyre.** Both are printed SmartCubes parts. The tyre fits round the rim, off the lattice. That is a join of its own kind, kept in phase 7.

**My proposal for these:** phase 7 declares every join between SmartCubes parts, including the grid holes of the motor bricks, the printer stand and the wheel. That includes the wheel and tyre, and the 16 mm ball bearing. The bearing is bought, but it is the system's own bearing (`BBDummy` is a printed stand-in for it), and phase 8's rule "an axle in a bearing" needs its seats. Joins to the motors, the bolts and nuts, the servo brick's 22 mm bearing and the printer stay out of phase 7. Nothing in phases 8–9 needs them, because the editor joins SmartCubes parts to each other. That narrows the plan's "every part declares its connections" to "every join to another SmartCubes part or to the 16 mm bearing", so it is part of what you rule.

**CSGBlox** is your other repo, and the plan names its Part/Assembly as the first draft. It turns out to hold no connections at all. A Part there is a name with a shape for viewing and a shape for printing, and an Assembly is a tree of parts moved into place. One idea is worth keeping: the position a part is used in is kept apart from the way it is turned for printing (clickers and axles print lying down). SmartCubes already has a small `Part` (a name and a shape), used by the fixed-size plates and the motor bricks, so that is the type that would grow.

**The proposed connection point is the same in every option below.** It has four things:

- **a kind:** for example a hole opening, a clicker-base pocket, a clicker end, a dimple, a ball, a bearing seat, an axle end, an axle hole (round and free in `BBPlateAxelFree`, flat-sided and locking in the axle-lock plates), the cross recess in `BBPlate` with the cross key that fits it, or tyre on rim. The full list is settled as the parts are done;
- **a position:** in mm, in the part's own "as used" position, on the 4 mm lattice for the core parts. The plan says "on the 16 mm grid"; the finer lattice is needed because holes sit at 12 + 16i and dimples at 4 + 16i;
- **a direction:** one of the six axis directions;
- **a turn rule:** whether a joint there may turn freely, every 90°, every 180°, or not at all. A cross pocket allows quarter turns, a round pocket allows any turn, and balls in dimples lock a joint. The editor needs this, and so do the rules in phase 8.

You may change this point model in your ruling. The options differ in **where the points are written and how they are kept true.** Whatever you choose, no part's shape may change.

## Options

### A: written by the code that cuts the feature

**Pros:**
- One source of truth. The helper in `Features` that cuts a hole or dimple returns the point together with the cut shape, and both are moved by the same step. A point cannot drift away from its hole when a part changes.
- Parts that come in sizes get their points for free: bars 1–12, braces 2–12, and plates of any size.
- A Part becomes a name, a shape, its connection points and a separate print turn. The catalogue, the assembly and the print file all come from one object.
- The tests check both ways:
  - at every declared point, a small test shape (a pin, a ball) fits, and solid material surrounds it;
  - a scan of every lattice point and direction finds no hollow feature (hole, pocket, dimple, seat) left undeclared, and a matching scan of each face finds no undeclared ball.

  The scans only look at lattice points. So "every part declares its connections" is measured for the holes, pockets, dimples, seats and balls on the lattice. Clicker ends, axle ends and anything off the lattice are checked only where declared. A scan would also hit the cavities that hold bought things; those are listed per part as "not a SmartCubes join" so the scan can skip them.

**Cons:**
- Every part-making method is touched, including `PlatesOld`, which despite its name makes the 11 committed plates. The shapes must come out identical, and **today's tests cannot prove that.** The 80 pinned parts are checked only on volume, area and outer size, so a hole cut 4 mm off its place would pass. Under A the declared point would move with the hole, so the new tests would pass too. Some parts touched have no pin at all: the 11 name-plate texts (they wait on the font record), the 14 fixed-size plates and `SimplePlates`.
- A therefore needs a check of its own. Every part would be made before the refactor and again after it, and each pair compared by shape: the volume of everything in one but not the other must be zero. That is the comparison `Backends` already makes between the two engines, but with no tolerance. `Backends` allows 0.5 %, and that would miss a moved dimple on a long bar. Zero is reachable: run 6 found 69 parts with exactly zero difference even across two engines, and the same engine on the same shape should give zero for all. It covers every part, pinned or not.
- For the ten parts from `BBAxlesAndPlatesOld` I propose leaving that code alone and writing their points beside it by hand. For those ten the single-source promise does not hold, though the scan test still checks them. Leaving it alone is my proposal, not an earlier ruling.
- It is the most work of the options: probably two or three runs, including the before/after shape check. The lattice scan adds a few minutes to the tests (my estimate, not measured).

### B: written in a separate list per part

**Pros:**
- No part-making code is touched, so there is no risk to any shape.
- The list is easy to read on its own: one table of each part's connection points.
- It carries the same point model, turn rule included, and the same two tests work.
- It is less work up front, perhaps one or two runs.

**Cons:**
- There are two places to keep in step. Change a part and forget its list, and only the tests notice. The probe test catches a wrong kind and the scan catches a missing hole. A wrong turn rule would need a third test (try the probe at each turn). Under A it can hardly happen, because the turn rule follows from which pocket is cut (cross or round). Under B it is typed by hand.
- Parts that come in sizes need their lists made by code anyway, and that code repeats the generator's arithmetic. In practice, it becomes a second copy of A's work.
- The plan says each part declares its points "next to its geometry". A separate list departs from that wording.

### C: no declarations — work the connections out from the shape

**Pros:**
- There is nothing to keep in step: the shape is the only source.
- No part-making code changes.

**Cons:**
- The shape cannot say what a hole is for, or how a joint may turn. A clicker-base pocket and a through hole are both just holes.
- It is fragile and slow: each part is scanned whenever it is used, and the editor rests on a guess.
- The plan asks parts to declare their connections, so this replaces the plan instead of carrying it out.

### Do nothing now

**Pros:**
- No work and no risk while you think about the model.

**Cons:**
- Phase 7 cannot start, and phase 8 (assemblies, with the printer stand as the test) and phase 9 (the editor) wait behind it.

## Recommendation

A, confidence 78.

**Why A over B.** A and B carry the same point model. The real trade is between a single source (A) and leaving the part code untouched (B). The parts come in sizes, so B's list must be generated by code that repeats each generator's arithmetic, and two copies of the same arithmetic drift. Under A, the code that cuts a hole is the code that declares it.

**A's risk can be checked.** A's main risk is touching every generator. The pinned tests alone do not guard against it, because they would miss a moved hole. So every refactoring step under A is checked part by part: the shape made before against the shape made after, with zero difference, over every part, pinned or not. The ten old bearing parts get points written by hand. The scans check their holes and seats, but five of them are axles, whose ends no scan checks.

**Why not higher than 78.** B's case is real if you would rather the generators stay exactly as they are until the editor exists.

**If you rule A,** the next run builds it for the bar (the commonest part) and the clickers only:

- the Part type;
- `Features` returning the point and the shape together;
- both tests;
- the before/after shape check, run on every part.

Then it stops at that pull request, so you can see what A looks like before it spreads to every part.

## If nothing is decided

Phase 7 does not start. The runs do only housekeeping and carry out the other records you have ruled; phases 8 and 9 wait.

## Ruling

**A: written by the code that cuts the feature** (`a-written-by-the-code-that-cuts-the-feature`). Tog, 2026-12-11, from the project pages.

## Done

2026-12-11 (run 8): A is the model. Built for the bars and the clickers, as the recommendation promised, and stopped at that pull request so you can see it before it spreads: `Features` helpers return the shape and its points together, `BasicBricks.bar` and `Clickers` return a part with name, shape, points and print turn, the probe and lattice-scan tests pass (and are shown able to fail), and all 110 parts made before and after are the same bytes (`SmartCubes/baseline/ShapeCheck`). Pictures: `docs/pictures/phase-7/`. The rest of phase 7 (braces, plates, bearing parts, wheel and tyre, the grid holes of the motor bricks and printer stand) follows in `PLAN.md`, part by part, each step with the same shape check.
