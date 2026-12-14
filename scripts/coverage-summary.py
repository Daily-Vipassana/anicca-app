"""Turns a Kover XML report into a short Markdown table for the GitHub job summary."""

import sys
import xml.etree.ElementTree as ET


def pct(node, kind):
    c = node.find(f"counter[@type='{kind}']")
    if c is None:
        return None
    missed, covered = int(c.get("missed")), int(c.get("covered"))
    total = missed + covered
    return 100.0 * covered / total if total else 100.0


def main(path):
    root = ET.parse(path).getroot()
    print("### Coverage (domain + data)\n")
    total = pct(root, "LINE")
    print(f"**Total line coverage: {total:.1f}%** (gate: 80%)\n" if total is not None else "No coverage data\n")
    print("| Package | Lines |\n|---|---|")
    for pkg in root.findall("package"):
        p = pct(pkg, "LINE")
        if p is not None:
            print(f"| `{pkg.get('name').replace('/', '.')}` | {p:.1f}% |")


if __name__ == "__main__":
    main(sys.argv[1])
