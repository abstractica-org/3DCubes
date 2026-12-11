---
type: project-node
summary: "Open before joining plates or the bearing joint — what holds each plate to a bar, BBPlate and its inserts, the 8 mm stack (7.8 by the code), the weak lock insert, and which sizes go through scale."
verified: 2026-12-11
---

# Facts for the plates and the bearing joint

Read from the code in session f31c9028, 2026-12-11.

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
