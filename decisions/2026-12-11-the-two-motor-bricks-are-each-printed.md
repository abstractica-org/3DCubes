---
id: 2026-12-11-the-two-motor-bricks-are-each-printed
title: The two motor bricks are each printed as several pieces in one file — should they declare their joins as one assembled brick, as separate pieces, or not yet?
status: done
stakes: low
confidence: 75
opened: 2026-12-11
ruled: 2026-12-12
repo: 3dcubes
by: 29dbf2da-b956-4303-a5a7-766fcbb3381e
recommends: one-assembled-brick
---

## Problem

Phase 7 asks every part to say where it joins other parts (its "connection points"). The last parts left are the two motor bricks. Each STL file is not one body but a print layout of several pieces laid side by side on the bed, which you bolt together around the motor:
- The TT motor brick (`TTMotorBrick.stl`): a long 8-cell bottom piece and a lid that clamps the yellow TT motor between them with four bolts. Everything that joins a bar (clicker holes in all three directions and the dimples) is on the two end cells of the bottom piece; the lid joins only the motor and the bolts.
- The servo brick (`ServoBrick.stl`): a 5×3-cell mount brick full of clicker holes and dimples, plus two pairs of clamp halves, one pair round the MG996R servo and one round its 22 mm output bearing, bolted through.
Until now every part has had one shape in the position it is used, plus one turn that lays it on the bed. That cannot describe a file of several pieces, so the model needs a choice before these two can declare anything. (The other motor parts — the adapters and the motor clickers — are single pieces and are being done this run without needing this.) Nothing about the printed shapes changes in any option.

## Options

### One assembled brick

**Pros:**
- Matches how the brick is used: you bolt it once round the motor and from then on place it as one brick, which is how the editor (phase 9) would offer it
- The points are simple: the bar joins on the assembled brick's end cells, as for a bar
- The print file stays exactly as it is, made from the pieces by a layout step

**Cons:**
- The part's shape (assembled) is no longer what the file holds turned; the model gains a 'layout' step for these two parts
- The pieces cannot be placed or checked separately

### Separate pieces

**Pros:**
- Every piece is a part of its own with its own points, the most literal model
- The same idea could later describe other multi-piece files

**Cons:**
- Most work, and the bolted joins between pieces need new kinds (bolts are bought parts, outside phase 7)
- In an assembly you would place two or five pieces where you mean one motor brick

### Not yet

**Pros:**
- No model change now; phase 7 can be called done with these two as the documented exception (like the corner print layout)
- Phase 8's test, the printer stand, does not use motors

**Cons:**
- The motor bricks cannot be used in checked assemblies or the editor until it is decided
- The question comes back later anyway

## Recommendation

One assembled brick. A motor brick is put together once and then used as one brick, so modelling it as one part is what makes it useful in assemblies and later in the editor; the pieces only exist for the printer. The cost is small: the two parts get a layout step that lays their pieces on the bed, and a test that the file it makes is byte for byte what it is today. Separate pieces is more faithful but buys nothing phase 8 or 9 needs and drags in bolt joins. "Not yet" is safe but only delays the same question. Confidence 75: I looked at all three and at doing "not yet" now with "assembled" in phase 8; the assembled brick still looks best, but you may see the bricks as kits of pieces, which would favour separate pieces.

## If nothing is decided

The two motor bricks declare no points and are listed as phase 7's exception beside the corner print layout; phase 8 (structures and rules, tested on the printer stand) goes ahead without them.

## Ruling

**One assembled brick** (`one-assembled-brick`). Tog, 2026-12-12, from the project pages.

## Done

2026-12-12 (run 18): both bricks are one part, the assembled brick, with their points on it: the TT brick's two end cells (10 holes, 40 dimples) and the servo brick's mount (31 holes, 64 dimples). A layout step makes the print files, which are the same bytes as before. One correction to the problem above: the servo file holds three pieces, not five. The mount and the lower clamp halves are one body; the two upper halves are loose lids.
