---
id: 2026-12-12-what-holds-the-ends-of-the-axle
title: What holds the ends of the axle that keeps a ball-bearing joint together?
status: proposed
stakes: medium
confidence: 80
opened: 2026-12-12
repo: 3dcubes
by: 01576f0a-54f4-41a8-9077-b216f5de7266
recommends: a-bearing-plate-and-a-bearing-on-each-outer-face-the-axle-s-ends-on-those-bearings
---

## Problem

A ball-bearing joint lets one bar turn on another. Between the two bars sit two bearing plates (BBPlate), the bought 16 mm thrust bearing between them, and a small free insert in each plate. This run built that in code, and by the numbers everything fits. But nothing in it stops the two bars from being pulled apart. The plan says an axle runs through both bars and holds the stack together, with its head on one side and its snap end on the other. It does not say what the head and the snap end rest on.

The head cannot sit inside the joint, on the inserts. A bar's hole is 11 mm wide at the face but narrows to 9 mm a little way in (the ridge the clickers snap behind), and the axle's head is 10.1 mm wide. So the axle must go all the way through both bars and end on the outside. Two bars joined this way are 56 mm thick (24 + 8 + 24), when each is one cell thick along the axle.

I tried the axle lengths in code. Axle5, Axle9 and Axle13, which you have printed, are exactly the lengths for a bar or stack 24, 56 or 88 mm thick with a bearing plate and a bearing on each outer face: Axle9 is 69.2 mm between head and snap end, and 56 mm plus a plate and bearing on both sides is 68.8 mm. That looks like your design, but it is my reading of the numbers. You have built these joints and I have not. The answer decides which parts the joint adds to the parts list, and which axle length it picks.

## Options

### A bearing plate and a bearing on each outer face, the axle's ends on those bearings

**Pros:**
- Fits by the numbers with 0.4 mm of play in total, with Axle9 for two one-cell bars
- Explains the lengths of the printed Axle5, Axle9 and Axle13
- The axle's ends rest on bearings, so it turns easily even when the joint is pulled

**Cons:**
- Three bearings and four bearing plates for one joint
- The ends stick out about 8 mm or more on both outer faces, so nothing else can sit there
- It is read from the numbers, not from a built joint

### Nothing extra: the axle's head and snap end sit in the outer ends of the bars' own holes, on the ridge

**Pros:**
- No extra parts: one bearing, two plates, two inserts and the axle
- The axle is sunk into the bars, so the outer faces stay almost free

**Cons:**
- The best length is Axle7 in the newer counting (53.2 mm between head and snap end), which is not among the printed parts; the printed file called Axle7 is an older, longer one
- About 2.4 mm of play, so the joint is loose along the axle
- The axle's ends rub on plastic, and the ridge is narrow

### A bearing plate and a free insert on each outer face, without outer bearings

**Pros:**
- Needs only one bearing
- The axle's ends rest on a flat insert and not on the narrow ridge

**Cons:**
- The nearest length is Axle8 in the newer counting (61.2 mm), also not among the printed parts
- 2.4 mm of play unless a thin spacer is added
- The axle's ends rub on plastic

### No axle belongs to the joint: you place axles yourself in a structure, and the joint only says it needs one

**Pros:**
- Works for wheels, gears and long axles through many bars, where the axle is not one joint's
- The code never guesses a length

**Cons:**
- More work for whoever builds: the parts list is incomplete until an axle is placed
- Still needs an answer on what the axle's ends may rest on

## Recommendation

It is the only one of the arrangements I tried that fits closely with an axle you have printed, and the same sum gives Axle5 for one bar and Axle13 for an 88 mm stack. Three matches are unlikely to be chance. The cost in bearings is real, so if you use the simpler way in practice, say so: your printed joints outrank my numbers. In all cases the axle would be worked out from the bars it passes through, since the same joint needs a longer axle when the bars are thicker. If you have a built joint at hand, a single sentence on what its axle's head rests on settles this.

## If nothing is decided

The ball-bearing joint stays in the code without its axle, and says so. Runs go on with the rest of this phase (the check that no parts overlap, saving once you have ruled on it). The printer stand does not wait on this unless it uses a bearing joint.
