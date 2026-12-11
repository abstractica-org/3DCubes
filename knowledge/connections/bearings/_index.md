---
type: project-node
summary: "Open before declaring or joining the bearing parts' points — the bearing and axle-end kinds and where their points sit (runs 11–12), and the axle lock (run 15). Two children — housing, joint (the plates' and the joint's facts)."
verified: 2026-12-11
---

# The bearing joint (phase 7)

## Its points (run 11)

- Six kinds, fixed millimetres (the bought 16 mm thrust bearing, the 8 mm axle):
  `BEARING_SEAT` (point on the seat's floor, z = 2.2, where the ring touches — not at the
  opening), `BEARING` (each end face of the bearing; `BBDummy` stands in for it),
  `INSERT_POCKET` (BBPlate's cross, QUARTER) and the insert's `INSERT_KEY` (QUARTER) and
  `INSERT_BOSS` (into a bar's `HOLE`), both at z = 1.4, the plate-face plane, and `AXLE_HOLE`
  (each opening; FREE in the free insert and the bearing, FIXED in the slitted lock — its ridge
  is on one side — HALF in the old flats-only lock).
- The bearing plates' balls sit 0.2 mm low (centre z = 3.4, face 3.6). Their `BALL` point is
  on the face, so a ball joined to a dimple puts the plate against the bar, not into it.
- `BBDummy` and the old lock insert (`BBPlateAxelLock.stl`) come from `BBAxlesAndPlatesOld`,
  kept as it is: their points are written by hand beside it (`bbDummyPart`,
  `bbPlate2AxleLockPart`).
- The axles (run 12): two kinds, `AXLE_HEAD` (on the axis where the head flange meets the
  shaft, z = 1.8) and `AXLE_SNAP` (the lip's shoulder), each facing along the shaft. An axle is
  made standing along +z, head down; its print turn (`rotate3DX(90)`) lays it along -y.
  - The top shoulder is at 8n - 1 for `BBAxlesAndPlates.axlePart(n, …)` and at 8n + 15 for the
    older `BBAxlesAndPlatesOld.axlePart(n)` (Axle1, 6, 7, 8, 11), which counted length differently:
    the head-to-shoulder distance is 8n - 2.8 and 8n + 13.2.
  - `SlittedAxle9` (double slit) has a snap end at both ends, no head.
  - Turn is the shaft's: FIXED with the long slit (the newer axles), HALF without (the older).
- The bearing housing (run 13): `housing/`.
- The thin spacer (run 14): `BBSpacer` (`bbThinSpacer`, old code, points by hand in
  `bbThinSpacerPart`), a 10.4 mm washer (the printed file: 10 mm, pinned to the code) 1.4 mm thick whose hole grips the axle's flats: an
  `AXLE_HOLE` at each face, HALF. To fit it, the `AXLE_HOLE` probe's wall band moved from 1–2 mm
  in to 1–1.3 mm in: it cannot start nearer the face, because the inserts' coned top thins the
  wall to nothing at the opening. Every scan finds what it found before, and
  `ProbesCanFailTest` shows a washer with a hole too wide (11 or 9.6 mm) or too thin (0.9 mm) is
  still rejected. The 8 mm `bbUnitSpacer` is not a printed part.
- The axle lock (run 15, Tog's ruling 2026-12-11): `AxleLock` (`axleLockPart`) slides into the
  slit at an axle's snap end once that end is through a hole, so the end cannot squeeze; its
  barbs catch the hole's inner edge. It is 2 mm thin, the slit 2.4 mm, so nothing but the barbs
  sets how deep it goes. One point, a new kind `AXLE_LOCK`: the barbs' shoulder (z = 7, facing
  the head, -z), HALF (flat, it fits the slit either way round). Its barbs stand 4.65 mm out
  across the slit's plane, where the axle's flats (3.5 mm) leave its own lip nothing to catch with.
- Not known from the code: what goes into the housing's 11 mm bottom hole. A clicker's tip
  from the support plate's pocket could reach it, but this is not declared.
- Facts for the plates, the bearing joint's 8 mm stack and the weak lock insert: `joint/`.
