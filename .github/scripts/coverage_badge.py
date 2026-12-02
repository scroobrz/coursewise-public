#!/usr/bin/env python3
"""Generate a shields-style SVG coverage badge from a JaCoCo jacoco.csv.

Usage: coverage_badge.py <jacoco.csv> <out.svg> [instruction|method|branch]
"""
import csv
import sys
from xml.sax.saxutils import escape

COUNTERS = {"instruction": "INSTRUCTION", "method": "METHOD", "branch": "BRANCH"}


def coverage_percent(path: str, counter: str) -> float:
    missed = covered = 0
    with open(path, newline="") as f:
        for row in csv.DictReader(f):
            missed += int(row[f"{counter}_MISSED"])
            covered += int(row[f"{counter}_COVERED"])
    return 100 * covered / (missed + covered) if missed + covered else 0.0


def colour(pct: float) -> str:
    if pct >= 90:
        return "#4c1"
    if pct >= 80:
        return "#97ca00"
    if pct >= 70:
        return "#dfb317"
    if pct >= 50:
        return "#fe7d37"
    return "#e05d44"


def badge(label: str, value: str, colour_hex: str) -> str:
    # Approximate text widths (Verdana 11px ~ 6.5px/char) plus padding.
    lw = int(len(label) * 6.5) + 12
    vw = int(len(value) * 6.5) + 12
    w = lw + vw
    label, value = escape(label), escape(value)
    return f"""<svg xmlns="http://www.w3.org/2000/svg" width="{w}" height="20" role="img" aria-label="{label}: {value}">
  <title>{label}: {value}</title>
  <clipPath id="r"><rect width="{w}" height="20" rx="3" fill="#fff"/></clipPath>
  <g clip-path="url(#r)">
    <rect width="{lw}" height="20" fill="#555"/>
    <rect x="{lw}" width="{vw}" height="20" fill="{colour_hex}"/>
  </g>
  <g fill="#fff" text-anchor="middle" font-family="Verdana,Geneva,DejaVu Sans,sans-serif" font-size="11">
    <text x="{lw / 2}" y="14">{label}</text>
    <text x="{lw + vw / 2}" y="14">{value}</text>
  </g>
</svg>
"""


def main(csv_path: str, out_path: str, metric: str) -> None:
    pct = coverage_percent(csv_path, COUNTERS[metric])
    label = "coverage" if metric == "instruction" else f"{metric} coverage"
    with open(out_path, "w") as f:
        f.write(badge(label, f"{pct:.1f}%", colour(pct)))


if __name__ == "__main__":
    if len(sys.argv) not in (3, 4) or (len(sys.argv) == 4 and sys.argv[3] not in COUNTERS):
        sys.exit(__doc__)
    main(sys.argv[1], sys.argv[2], sys.argv[3] if len(sys.argv) == 4 else "instruction")
