---
type: project-node
summary: "Open before tuning `PlateChooser` for speed, or when choosing plates is slow — candidates, collisions and search measured on cubes, a cross, grids and the printer stand, and the bounds that were tried and did not help."
verified: 2026-12-23
---

# What the plate chooser costs

What it costs (resolution 32, on this machine): two cubes 4 candidates; a cross (a cube with four 3-long bars) 58 candidates in 2.3 s, their collisions 1 s, the choice 15 ms; a 3 by 3 grid of cubes, 12 joints, 122 candidates in 4.8 s, collisions 2.5 s, the choice 1.5 s (0.45 million nodes). The choice grows fast with one large group of candidates that all touch each other: a 4 by 4 grid of cubes (24 joints) did not finish in 14 minutes, also with a table of free sets already solved (tried, not kept: it halved the nodes on the 3 by 3 and saved no time). Before the clique bound the 3 by 3 took 124 million nodes and 76 s. A weaker bound by tile faces and the cubes a plate fills between its tiles (each taken by one plate at most) was tried too and pruned no more. Where the gap is: on the 3 by 3 the root's bound says 44 sides, the best set covers 28. A structure of bars is sparser than a grid of cubes. The first real one, the printer stand (run 23, 104 fixed joints, 48 parts): 760 candidates in 41 s, the choice in 20 s more (25 groups, the largest 75 candidates, 35 thousand nodes), 148 plates; `check` on the result 14 s. With the printed plates (run 25): 890 candidates in 47 s (264 TWO, 48 LONG_EL, 40 SIDE_CORNER, 42 SQUARE, 144 THREE, 276 L, 64 T, 4 inside and 8 outside corners), collisions 28 s, the choice 0.5 s (25 groups, the largest 85, 163 thousand nodes), 124 plates; `PrinterStandStructure.main` in 106 s all told. Fast enough: no bound tuning or time limit needed for it. The buggy (92 fixed joints) is not yet measured.

With plates that only stand in (run 35) the stand's `main` takes the same: 112 s of processor time before, 110 s after, 136 plates. Its candidates and search were not timed apart.
