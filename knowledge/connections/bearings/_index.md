---
type: project-node
summary: "Open before declaring or joining the bearing parts' points — the bearing, axle-end and housing-ring kinds and where their points sit (runs 11–13), and what the code says about the bearing joint and its housing (BBPlate, inserts, BBExtension, the 8 mm stack, the weak lock)."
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
- The bearing housing (run 13), all but the spacer:
  - `BBExtension` (old code, points by hand in `bbExtensionPart`): a 24 × 24 × 16 mm block, its
    16.2 mm bore open at the top down to a 1.4 mm floor with an 11 mm hole. A `BEARING_SEAT` on
    that floor (z = 1.4, facing +z, up the bore). Dimples: four in the bottom face, two in each
    side face at z = 4. Four balls on top (z = 16).
  - Rings A–D (`BBAxlesAndPlates.bbExtensionRing*Part`: 16.1 mm, 11 mm hole, 1.4 / 3 / 8 / 9.6
    mm): a new kind, `RING`, on each end face. A ring stacks with the bearing in the bore; its
    hole clears the axle. The bore's floor to its top is 14.6 mm: the 5 mm bearing plus ring D.
  - `BBSingleSupportPlate` (old, by hand): 40 × 24 × 4 mm, six balls on top, a cross pocket at
    (12, 12) opening down. Its four balls around the pocket match the housing's bottom dimples.
  - The tall rings' 11 mm hole fits the clicker hole's probe (which does not look for the click
    ridge); their scan leaves `HOLE` out.
  - The seat probe used to fit any plane inside the deep bore; a region now needs the ledge to
    reach in past radius 8.1 (the bore's wall).
- Not yet declared:
  - `AxleLock`: a 2 mm slice of an axle-1 profile, split into two prongs. What it joins is not
    clear from the code: a question to Tog.
  - `BBSpacer` (`bbThinSpacer`): a 10.4 mm washer, 1.4 mm thick, that grips the axle's flats.
    The axle-hole probe wants its wall 1 to 2 mm deep, and the spacer is only 1.4 mm thick. It
    needs a probe change, which must not weaken the probe.
  - Not known from the code: what goes into the housing's 11 mm bottom hole. A clicker's tip
    from the support plate's pocket could reach it, but this is not declared.

## Facts for the plates and bearings (session f31c9028, 2026-12-11, read from the code)

- Square plates (`squarePlate`, `simplePlate(…, false)`, `tile(false)`): cross pockets
  (`doubleClickerBaseCutout`, two 7 mm slots: QUARTER) on one face, balls (`ballAddonGrid`) on
  the other, which sit in the bar's dimples off the clicker axis and so hold the plate to the bar.
- `turnPlate`: a 24 mm round disc with a round pocket and **no balls** — nothing holds it to
  either part; it is a 4 mm spacer the same thickness as a square plate, so it swaps in.
- Corner plates (`insideCorner`, `outsideCorner`, from `tile(true)`): round pockets, but their
  balls sit in two bars, so they hold the joint rigid by position (Tog: plates around a joint
  stiffen and strengthen it).
- `BBPlate` is FunWithCubes' `getThrustBBPlate` carried forward (same seat: 16.1 mm cylinder,
  then a cone). Two of them hold a thrust bearing's two rings; the inserts (`bbPlate2Extension`:
  cross key 1.4 mm, 10.8 mm boss into the part's hole) make `BBPlateAxleFree` (9 mm hole) and
  `BBPlateAxleLock` (grips the axle's flats and keyway). `BBPlate2Kit.3mf` = 4 plates, 2 free,
  2 lock inserts. The recipe and the lock's weakness are in `PLAN.md`.
- Printer clearances (`clickTolerance`, the cutout adjustments) are added unscaled; shape
  dimensions and point positions go through `scale`. The `scale1/ballbearings` code is fixed
  millimetres (bought 16 mm bearing).
- A 3D page of the bars' and clickers' points and a clicker joined into a bar, built from the
  points alone: https://claude.ai/artifact/AUvJwhYUkjcJqKQzgREpuP (private to Tog; data from
  commit `91db323`, before the tip became FREE).
- The bearing joint fills the same 8 mm as two square plates: `BBPlate` 3.6 + the bearing's
  0.6 showing + `BBPlate` 3.6 = 7.8 mm by the code's numbers; Tog says it is designed for 8, and
  only calipers on a print can confirm the last 0.2 mm. It turns only with a real thrust bearing
  of two rings, one held by each plate.
- The lock insert is for a driven joint (a wheel, gear or motor on the axle); a plain bearing
  joint uses two free inserts. Tog: the lock "can't take a lot of turning force without
  deforming". Likely weak links by the code (unverified): the 1 mm keyway and the 1.4 mm cross
  key. A later design question, with a test print.
