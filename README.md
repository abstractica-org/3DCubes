# SmartCubes

SmartCubes is a 3D-printable construction system: square bars 24 mm thick on a 16 mm grid, with holes along all three axes, joined by split snap pins ("clickers") and locked against turning by thin plates. It has bars of every length from 1 to 12, diagonal braces, plates, ball-bearing axles, bricks that hold a TT gear motor or an MG996R servo, and a 200 mm wheel with tyre. It is used for real builds, such as the printer stands of a makerlab. Every part is generated in Java with [JavaCSG](https://github.com/abstractica-org/JavaCSG); one command makes the ready-to-print STL files, and Bambu Studio projects are in `SmartCubes/FinalParts/`.

Three earlier tries at the idea (FunWithCubes) are kept only in history, at the git tag `funwithcubes-final`.

| | |
|---|---|
| <img src="docs/pictures/parts/bars.png" alt="Bars" width="360"> | **Bars**, 1 to 12 cells long — `Cubes/` |
| <img src="docs/pictures/parts/cross-bricks.png" alt="Diagonal braces" width="360"> | **Diagonal braces**, 2 to 12 — `CrossBricks/` |
| <img src="docs/pictures/parts/clickers.png" alt="Clickers" width="360"> | **Clickers**, the snap pins that join parts — `Clickers/` |
| <img src="docs/pictures/parts/plates.png" alt="Plates" width="360"> | **Plates** that stop joints turning, flat and cornered, and a turn plate that lets one turn — `Plates/` |
| <img src="docs/pictures/parts/bearings-and-axles.png" alt="Bearings and axles" width="360"> | **Ball-bearing plates and axles** — `BBAndAxles/` |
| <img src="docs/pictures/parts/motors.png" alt="Motors" width="360"> | **Motor bricks** for a TT gear motor and an MG996R servo — `Motors/` |
| <img src="docs/pictures/parts/wheel.png" alt="Wheel" width="360"> | **Wheel and tyre**, 200 mm — `Wheels/` |
| <img src="docs/pictures/parts/printer-stand-foot.png" alt="Printer stand foot" width="200"> | **Makerlab parts**: printer-stand foot, printer name plates — `BambuLab/`, `NamePlates/` |

Which file to print, with sizes and the ready print projects: [docs/parts.md](docs/parts.md). The exact printed STLs are in the release [printed-baseline-2026-12](https://github.com/abstractica-org/3DCubes/releases/tag/printed-baseline-2026-12). For a small download, clone with `git clone --filter=blob:none`.

## Status

**Alive** — the parts are printed and used. Being brought up to date: one command (`Generate`) makes all 91 parts with the Manifold backend, with no OpenSCAD to install, and `mvn verify` checks every one of them against recorded measurements (see [`SmartCubes/baseline/`](SmartCubes/baseline/README.md)). Bars, clickers, plates, diagonal braces, the bearing joint, the axles and the bearing housing declare where they connect; the spacer and the wheel are next, toward structures built from fixed and turning joints ([`PLAN.md`](PLAN.md)). (2026-12-11)

## Documentation

- [Parts catalogue](docs/parts.md) — every part, its size, and which file to print
- [Knowledge tree](knowledge/)
- [Open decisions](decisions/)
- [Licence](LICENSE) — Apache 2.0; third-party notices in [NOTICE](NOTICE)
