#!/usr/bin/env python3
"""Convert the design-system SVGs into Android vector drawables.

Usage: python3 design/tools/svg2vector.py
Reads design/system/assets/{icons,illustrations}/*.svg and writes
shared/src/commonMain/composeResources/drawable/{ic_,img_}<name>.xml, for the screens of both phones.
A picture that also has a copy in app/src/main/res/drawable/ (the widget, notifications) is rewritten there too.

Handles what our SVGs use: path, circle, rect, g with translate/scale.
`currentColor` becomes black so Compose can tint the icon.
<text> is skipped (the streak number is drawn by the app on top of the flame).
"""

import re
import sys
import xml.etree.ElementTree as ET
from pathlib import Path

ROOT = Path(__file__).resolve().parents[2]
SRC = ROOT / "design/system/assets"
OUT = ROOT / "shared/src/commonMain/composeResources/drawable"
ANDROID_OUT = ROOT / "app/src/main/res/drawable"
NS = "{http://www.w3.org/2000/svg}"
INHERITED = ("fill", "fill-rule", "stroke", "stroke-width", "stroke-linecap", "stroke-linejoin")


def color(value):
    if value is None:
        return None
    if value == "none":
        return "none"
    if value == "currentColor":
        return "#FF000000"
    return value


def num(v):
    f = float(v)
    return str(int(f)) if f.is_integer() else f"{f:g}"


def circle_path(cx, cy, r):
    cx, cy, r = float(cx), float(cy), float(r)
    return (
        f"M{num(cx - r)},{num(cy)}"
        f"a{num(r)},{num(r)} 0 1,0 {num(2 * r)},0"
        f"a{num(r)},{num(r)} 0 1,0 {num(-2 * r)},0Z"
    )


def rect_path(e):
    x, y = float(e.get("x", 0)), float(e.get("y", 0))
    w, h = float(e.get("width")), float(e.get("height"))
    return f"M{num(x)},{num(y)}h{num(w)}v{num(h)}h{num(-w)}Z"


def path_xml(d, style, indent):
    fill = color(style.get("fill", "#000000"))
    stroke = color(style.get("stroke"))
    attrs = [f'android:pathData="{d}"']
    if fill and fill != "none":
        attrs.append(f'android:fillColor="{fill}"')
        if style.get("fill-rule") == "evenodd":
            attrs.append('android:fillType="evenOdd"')
    if stroke and stroke != "none":
        attrs.append(f'android:strokeColor="{stroke}"')
        attrs.append(f'android:strokeWidth="{style.get("stroke-width", "1")}"')
        if "stroke-linecap" in style:
            attrs.append(f'android:strokeLineCap="{style["stroke-linecap"]}"')
        if "stroke-linejoin" in style:
            attrs.append(f'android:strokeLineJoin="{style["stroke-linejoin"]}"')
    pad = " " * indent
    return f"{pad}<path\n" + "\n".join(f"{pad}    {a}" for a in attrs) + "/>\n"


def walk(node, style, indent):
    out = ""
    for e in node:
        tag = e.tag.replace(NS, "")
        s = dict(style)
        for k in INHERITED:
            if e.get(k) is not None:
                s[k] = e.get(k)
        if tag == "path":
            out += path_xml(e.get("d"), s, indent)
        elif tag == "circle":
            out += path_xml(circle_path(e.get("cx"), e.get("cy"), e.get("r")), s, indent)
        elif tag == "rect":
            out += path_xml(rect_path(e), s, indent)
        elif tag == "g":
            pad = " " * indent
            attrs = []
            t = e.get("transform", "")
            m = re.search(r"translate\(\s*([-\d.]+)[ ,]+([-\d.]+)\s*\)", t)
            if m:
                attrs += [f'android:translateX="{m.group(1)}"', f'android:translateY="{m.group(2)}"']
            m = re.search(r"scale\(\s*([-\d.]+)\s*\)", t)
            if m:
                attrs += [f'android:scaleX="{m.group(1)}"', f'android:scaleY="{m.group(1)}"']
            out += f"{pad}<group {' '.join(attrs)}>\n" + walk(e, s, indent + 4) + f"{pad}</group>\n"
        # title, text: skipped on purpose
    return out


def convert(svg: Path, name: str):
    root = ET.parse(svg).getroot()
    vb = root.get("viewBox").split()
    style = {k: root.get(k) for k in INHERITED if root.get(k) is not None}
    body = walk(root, style, 4)
    # Lint wants vector sizes of at most 200 dp. Big pictures are stretched by the screen anyway,
    # so shrink the intrinsic size and keep the shape.
    w, h = float(root.get("width")), float(root.get("height"))
    shrink = max(w, h) / 200 if max(w, h) > 200 else 1
    w, h = w / shrink, h / shrink
    xml = (
        '<?xml version="1.0" encoding="utf-8"?>\n'
        f"<!-- Generated from design/system/assets by design/tools/svg2vector.py. Do not edit. -->\n"
        '<vector xmlns:android="http://schemas.android.com/apk/res/android"\n'
        f'    android:width="{num(round(w, 1))}dp"\n'
        f'    android:height="{num(round(h, 1))}dp"\n'
        f'    android:viewportWidth="{vb[2]}"\n'
        f'    android:viewportHeight="{vb[3]}"'
        # Arrows that point the reading direction flip for right-to-left languages.
        + ('\n    android:autoMirrored="true"' if name in {"ic_back", "ic_chevron_right"} else "")
        + ">\n"
        f"{body}</vector>\n"
    )
    write(f"{name}.xml", xml)
    # The dark theme gets a copy with the dark grey lifted, so it still shows on the dark background.
    if "#43423F" in xml:
        write(f"{name}_night.xml", xml.replace("#43423F", "#5A5954"))


def write(file_name, xml):
    (OUT / file_name).write_text(xml)
    if (ANDROID_OUT / file_name).exists():
        (ANDROID_OUT / file_name).write_text(xml)


def main():
    OUT.mkdir(parents=True, exist_ok=True)
    for folder, prefix in (("icons", "ic_"), ("illustrations", "img_")):
        for svg in sorted((SRC / folder).glob("*.svg")):
            convert(svg, prefix + svg.stem.replace("-", "_"))
    return 0


if __name__ == "__main__":
    sys.exit(main())
