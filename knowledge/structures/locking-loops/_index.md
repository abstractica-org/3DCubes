---
type: project-node
summary: "Open before changing TurningLoops, or when the structure check calls a turning joint locked and you doubt it — how the search works, its limits, and why its constants and the merging are as they are."
verified: 2026-12-12
---

# Loops of turning joints that lock (run 20)

Each two bodies in such a loop may turn by the joint rule, but the loop as a whole cannot. `TurningLoops` searches numerically for a position where the joint stands 0.001 rad off, either way, with every loop closed and no other body more than 2.5 rad off about its hinge.

- **Counting degrees of freedom or testing velocities is not enough on a grid**, where hinges often lie in one line: three in a line look loose to first order and are locked; a crank at its dead point looks locked and turns.
- **A joint found locked makes its two bodies one, and the rest is asked again**, each joint first in its smallest loop alone (what locks it there locks it). Without this a crank on a locked rocker looks loose, since the rocker need give only the square of what the crank turns.
- **Small step, wide room, starts near and far.** At a step of 0.01 rad a rocker 10 times its crank was called locked. Two dead points in a row, with bars of 1 to 6 cells, were called locked while the others had only 0.5 rad of room, and still with 1.5 rad while the search started no more than 0.3 rad away: up to 25 % of random cases with bars up to 11 cells. Starts up to 1.5 rad and room of 2.5 rad cured that.
- **How it was found:** four reviews, each with its own solver, rejected four versions on single cases; the author's hand-picked tests had passed every time. What settled it was a random family whose answer is known (two dead points in a row always move; with the rocker held, nothing does), counted for each choice of constants. It is now a test. Start there when changing a constant.

## Limits

- A search, not a proof. Parts are taken as exact: a locked loop of real joints can wobble in its play, and bodies bumping into each other while they move are not seen. "Can turn" may mean after another joint of the loop has swung a good way first.
- A joint that moves far slower than another in its loop can be called locked, and the answer spreads to its neighbours. One dead point: right up to a rocker 1000 times its crank. Two in a row: wrong in 3 of 12,000 random cases with bars up to 11 cells, none of 9,000 up to 8. Three in a row: often wrong, also with short bars (355 of 1300 up to 8 cells). Folded chains with several axes in one place: now and then (7 of 1757 random flat mechanisms had a wrong joint).
- Loops that lock only each other, none locked in itself, may look loose: seen in about 1 % of locked four-bars held by a stretched pair of bars (too short by 0.015 mm at 0.3 rad, so a real one turns in its play), in none of 12,000 mechanisms held by a loop locked in itself.
- Time: under a second for a braced lattice of 161 bars, about 10 s for a moving one of 112.
- **Untried idea, if the first limit ever bites:** turn the fast joint a lot instead of the slow one a little, and call every joint that moved in the position found turning.
