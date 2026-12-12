---
type: project-node
summary: "Open before changing TurningLoops, or when the structure check calls a turning joint locked and you doubt it — how the search works, its limits, and why its constants and the merging are as they are."
verified: 2026-12-12
---

# Loops of turning joints that lock (run 20)

Each two bodies in such a loop may turn by the joint rule, but the loop as a whole cannot. `TurningLoops` searches numerically for a position where the joint stands 0.001 rad off, either way, with every loop closed and no other body more than 1.5 rad off about its hinge.

- **Counting degrees of freedom or testing velocities is not enough on a grid**, where hinges often lie in one line: three in a line look loose to first order and are locked; a crank at its dead point looks locked and turns.
- **A joint found locked makes its two bodies one, and the rest is asked again**, each joint first in its smallest loop alone (what locks it there locks it). Without this a crank on a locked rocker looks loose, since the rocker need give only the square of what the crank turns.
- **Small step, wide room.** At a step of 0.01 rad a rocker 10 times its crank was called locked; with only 0.5 rad of room for the others, so were two dead points in a row with bars of 1 to 3 cells. Three reviews found these one after the other, each with an independent solver; the author's own tests had passed every time.

## Limits

- A search, not a proof. Parts are taken as exact: a locked loop of real joints can wobble in its play, and bodies bumping into each other while they move are not seen.
- A joint that moves far slower than another in its loop is called locked, and the answer spreads to its neighbours. Right up to a rocker 500 times its crank, and for two dead points in a row with bars up to 11 cells (432 tried). Left: rare folded chains with several axes in one place.
- Loops that lock only each other, none locked in itself, may look loose (none found).
- Time: well under a second for a braced lattice of 161 bars, 10 to 20 s for a moving one of 112.
- **Untried idea, if the first limit ever bites:** turn the fast joint a lot instead of the slow one a little, and call every joint that moved in the position found turning.
