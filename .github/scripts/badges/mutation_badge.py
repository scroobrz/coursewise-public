#!/usr/bin/env python3
"""Generate a shields-style SVG mutation testing badge from PIT's mutations.xml.

Usage: mutation_badge.py <mutations.xml> <out.svg> [score|strength]

score is detected / all mutants; strength is detected / mutants covered by a test.
"""
import sys
import xml.etree.ElementTree as ET

from coverage_badge import badge, colour


LABELS = {"score": "mutation score", "strength": "test strength"}


def mutation_percent(xml_path: str, metric: str) -> float:
    mutants = list(ET.parse(xml_path).getroot())
    if metric == "strength":
        mutants = [m for m in mutants if m.get("status") != "NO_COVERAGE"]
    # "detected" includes timeouts etc. as well as KILLED, matching PIT's own report.
    detected = sum(1 for m in mutants if m.get("detected") == "true")
    return 100 * detected / len(mutants) if mutants else 0.0


def main(xml_path: str, out_path: str, metric: str) -> None:
    pct = mutation_percent(xml_path, metric)
    with open(out_path, "w") as f:
        f.write(badge(LABELS[metric], f"{pct:.1f}%", colour(pct)))


if __name__ == "__main__":
    if len(sys.argv) not in (3, 4) or (len(sys.argv) == 4 and sys.argv[3] not in LABELS):
        sys.exit(__doc__)
    main(sys.argv[1], sys.argv[2], sys.argv[3] if len(sys.argv) == 4 else "score")
