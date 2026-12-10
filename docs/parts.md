# SmartCubes parts — which file to print

Every committed part, by kind. Files are under `SmartCubes/FinalParts/`; sizes
are the bounding box of the committed STL in millimetres (x × y × z, from
`SmartCubes/baseline/parts.tsv`). A `.3mf` file is a ready Bambu Studio print
project: the number in front of its name is how many parts it prints at once.

The pictures are rendered from the committed STLs by
`python3 tools/pictures/render.py` (run from the repository root; it needs
OpenSCAD and `Xvfb`). Each picture is zoomed to fit, so sizes are not
comparable between pictures.

## The grid

Bars are 24 × 24 mm in cross-section on a 16 mm grid: an n-long bar is
16·n + 8 mm long. Every grid cell has an 11 mm hole along all three axes,
and 4 mm dimples sit at the grid corners. Parts are joined by clickers
(split snap pins pushed into the holes); plates have balls that seat in the
dimples, so joined parts cannot turn.

## Bars — `Cubes/`

![Bars of length 1, 2, 3, 4, 6 and 8](pictures/parts/bars.png)

The basic building block. `CubeNx1x1.stl` for N = 1 to 12 (24 mm to 200 mm
long). Print projects: `35xCube2x1x1`, `24xCube4x1x1`, `26xCube4x1x1`,
`16xCube5x1x1`, `18xCube6x1x1`, `17xCube7x1x1`, `13xCube8x1x1`,
`12xCube9x1x1`, `10xCube10x1x1`, `11xCube11x1x1`, `8xCube12x1x1`.

## Diagonal braces — `CrossBricks/`

![Diagonal braces of length 2, 4 and 6](pictures/parts/cross-bricks.png)

A bar at 45° whose holes stay on the grid, for bracing a frame.
`CrossBrickNx1x1.stl` for N = 2 to 12 (40 × 40 mm to 200 × 200 mm across).
Print project: `6xCrossBrick10x1x1`.

## Clickers — `Clickers/`

![BaseClicker, DoubleBaseClicker, DoubleBaseClicker3x3](pictures/parts/clickers.png)

The split snap pins that join parts.

| File | Size | What |
|---|---|---|
| `BaseClicker.stl` | 12.8 × 11.0 × 7.0 | pin with a flat base, for one hole (print project `BaseClicker.3mf`) |
| `DoubleBaseClicker.stl` | 12.8 × 22.0 × 7.0 | pin with two ends, joins two parts face to face |
| `DoubleBaseClicker3x3.stl` | 12.8 × 54.0 × 7.0 | a longer double pin (`doubleBaseClicker(3, 3)`) |

## Plates — `Plates/`

![SinglePlate, LongPlate2, LongPlate3_el, SquarePlate, InsideCornerPlate1x1, OutsideCornerPlate2x2, SideCornerPlate2x2, TurnPlate](pictures/parts/plates.png)

4 mm plates with balls on top that lock joined parts against turning.

| File | Size | What |
|---|---|---|
| `SinglePlate.stl` | 24 × 24 × 6 | one hole (print project `81xSinglePlate`) |
| `LongPlate2.stl` | 56 × 24 × 6 | long plate with two holes (`36xLongPlate2`) |
| `LongPlate2_el.stl`, `LongPlate3_el.stl`, `LongPlate4_el.stl` | 64 / 96 / 128 × 24 × 6 | long plates with two, three and four holes, with extra length (`27xLongPlate2_el`) |
| `SquarePlate.stl` | 56 × 56 × 6 | square plate with four holes (`16xSquarePlate`) |
| `SideCornerPlate2x2.stl` | 60 × 60 × 6 | L-shaped flat corner (`16xSideCorner2x2`) |
| `InsideCornerPlate1x1.stl` | 38 × 38 × 24 | bent bracket for an inside corner (`40xInsideCornerPlate1x1`) |
| `OutsideCornerPlate2x2.stl` | 64 × 64 × 24 | bent bracket for an outside corner |
| `PlateOfCorners.stl` | 216 × 216 × 24 | 16 inside and 16 outside corners on one print bed |
| `TurnPlate.stl` | 24 × 24 × 4 | round disc that lets a joint turn |

