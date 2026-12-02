#!/usr/bin/env python3
"""Generate a shields-style SVG mutation-score badge from PIT's mutations.xml.

Usage: mutation_badge.py <mutations.xml> <out.svg>
"""
import sys
import xml.etree.ElementTree as ET

from coverage_badge import badge, colour


def main(xml_path: str, out_path: str) -> None:
    mutants = list(ET.parse(xml_path).getroot())
    killed = sum(1 for m in mutants if m.get("status") == "KILLED")
    pct = 100 * killed / len(mutants) if mutants else 0.0
    with open(out_path, "w") as f:
        f.write(badge("mutation score", f"{pct:.1f}%", colour(pct)))


if __name__ == "__main__":
    if len(sys.argv) != 3:
        sys.exit(__doc__)
    main(sys.argv[1], sys.argv[2])
