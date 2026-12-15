---
id: 2026-12-12-what-holds-the-ends-of-the-axle
title: What holds the ends of the axle that keeps a ball-bearing joint together?
status: done
stakes: medium
confidence: 70
opened: 2026-12-12
ruled: 2026-12-13
repo: 3dcubes
by: 01576f0a-54f4-41a8-9077-b216f5de7266
recommends: a-bearing-plate-and-a-bearing-on-each-outer-face-the-axle-s-ends-on-those-bearings
---

## Problem

A ball-bearing joint lets one bar turn on another. Between the two bars sit two bearing plates (BBPlate), the bought 16 mm thrust bearing between them, and a small free insert in each plate. This run built that in code, and by the numbers everything fits. But nothing in it stops the two bars from being pulled apart. The plan says an axle runs through both bars and holds the stack together, with its head on one side and its snap end on the other. It does not say what the head and the snap end rest on.

The head cannot sit inside the joint, on the inserts. A bar's hole is 11 mm wide at the face but narrows to 9 mm a little way in (the ridge the clickers snap behind), and the axle's head is wider than that (10.1 mm in today's code, 9.3 mm on the printed Axle5, Axle9 and Axle13). So the axle must go all the way through both bars and end on the outside. Two bars joined this way are 56 mm thick (24 + 8 + 24), when each is one cell thick along the axle.

I tried the axle lengths in code, measured between head and snap end. The printed axles are 21.2 mm (Axle1), 37.2 (Axle5), 61.2 (Axle6), 69.2 (Axle7 and Axle9), 77.2 (Axle8), 69.2 again with a snap end at both ends (SlittedAxle9) and 101.2 (Axle11 and Axle13). Two of them suit this joint, in two different ways. 69.2 fits closely when each outer face also gets a bearing plate and a bearing (68.8 mm). 61.2 fits loosely when each outer face gets a bearing plate and a free insert (58.8 mm). So the numbers do not settle which one you meant. You have built these joints and I have not. The answer decides which parts the joint adds to the parts list, and which axle length it picks.

## Options

### A bearing plate and a bearing on each outer face, the axle's ends on those bearings

**Pros:**
- Fits by the numbers with 0.4 mm of play in total, with the printed Axle9 (or Axle7) for two one-cell bars
- The same arrangement suits the printed 37.2 mm axle (one 24 mm bar) and the 101.2 mm ones (an 88 mm stack)
- The axle's ends rest on bearings, so it turns easily even when the joint is pulled
- The snap end gets its best grip: it is 9.3 mm wide and the bearing's hole 8.4 mm (the printed stand-in's size in the code, not measured on a real bearing), so it catches by about 0.45 mm on each side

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
- The snap end barely catches: 9.3 mm against the ridge's 9 mm, 0.15 mm on each side
- The axle's ends rub on plastic, with no bearing to take the pull between the bars

### A bearing plate and a free insert on each outer face, without outer bearings

**Pros:**
- Needs only one bearing
- Fits the printed Axle6 (61.2 mm)
- A 10.1 mm axle head (Axle6 has one) rests well on the insert, 0.55 mm on each side
- With the thin spacer you have printed (BBSpacer) under the snap end, that end catches by about 0.5 mm on each side too, and the play drops to 1.0 mm

**Cons:**
- Without that spacer the snap end barely catches: the insert's hole is 9 mm, so 0.15 mm on each side
- 2.4 mm of play unless a thin spacer is added
- The axle's ends rub on plastic, with no bearing to take the pull between the bars

### No axle belongs to the joint: you place axles yourself in a structure, and the joint only says it needs one

**Pros:**
- Works for wheels, gears and long axles through many bars, where the axle is not one joint's
- The code never guesses a length

**Cons:**
- More work for whoever builds: the parts list is incomplete until an axle is placed
- Still needs an answer on what the axle's ends may rest on

## Recommendation

It holds the axle best: the snap end catches by about 0.45 mm on each side, against 0.15 mm in the other two (a thin spacer under the snap end evens this out for the plate and insert). It also fits most closely, with 0.4 mm of play against 1.0 mm with that spacer and 2.4 mm without, and keeps the joint turning easily when the bars are pulled apart. It works with an axle you have printed, but so does the plate and insert without outer bearings (Axle6), which is cheaper, so the lengths alone do not prove which one you designed. That is why I am not more certain. The cost in bearings is real: if you use a simpler way in practice, say so, because your built joints outrank my numbers. In all cases the axle would be worked out from the bars it passes through, since the same joint needs a longer axle when the bars are thicker. If you have a built joint at hand, one sentence on what its axle's head rests on settles this.

## If nothing is decided

The ball-bearing joint stays in the code without its axle, and says so. Runs go on with the rest of this phase (the check that no parts overlap, saving once you have ruled on it). The printer stand does not wait on this unless it uses a bearing joint.

## Ruling

**A bearing plate and a bearing on each outer face, the axle's ends on those bearings** (`a-bearing-plate-and-a-bearing-on-each-outer-face-the-axle-s-ends-on-those-bearings`). Tog, 2026-12-13, from the project pages.

## Done

2026-12-15 (run 23): built as ruled. Each bearing joint gets a `BBPlate` and a thrust bearing on each part's far face and the newer axle through both, its head on one bearing and its snap lip 0.4 mm past the other; its length comes from the parts (two one-cell bars take Axle9). Bearing joints in a line on one axis share one axle (decided in the run: two axles could not both pass through the middle part). `JointRecipes.axleParts`, `Structure.axles`, `AxleTest`.