## Ball bearings and axles — `BBAndAxles/`

![BBPlate, BBSimplePlate, BBExtension, BBSpacer, AxleLock, Axle5, Axle9](pictures/parts/bearings-and-axles.png)

8 mm axles turning in 16 mm ball bearings (8 mm bore).

| File | Size | What |
|---|---|---|
| `Axle1.stl` … `Axle13.stl` (1, 5, 6, 7, 8, 9, 11, 13) | 9–10 × 25–106 × 7 | slotted 8 mm axles (print project `43xAxle13`) |
| `SlittedAxle9.stl` | 9.3 × 73.6 × 7 | axle 9 with an extra slit |
| `AxleLock.stl` | 10.1 × 9.2 × 2 | axle lock: a thin slotted slice of the axle's profile |
| `BBPlate.stl`, `BBSimplePlate.stl` | 24 × 24 × 5.4 | one-cell plate with a bearing seat |
| `BBPlateAxelLock.stl`, `SlittedBBPlateAxelLock.stl`, `BBPlateAxelFree.stl` | 20 × 20 × 4.3–4.4 | small bearing plates that lock the axle or let it turn (kit `BBPlate2Kit.3mf`) |
| `BBSingleSupportPlate.stl` | 40 × 24 × 6 | support plate for a bearing extension |
| `BBExtension.stl` | 24 × 24 × 18 | block that holds a bearing away from the frame |
| `BBExtensionRingA.stl` … `D.stl` | 16.1 across, 1.4 / 3 / 8 / 9.6 high | spacer rings for the extension |
| `BBSpacer.stl` | 10 × 10 × 1.4 | thin spacer ring on the axle |
| `BBDummy.stl` | 16 × 16 × 5 | a printed stand-in for a bearing |

## Motors — `Motors/`

![TTMotorBrick, TTMotorAxle2, ServoBrick, ServoMotorAdapter, ServoMotorClicker](pictures/parts/motors.png)

| File | Size | What |
|---|---|---|
| `TTMotor/TTMotorBrick.stl` | 136 × 64 × 24 | 8-long brick that houses a yellow TT gear motor, with bolt-and-nut cutouts |
| `TTMotor/TTMotorAxle2.stl` | 12.8 × 32.2 × 7 | clicker that fits the TT motor's D-shaft |
| `MG996R/ServoBrick.stl` | 88 × 144 × 56 | brick that houses an MG996R servo, with a ball bearing opposite the horn; the file holds its separate pieces laid out for printing |
| `MG996R/ServoMotorAdapter.stl` | 15 × 15 × 9.6 | fits the servo's output shaft in place of the horn, with a seat for a clicker |
| `MG996R/ServoMotorClicker.stl` | 12.8 × 15 × 7 | clicker for the servo adapter |
| `MG996R/ServoBallBearingClicker.stl` | 12.8 × 28 × 7 | clicker for the bearing side of the servo brick |

## Wheel — `Wheels/`

![Wheel and tyre](pictures/parts/wheel.png)

`Wheel.stl` (184 mm, 8 spokes, a brick hole at the hub) and `Tire.stl`
(200 mm, with a ridge inside that seats in the groove of the wheel's rim).

## Makerlab parts — `BambuLab/`, `NamePlates/`

![Printer stand foot](pictures/parts/printer-stand-foot.png)

`BambuLab/PrinterStand.stl` (56 × 56 × 16): a foot block for a Bambu P1S
printer stand, with click holes from below and a recess on top for one
printer foot.

![Name plate for printer P1S 1, without its text](pictures/parts/name-plate.png)

`NamePlates/P1S_n/` (n = 1 to 11): a 128 × 24 mm plate with two click holes,
`NamePlateP1S_n.stl`, and its text "P1S n", `TextP1S_n.stl`, a separate body
to print in a second colour.
