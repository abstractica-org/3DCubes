---
type: project-node
summary: "Open before declaring or joining the bearing housing's parts — BBExtension's seat, dimples and balls, the RING kind on rings A–D, the support plate, and why the rings' scan leaves out HOLE (run 13)."
verified: 2026-12-11
---

# The bearing housing (phase 7, run 13)

The housing's parts; the thin spacer (`BBSpacer`, run 14) is in the parent.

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
  ridge); their scan and the can-fail test's re-kinding leave `HOLE` out. A `HOLE` probe that
  checks the 4.5 mm click ridge would let them be scanned for every kind: a possible tightening.
- The seat probe used to fit any plane inside the deep bore; a region now needs the ledge to
  reach in past radius 8.1 (the bore's wall).
