---
id: 2026-12-15-should-a-plate-that-takes-the-place
title: "Should a plate that takes the place of a joint's own small plate count as stiffening that joint?"
status: done
stakes: low
confidence: 80
opened: 2026-12-15
ruled: 2026-12-23
repo: 3dcubes
by: 2304ffdc-9b99-4628-9f58-2c1084944b2d
recommends: yes-a-plate-standing-in-for-joints-small-plates-counts-as-stiffening-them
---

## Problem

You ruled that the plate chooser should use your printed plates and prefer them (2026-12-15), and run 25 did that. On the saved printer stand the edges' LongPlate2_el and the front side corners now match your stand exactly. The feet do not, quite. Each foot sits on four joints. Between foot and stand each joint has two small square plates (SinglePlate), one on each side of the gap, and your stand replaces each layer of four with one SquarePlate: two per foot. The chooser now puts one SquarePlate under each foot, on the stand's side. It never offers the second one, on the foot's own faces. The reason: the chooser counts a plate only when it lies across a joint, from one part to the next. A plate that only takes the place of joints' own small plates bridges nothing, so the chooser sees no gain in it. The 16 foot joints still count as having no stiffening plate. Making them count needs a new rule: a tile that stands in for a joint's own small plate counts as stiffening that joint. It would apply to every structure, not just the feet.

## Options

### Yes: a plate standing in for joints' small plates counts as stiffening them

**Pros:**
- The chooser would put both SquarePlates under each foot, as on your stand
- Matches what holds the feet in practice: one big plate across four joints is stiffer than four small ones
- Works the same for any structure where several joints lie side by side in one plane

**Cons:**
- A new rule in the chooser for every structure: more candidates, a little slower
- A plate that bridges no two parts is a different kind of stiffening from the rest; it might be picked where you would rather keep the small plates

### No: keep counting only plates that lie across a joint

**Pros:**
- No new rule; the chooser stays as it is
- The stand passes every check as saved

**Cons:**
- The saved stand has one SquarePlate per foot where yours has two, and its parts list asks for 16 SinglePlates (four per foot) that you replaced
- The 16 foot joints are reported as having no stiffening plate

## Recommendation

Your stand shows the bigger plate is what you want under a foot, and the same reasoning holds wherever several joints sit side by side in one plane. The cost is one more kind of candidate in the chooser. The run would add it with tests and regenerate the stand. If you would rather keep the small plates somewhere, saying so now is cheaper than later.

## If nothing is decided

The stand stays saved with one SquarePlate per foot. It passes every check. Runs go on to the editor (phase 9), as you ruled.

## Ruling

**Yes: a plate standing in for joints' small plates counts as stiffening them** (`yes-a-plate-standing-in-for-joints-small-plates-counts-as-stiffening-them`). Tog, 2026-12-23, from the project pages.

## Done

2026-12-23, run 35: the plate chooser and the editor count a joint as plated when a plate's tile takes the place of its small plate. The saved stand has both square plates under each foot and no bare joint. It also got eight LongPlate2 on the uprights' ends, each in the place of two small plates; none of its other plates moved. Where the ruling left room: such a plate takes the place of one that lies across a joint only where more joints get a plate that way (it did not happen on the stand), and one that lies across none is offered only where it replaces two small plates or more.
