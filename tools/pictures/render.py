#!/usr/bin/env python3
"""Render the README's part pictures from the parts' STLs.

Run from the repository root:  python3 tools/pictures/render.py [--from DIR] [--out DIR]

The STL files are no longer in git (PLAN.md, phase 5). By default the script
reads SmartCubes/build/parts/, which Generate makes (see
SmartCubes/baseline/README.md); --from SmartCubes/FinalParts reads the printed
files instead, once the asset of the GitHub release printed-baseline-2026-12 is
unzipped at the repository root. Either way it only reads there.

It takes the bounding boxes from SmartCubes/baseline/parts.tsv (the printed
files' numbers) and, for generated parts, from baseline/code-pins.tsv where a
part is pinned to today's code; lays each kind's parts out in a row; and has
OpenSCAD render one PNG per kind into docs/pictures/parts/ (or --out DIR).

OpenSCAD needs a display: the script starts its own Xvfb on :97 and stops it.
Set OPENSCAD to override the OpenSCAD binary.
"""
import argparse
import csv
import struct
import zlib
import os
import shutil
import subprocess
import sys
import tempfile
import time
from pathlib import Path

ROOT = Path(__file__).resolve().parents[2]
GENERATED = ROOT / "SmartCubes" / "build" / "parts"
TSV = ROOT / "SmartCubes" / "baseline" / "parts.tsv"
CODE_PINS = ROOT / "SmartCubes" / "baseline" / "code-pins.tsv"
OUT = ROOT / "docs" / "pictures" / "parts"
PARTS = GENERATED  # set from --from in main()
GAP = 20.0  # mm between parts in a row

# One picture per kind of part: (file name, [paths under build/parts/ or FinalParts/]).
KINDS = [
    ("bars", ["Cubes/Cube1x1x1.stl", "Cubes/Cube2x1x1.stl", "Cubes/Cube3x1x1.stl",
              "Cubes/Cube4x1x1.stl", "Cubes/Cube6x1x1.stl", "Cubes/Cube8x1x1.stl"]),
    ("cross-bricks", ["CrossBricks/CrossBrick2x1x1.stl", "CrossBricks/CrossBrick4x1x1.stl",
                      "CrossBricks/CrossBrick6x1x1.stl"]),
    ("clickers", ["Clickers/BaseClicker.stl", "Clickers/DoubleBaseClicker.stl",
                  "Clickers/DoubleBaseClicker3x3.stl"]),
    ("plates", ["Plates/SinglePlate.stl", "Plates/LongPlate2.stl", "Plates/LongPlate3_el.stl",
                "Plates/SquarePlate.stl", "Plates/InsideCornerPlate1x1.stl",
                "Plates/OutsideCornerPlate2x2.stl", "Plates/SideCornerPlate2x2.stl",
                "Plates/TurnPlate.stl"]),
    ("bearings-and-axles", ["BBAndAxles/BBPlate.stl", "BBAndAxles/BBSimplePlate.stl",
                            "BBAndAxles/BBExtension.stl", "BBAndAxles/BBSpacer.stl",
                            "BBAndAxles/AxleLock.stl", "BBAndAxles/Axle5.stl",
                            "BBAndAxles/Axle9.stl"]),
    ("motors", ["Motors/TTMotor/TTMotorBrick.stl", "Motors/TTMotor/TTMotorAxle2.stl",
                "Motors/MG996R/ServoBrick.stl", "Motors/MG996R/ServoMotorAdapter.stl",
                "Motors/MG996R/ServoMotorClicker.stl"]),
    ("wheel", ["Wheels/Wheel.stl", "Wheels/Tire.stl"]),
    ("name-plate", ["NamePlates/P1S_1/NamePlateP1S_1.stl"]),
    ("printer-stand-foot", ["BambuLab/PrinterStand.stl"]),
]


def openscad():
    env = os.environ.get("OPENSCAD")
    if env:
        return env
    local = Path.home() / ".local/opt/openscad/openscad"
    return str(local) if local.exists() else (shutil.which("openscad") or "openscad")


def read_boxes(tsv):
    with tsv.open() as f:
        return {r["path"]: [float(r[k]) for k in
                            ("min_x", "min_y", "min_z", "max_x", "max_y", "max_z")]
                for r in csv.DictReader(f, delimiter="\t")}


def boxes(generated):
    """parts.tsv's boxes; for generated parts, code-pins.tsv's where a part is pinned to the code."""
    box = read_boxes(TSV)
    if generated:
        box.update(read_boxes(CODE_PINS))
    return box


def scad_for(paths, box):
    """A row along x: each part's lower-left corner at the cursor, centred in y, on z=0."""
    lines, x = [], 0.0
    for p in paths:
        x0, y0, z0, x1, y1, z1 = box[p]
        dx, dy, dz = x - x0, -(y0 + y1) / 2, -z0
        lines.append(f'translate([{dx:.3f},{dy:.3f},{dz:.3f}]) import("{PARTS / p}");')
        x += (x1 - x0) + GAP
    return 'color("SteelBlue") {\n  ' + "\n  ".join(lines) + "\n}\n"


