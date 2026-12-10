# SmartCubes

SmartCubes is a 3D-printable construction system: square bars 24 mm thick on a 16 mm grid, with holes along all three axes, joined by split snap pins ("clickers") and locked against turning by thin plates. It has bars of every length from 1 to 12, diagonal braces, plates, ball-bearing axles, bricks that hold a TT gear motor or an MG996R servo, and a 200 mm wheel with tyre. It is used for real builds, such as the printer stands of a makerlab. Every part is generated in Java with [JavaCSG](https://github.com/abstractica-org/JavaCSG); the ready-to-print STL files and Bambu Studio projects are in `SmartCubes/FinalParts/`.

Three earlier tries at the idea (FunWithCubes) are kept only in history, at the git tag `funwithcubes-final`.

## Status

**Alive** — the parts in `SmartCubes/FinalParts/` are printed and used. Being brought up to date: one command (`Generate`) now regenerates all 91 committed parts and compares each with its printed file — 75 match, and the 16 that differ are explained in [`SmartCubes/baseline/`](SmartCubes/baseline/README.md). Next: tests that pin each part's measurements, and fixes for the known bugs (an 8×1 plate that comes out 2×1, and `axle(1)`, which throws). (2026-12-10)

## Documentation

- [Knowledge tree](knowledge/)
- [Open decisions](decisions/)
- [Licence](LICENSE) — Apache 2.0; third-party notices in [NOTICE](NOTICE)
