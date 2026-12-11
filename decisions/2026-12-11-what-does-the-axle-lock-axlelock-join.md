---
id: 2026-12-11-what-does-the-axle-lock-axlelock-join
title: What does the axle lock (AxleLock) join, so its connection points can be declared?
status: done
stakes: low
confidence: 85
opened: 2026-12-11
ruled: 2026-12-11
repo: 3dcubes
by: 9a4fe252-355c-43f2-8391-0be06d3080ec
recommends: tell-me-what-it-joins
---

## Problem

Phase 7 gives every part a list of the places where it joins other parts, so that later phases can check builds. This run did the axles: each one now says where its head and its snap end are. One small printed part is left that the code does not explain: AxleLock (BBAndAxles/AxleLock.stl, 10.1 × 9.2 × 2 mm). It is a 2 mm thin slice of a very short axle: a head at one end, then a 4 mm gap splits it into two prongs, each ending in the axle's snap lip, 5.2 mm from the head. Nothing in the code, the plan or the catalogue says what it goes into: an axle's slit, a hole, or something else. A connection point describes a join, so I cannot write its points without knowing what it joins.

## Options

### Tell me what it joins

**Pros:**
- A sentence from you (for example 'it pushes into the axle's end slit to stop it squeezing' or 'it goes through a hole like a tiny axle') lets a run declare it correctly.
- The points then match how the part is really used, so phase 8's checks are right.

**Cons:**
- Needs your time, a sentence or a photo.

### Declare it from its shape alone

**Pros:**
- No need to wait: it would be declared like a flat axle 1 unit long, with a head and a snap end 5.2 mm apart, holding at half turns.
- Phase 7 covers every part.

**Cons:**
- If that is not how it is used, the points are wrong, and phase 8 would accept builds that do not work, or reject builds that do.
- It would need its own probes, because it is only 2 mm thick.

### Leave it without points

**Pros:**
- Nothing wrong gets written.
- Costs nothing.

**Cons:**
- The part cannot be used in an assembly in phase 8 or in the editor in phase 9.
- Phase 7 ends with one part missing.

## Recommendation

A join that is guessed is worse than no join: the whole point of these lists is to check builds, and a wrong one checks them wrongly. One sentence from you settles it. Until you answer, runs leave AxleLock without points and go on with the bearing housing, so nothing waits on this.

## If nothing is decided

AxleLock stays without connection points. The other parts go ahead, and phase 7 is reported done with this one part missing.

## Ruling

Tog, 2026-12-11, from the project pages: The axle lock slides into the slit at an axle's end, after that end has gone through a hole, to stop the end squeezing; its barbs catch the hole's inner edge, so its connection points describe that single join.

## Done

2026-12-11, run 15: `AxleLock` now declares one point, of a new kind `AXLE_LOCK`, where its barbs catch the hole's edge (the barbs' shoulder, facing the lock's head, half turns), with a probe that proves it against the shape; the part's shape is unchanged (all 110 parts the same bytes before and after).
