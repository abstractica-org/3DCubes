#!/usr/bin/env python3
"""Draw parts with their declared connection points (phase 7).

Run from the repository root, after ShowPoints has written SmartCubes/build/points/:

  (cd SmartCubes && mvn -q -o compile org.codehaus.mojo:exec-maven-plugin:3.5.0:java \\
      -Dexec.mainClass=org.abstractica.smartcubes.base.connection.ShowPoints)
  python3 tools/pictures/points.py [--out DIR]

Each point is an arrow starting at the point and pointing the way it faces:
blue = hole opening, orange = dimple, green = clicker tip, magenta = clicker base;
every other kind has its own colour in COLOURS.
The part is drawn see-through. One PNG per part into docs/pictures/phase-7/ (or --out).
Uses OpenSCAD and its own Xvfb on :97, like render.py.
"""
import argparse
import csv
import os
import subprocess
import sys
import tempfile
import time
from pathlib import Path

sys.path.insert(0, str(Path(__file__).resolve().parent))
from render import openscad, crop  # noqa: E402

ROOT = Path(__file__).resolve().parents[2]
POINTS = ROOT / "SmartCubes" / "build" / "points"
OUT = ROOT / "docs" / "pictures" / "phase-7"
COLOURS = {
    # core kinds
    "HOLE": "#1f6fd1", "DIMPLE": "#f08c00", "CLICKER_TIP": "#2f9e44", "CLICKER_BASE": "#c2255c",
    "CROSS_POCKET": "#7048e8", "ROUND_POCKET": "#15aabf", "BALL": "#e8590c",
    # bearing kinds
    "BEARING_SEAT": "#5c940d", "BEARING": "#364fc7", "INSERT_POCKET": "#a61e4d", "INSERT_KEY": "#d6336c",
    "INSERT_BOSS": "#0b7285", "AXLE_HOLE": "#862e9c", "AXLE_HEAD": "#e67700", "AXLE_SNAP": "#2b8a3e",
    "RING": "#495057", "AXLE_LOCK": "#c92a2a",
    # wheel and motor kinds
    "RIM": "#1971c2", "TYRE": "#212529", "CLICKER_TAIL": "#66a80f", "TAIL_SLOT": "#9c36b5",
}
# rotation that turns +z into each direction
TURN = {"Z_PLUS": "[0,0,0]", "Z_MINUS": "[180,0,0]", "X_PLUS": "[0,90,0]", "X_MINUS": "[0,-90,0]",
        "Y_PLUS": "[-90,0,0]", "Y_MINUS": "[90,0,0]"}


def scad_for(stl, tsv):
    lines = [f'color("#9aa0a6", 0.35) import("{stl}");']
    with open(tsv) as f:
        for row in csv.DictReader(f, delimiter="\t"):
            if row["kind"] not in COLOURS:
                sys.exit(f"{tsv}: no colour for kind {row['kind']}: add it to COLOURS in points.py")
            c = COLOURS[row["kind"]]
            lines.append(
                f'color("{c}") translate([{row["x"]},{row["y"]},{row["z"]}]) rotate({TURN[row["direction"]]}) '
                '{ cylinder(r=0.6, h=4.5, $fn=12); translate([0,0,4.5]) cylinder(r1=1.6, r2=0, h=3, $fn=16); '
                'sphere(r=1.1, $fn=12); }')
    return "\n".join(lines) + "\n"


def main():
    ap = argparse.ArgumentParser(description="Draw parts with their connection points.")
    ap.add_argument("--out", type=Path, default=OUT)
    args = ap.parse_args()
    stls = sorted(POINTS.glob("*.stl"))
    if not stls:
        sys.exit(f"no STL under {POINTS}: run ShowPoints first (see the docstring)")
    args.out.mkdir(parents=True, exist_ok=True)
    xvfb = subprocess.Popen(["Xvfb", ":97", "-screen", "0", "1280x1024x24"],
                            stdout=subprocess.DEVNULL, stderr=subprocess.DEVNULL)
    try:
        time.sleep(1)
        env = dict(os.environ, DISPLAY=":97")
        with tempfile.TemporaryDirectory() as tmp:
            for stl in stls:
                scad = Path(tmp) / (stl.stem + ".scad")
                scad.write_text(scad_for(stl, stl.with_suffix(".tsv")))
                raw = Path(tmp) / (stl.stem + ".png")
                png = args.out / (stl.stem + ".png")
                subprocess.run([openscad(), "-o", str(raw), "--imgsize=2400,1600", "--viewall", "--autocenter",
                                "--camera=0,0,0,60,0,35,0", "--projection=o", "--colorscheme=Tomorrow",
                                str(scad)], env=env, check=True,
                               stdout=subprocess.DEVNULL, stderr=subprocess.DEVNULL)
                crop(raw, png)
                print(png)
    finally:
        xvfb.terminate()
        xvfb.wait()


if __name__ == "__main__":
    main()
