---
id: 2026-12-11-should-a-connection-point-s-turn-rule-describe
title: "Should a connection point's turn rule describe the feature itself, or the whole joint?"
status: proposed
stakes: low
confidence: 85
opened: 2026-12-11
repo: 3dcubes
by: f566ea22-fc29-4036-83b5-f1f06149b363
recommends: turn-rule-the-feature-s-own-symmetry-the-joint-is-worked-out-in-phase-8
---

## Problem

You ruled that every SmartCubes part declares its connection points, and each point carries a "turn rule": free, quarter turns, half turns or fixed. Your ruled record described it as "whether a joint there may turn", for example "balls in dimples lock a joint". While building it for the bars and clickers (run 8, pull request on branch autopilot-run-8), I found that a single point cannot know that. Whether a joint turns depends on both parts and on the other points of the same joint. One ball in one dimple can still turn; four balls in four dimples cannot. So the code now records the feature's own symmetry: a round hole is free, a clicker's flat-sided base or tip turns by half turns, a cross-shaped pocket by quarter turns, and a dimple is free. Whether a whole joint can turn is worked out in phase 8 (assemblies and rules) from all the points that meet. This is a small change to the point model you ruled, so it is yours to confirm. Nothing else waits on it: the bars and clickers work either way, and changing it later means changing a few words in the code.

## Options

### Turn rule = the feature's own symmetry; the joint is worked out in phase 8

**Pros:**
- Each point says only what is true of it alone, so it can be checked on the part itself, without knowing what it will be joined to
- A dimple, a round hole and a cross pocket each get one honest value
- Phase 8 already has to look at all the points of a joint to check it, so working out the joint's turn there costs nothing extra

**Cons:**
- Differs from the record's wording, so the record and the code must say the same thing (the knowledge tree now notes the difference)
- Someone reading one point alone cannot tell whether that joint will lock

### Turn rule = whether a joint there may turn (the record's wording)

**Pros:**
- Matches the record word for word
- One look at a point says what the joint does

**Cons:**
- A single point cannot know it: one ball in a dimple turns, four do not, so the value would often be a guess
- Dimples would have to be marked 'fixed' even though alone they are not, and phase 8 would still need its own check

### Leave it as it is until phase 8 and decide then

**Pros:**
- No work now; phase 8 will show what the rules really need

**Cons:**
- Every family of parts done before then is written with the symmetry meaning anyway, and would need going over again if you choose the other one

## Recommendation

Choose the symmetry meaning. A point can only truthfully describe itself. The example in the record ("balls in dimples lock a joint") is a fact about several points together, and phase 8 has to look at all of a joint's points anyway to check it. The symmetry is also what the code that cuts the feature knows (round cutter, cross cutter), which keeps option A's promise that the cutting code writes the point. Confidence 85.

## If nothing is decided

The code keeps the symmetry meaning (built in run 8), and the next runs use it for the other parts. Nothing is blocked.