def read_png(path):
    """8-bit RGB or RGBA, non-interlaced (what OpenSCAD writes) -> (w, h, channels, rows)."""
    data = path.read_bytes()
    pos, idat, w = 8, b"", None
    while pos < len(data):
        n, kind = struct.unpack(">I4s", data[pos:pos + 8])
        body = data[pos + 8:pos + 8 + n]
        if kind == b"IHDR":
            w, h, depth, ctype, _, _, interlace = struct.unpack(">IIBBBBB", body)
            if depth != 8 or ctype not in (2, 6) or interlace:
                sys.exit(f"{path}: unexpected PNG format")
            ch = 3 if ctype == 2 else 4
        elif kind == b"IDAT":
            idat += body
        pos += 12 + n
    raw, stride, rows, prev = zlib.decompress(idat), w * ch, [], bytearray(w * ch)
    for y in range(h):
        f, line = raw[y * (stride + 1)], bytearray(raw[y * (stride + 1) + 1:(y + 1) * (stride + 1)])
        for i in range(stride):
            a = line[i - ch] if i >= ch else 0
            b, c = prev[i], prev[i - ch] if i >= ch else 0
            if f == 1: line[i] = (line[i] + a) & 255
            elif f == 2: line[i] = (line[i] + b) & 255
            elif f == 3: line[i] = (line[i] + (a + b) // 2) & 255
            elif f == 4:
                pa, pb, pc = abs(b - c), abs(a - c), abs(a + b - 2 * c)
                line[i] = (line[i] + (a if pa <= pb and pa <= pc else b if pb <= pc else c)) & 255
        rows.append(line)
        prev = line
    return w, h, ch, rows


def write_png(path, w, h, ch, rows):
    def chunk(kind, body):
        return struct.pack(">I", len(body)) + kind + body + struct.pack(">I", zlib.crc32(kind + body))
    raw = b"".join(b"\0" + bytes(r) for r in rows)
    path.write_bytes(b"\x89PNG\r\n\x1a\n"
                     + chunk(b"IHDR", struct.pack(">IIBBBBB", w, h, 8, 2 if ch == 3 else 6, 0, 0, 0))
                     + chunk(b"IDAT", zlib.compress(raw, 9)) + chunk(b"IEND", b""))


def crop(src, dst, margin=24, width=900):
    """Cut the picture down to the parts plus a margin, then shrink it to about `width` px."""
    w, h, ch, rows = read_png(src)
    bg = bytes(rows[0][:ch])
    ys = [y for y in range(h) if rows[y] != bg * w]
    if not ys:
        sys.exit(f"{src}: blank picture (did Xvfb start?)")
    xs = [x for x in range(w) if any(rows[y][x * ch:(x + 1) * ch] != bg for y in ys[::2])]
    x0, x1 = max(min(xs) - margin, 0), min(max(xs) + margin, w - 1)
    y0, y1 = max(min(ys) - margin, 0), min(max(ys) + margin, h - 1)
    step = max(1, round((x1 - x0 + 1) / width))
    out = [bytes(b for x in range(x0, x1 + 1, step) for b in rows[y][x * ch:(x + 1) * ch])
           for y in range(y0, y1 + 1, step)]
    write_png(dst, len(range(x0, x1 + 1, step)), len(out), ch, out)


def main():
    global PARTS
    ap = argparse.ArgumentParser(description="Render one PNG per kind of part.")
    ap.add_argument("--from", dest="src", type=Path, default=GENERATED,
                    help="folder of STLs, by path as in parts.tsv (default: SmartCubes/build/parts)")
    ap.add_argument("--out", type=Path, default=OUT, help="where the PNGs go (default: docs/pictures/parts)")
    args = ap.parse_args()
    PARTS, out = args.src.resolve(), args.out.resolve()
    box = boxes(PARTS == GENERATED.resolve())
    missing = [p for _, ps in KINDS for p in ps if p not in box or not (PARTS / p).exists()]
    if missing:
        hint = " (run Generate first: see SmartCubes/baseline/README.md)" if PARTS == GENERATED.resolve() else ""
        sys.exit(f"not in parts.tsv or not under {PARTS}: {missing}{hint}")
    out.mkdir(parents=True, exist_ok=True)
    xvfb = subprocess.Popen(["Xvfb", ":97", "-screen", "0", "1280x1024x24"],
                            stdout=subprocess.DEVNULL, stderr=subprocess.DEVNULL)
    try:
        time.sleep(1)
        env = dict(os.environ, DISPLAY=":97")
        with tempfile.TemporaryDirectory() as tmp:
            for name, paths in KINDS:
                scad = Path(tmp) / f"{name}.scad"
                scad.write_text(scad_for(paths, box))
                raw = Path(tmp) / f"{name}.png"
                png = out / f"{name}.png"
                subprocess.run([openscad(), "-o", str(raw), "--imgsize=2400,1600",
                                "--viewall", "--autocenter",
                                "--camera=0,0,0,60,0,15,0", "--projection=o", "--colorscheme=Tomorrow",
                                str(scad)], env=env, check=True,
                               stdout=subprocess.DEVNULL, stderr=subprocess.DEVNULL)
                crop(raw, png)
                print(png)
    finally:
        xvfb.terminate()
        xvfb.wait()


if __name__ == "__main__":
    main()
