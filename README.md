# SmartCubes

SmartCubes is a 3D-printable construction system: square bars 24 mm thick on a 16 mm grid, with holes along all three axes, joined by split snap pins ("clickers") and locked against turning by thin plates. It has bars of every length from 1 to 12, diagonal braces, plates, ball-bearing axles, bricks that hold a TT gear motor or an MG996R servo, and a 200 mm wheel with tyre. It is used for real builds, such as the printer stands of a makerlab. Every part is generated in Java with [JavaCSG](https://github.com/abstractica-org/JavaCSG); the ready-to-print STL files and Bambu Studio projects are in `SmartCubes/FinalParts/`.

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

Folders are under `SmartCubes/FinalParts/`. Which file to print, with sizes and the ready print projects: [docs/parts.md](docs/parts.md).

## Status

**Alive** — the parts in `SmartCubes/FinalParts/` are printed and used. Being brought up to date: one command (`Generate`) regenerates all 91 committed parts, and `mvn verify` checks 80 of them against their recorded measurements (the 11 name-plate texts need a Windows font; see [`SmartCubes/baseline/`](SmartCubes/baseline/README.md)). The two known bugs are fixed: the 8×1 plate is 8×1, and the 1-long axle can be made again. This README now shows every kind of part. Next: the STL files move out of git into a release archive. (2026-12-10)

## Documentation

- [Parts catalogue](docs/parts.md) — every part, its size, and which file to print
- [Knowledge tree](knowledge/)
- [Open decisions](decisions/)
- [Licence](LICENSE) — Apache 2.0; third-party notices in [NOTICE](NOTICE)
