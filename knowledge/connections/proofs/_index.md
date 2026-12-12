---
type: project-node
summary: "Open before proving declared points — probes per kind, the lattice scans and their blind spots (45° faces, a cell's clicker tip, off-lattice bearing and motor heights, the wheel scanned near its axis), scale 0.5, three assemblies, the zero-difference ShapeCheck."
verified: 2026-12-12
---

# The proofs of the connection points (phase 7)

- Probes (test `Probes`): per kind, regions in the point's frame that must be empty or solid.
  `ProbesCanFailTest` shows each declared point rejected when moved 4 mm, turned, or given
  another kind.
- Lattice scans: the bars keep run 8's scan of the bounding-box faces (holes and dimples only, so a pocket or axle hole cut into a bar is invisible to it). The
  plates have `Probes.scanLattice`: every 4 mm lattice point inside the bounding box, all six
  directions, the seven core kinds (`Probes.CORE_KINDS`), so it sees the corner plates' inner faces; it runs on one plate
  per construction (nine), not all 28, to keep `verify` short. Neither sees a feature
  off the lattice or on a 45° face (braces, `PlateOfCorners`).
- Braces (`CrossBricks.crossBrickPart`, run 10): every feature is axis-aligned on the lattice; the
  two 45° faces carry none. The end-face holes run one bar width in and end inside the brace, so
  only their outer opening is declared (`outerEnd`); the hole probe needs room just beyond an
  opening, which a blind end lacks. The test writes the expected points from the grid (cells
  |a − b| ≤ w − 1 for holes, corners |a − b| ≤ w), not from the code. Its full-lattice scan
  leaves out the clicker tip: inside a cell, where three holes and the centre sphere meet, the tip
  probe fits where no tip is, so `scanLattice` with tips is only for parts without such cells
  (plates). Scans run on 2×1×1 and 2×2×2 (about 1.5 minutes for the latter).
- Bearing joint parts (run 11): fixed millimetres, so their faces and seats sit off the lattice
  in z (2.2, 3.6, 4.4; an axle's ends at 1.8 and its length). `Probes.scanPlanes` scans the lattice in x and y at each part's own
  feature heights, every kind, all six directions; a feature at another height is invisible to
  it. The test writes the expected points from the drawings, not the code. The ten bearing, axle-end, ring and axle-lock kinds'
  probes are run over a sample of the others (a bar, a square and a corner plate, a brace) and
  find nothing; scanning every plate and brace for all thirteen kinds took `verify` from about 7
  to 12 minutes. A test fails if a new kind joins neither list. Their probes reach 9.6 mm
  from the point, so the scan's cut-out cube grew from 19 to 20 mm. The axle-hole probe needs
  room past the opening out to its wall's radius, or a plane inside the hole passes for one.
  Not checked at scale 0.5: they take no scale.
- Wheel and tyre (run 16): `RIM` and `TYRE` probes are eight small cylinders round the axis between the
  spokes: groove (radius 89–91, ±3 mm) empty and rim solid inside and beside it; the tyre the complement.
  They reach about 97 mm, so scans check them on the whole part. `Probes.scanPlanesNearAxis` scans the 200 mm
  wheel only near its axis (16 mm for holes and dimples, 8 mm for rim and tyre), heights 0–24; on a bar and
  a plate the two kinds find nothing.
- Motor adapters, printer stand, name plates (run 17, `MotorAndBambuConnectionsTest`): the stand and two name plates
  get `scanLattice` (core and motor kinds); the motor parts, fixed millimetres off the lattice in z, get `scanPlanes`
  for every kind at their feature planes and every 4 mm. `CLICKER_TAIL` probe: tail core and round sides solid for
  3.4 mm, room beside its flats and round its sides, room past its end; `TAIL_SLOT`: slot empty to its round ends,
  wall beside its flats, floor below. Both kinds find nothing on a bar, a plate, a base clicker. The scans showed
  three false fits, fixed by making probes stricter (each with a `ProbesCanFailTest` case): `HOLE`'s room past the
  opening reaches 2 mm (the blind hole's closing cone), `CLICKER_TIP` wants room round the base's neck (the TT
  adapter's long tail behind a plane 1.2 mm under its tip), `AXLE_HOLE` wants room at 45°, radius 3.3 (the servo's
  5.8 mm spline hole).
- Motor bricks (run 18, `MotorBrickConnectionsTest`): points written from the grid (50 and 95), probed on the assembled
  brick, `scanLattice` without the clicker tip (as the braces). The assembly is checked against the print file: the same
  volume, the box its cells say, and an M3 bolt passing straight through each bolt hole (the only check that saw a servo
  lid 4 mm off along y). Scale 1 only. The servo's scan takes about 4 minutes, nearly all of it in the probes: cutting the
  part into slabs first saved little.
- Scale 0.5: every part's points halve and fit half-size probes, except `SimplePlates.generatePlate`,
  whose cells, offsets and thickness are literal millimetres (left out, stated in the test), and run 17's parts
  (the motor adapters fit bought motors; the stand's foot hole and the name plate's 48 mm are literal millimetres).
- `ThreeAssembliesTest` with `JointRule` (run 9; test code then, main code in `structure/` since phase 8): Tog's three assemblies come out
  rigid / the upper bar turns / rigid. To apply the two-part rule to a structure, parts that
  hold each other merge into rigid bodies and the rule is applied again between bodies. The turn
  plate comes out a free body (its only contact is the free round pocket; its flat face on the
  bar is not a declared point): physically a clamped spacer, which changes no answer.
- Not tested yet: the turn rule itself (it follows from which helper cuts the feature). The tip
  probe expects a clicker's own flange behind the tip plane and room round its neck just behind it;
  the motor adapters' tips fit it (run 17).
- `baseline/ShapeCheck`: every part (91 + 14 plate instances + the `SimplePlates` demo + 4
  extra bar shapes) saved before and after a step, compared by bytes, else by Manifold's
  symmetric-difference volume, zero tolerance. Run 8's bar and clicker step, run 9's plates, run 10's braces and
  run 11's bearing parts, run 16's wheel and tyre and run 17's motor adapters, stand and name plates, run 18's motor bricks: all 110 the same bytes; a 4 mm dimple shift fails it.
- Probe at resolution 32 (points do not depend on resolution; the test checks that): the 12
  catalogue bars at 128 took two minutes, at 32 about 30 s.
