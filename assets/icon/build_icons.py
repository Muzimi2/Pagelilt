"""Compile PageLilt's SVG into Android launcher resources using rsvg-convert.

Usage: python3 assets/icon/build_icons.py
The SVG is the only artwork source. Android masks the adaptive layers itself.
"""
from pathlib import Path
import shutil
import subprocess
import tempfile
import xml.etree.ElementTree as ET

ICON_DIR = Path(__file__).resolve().parent
RES = ICON_DIR.parents[1] / "app/src/main/res"
SOURCE = ICON_DIR / "pagelilt.svg"
DENSITIES = {"mdpi": 1, "hdpi": 1.5, "xhdpi": 2, "xxhdpi": 3, "xxxhdpi": 4}
SVG = "http://www.w3.org/2000/svg"


def layer(source, name):
    element = source.find(f".//*[@id='{name}']")
    if element is None:
        raise ValueError(f"Missing SVG layer: {name}")
    svg = ET.Element(f"{{{SVG}}}svg", viewBox=source.attrib["viewBox"])
    svg.append(element)
    return svg


def legacy(source, rounded):
    """Use the standalone framing and mask the paper for older launchers."""
    svg = ET.Element(f"{{{SVG}}}svg", viewBox=source.attrib["viewBox"])
    paper = source.find(f"./{{{SVG}}}rect[@id='paper']")
    svg.append(ET.Element(paper.tag, {**paper.attrib, "rx": "54" if rounded else "24"}))
    svg.append(source.find(f"./{{{SVG}}}defs"))
    svg.append(source.find(f"./{{{SVG}}}use"))
    return svg


def main():
    renderer = shutil.which("rsvg-convert")
    if not renderer:
        raise SystemExit("Install rsvg-convert (Debian/Ubuntu: librsvg2-bin).")
    ET.register_namespace("", SVG)
    ET.register_namespace("xlink", "http://www.w3.org/1999/xlink")
    source = ET.parse(SOURCE).getroot()
    layers = {
        "ic_launcher_background": (layer(source, "paper"), 108),
        "ic_launcher_foreground": (layer(source, "mark"), 108),
        "ic_launcher": (legacy(source, False), 48),
        "ic_launcher_round": (legacy(source, True), 48),
    }

    def render(svg, out, size):
        out.parent.mkdir(parents=True, exist_ok=True)
        subprocess.run([renderer, "-w", str(size), "-h", str(size), "-o", out, svg],
                       check=True)

    for size in (512, 1024):
        render(SOURCE, ICON_DIR / f"pagelilt-{size}.png", size)
    with tempfile.TemporaryDirectory() as tmp:
        for name, (drawing, base) in layers.items():
            svg = Path(tmp) / f"{name}.svg"
            ET.ElementTree(drawing).write(svg, encoding="utf-8")
            for density, scale in DENSITIES.items():
                render(svg, RES / f"mipmap-{density}/{name}.png", int(base * scale))


if __name__ == "__main__":
    main()
