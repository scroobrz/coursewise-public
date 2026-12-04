#!/usr/bin/env python3
import os
import sys
import xml.etree.ElementTree as ET
from collections import defaultdict

def main(path: str):
    if not os.path.exists(path):
        print("No PIT report produced.")
        return

    # class -> [detected, total] and [detected, covered]; nested classes roll up into their outer class
    scores = defaultdict(lambda: [0, 0])
    strengths = defaultdict(lambda: [0, 0])
    for m in ET.parse(path).getroot():
        cls = m.findtext("mutatedClass", default="").split("$")[0].removeprefix("com.coursewise.")
        scores[cls][1] += 1
        if m.get("detected") == "true":
            scores[cls][0] += 1
        if m.get("status") != "NO_COVERAGE":
            strengths[cls][1] += 1
            if m.get("detected") == "true":
                strengths[cls][0] += 1

    def pct(part: int, whole: int):
        return f"{100 * part / whole:.0f}%" if whole else "n/a"

    print("## PIT mutation testing\n")
    print("| Class | Detected | Total | Mutation Score | Test Strength |")
    print("|---|---|---|---|---|")
    killed = total = detected = covered = 0
    for cls, (k, t) in sorted(scores.items()):
        d, c = strengths[cls]
        print(f"| {cls} | {k} | {t} | {pct(k, t)} | {pct(d, c)} |")
        killed, total = killed + k, total + t
        detected, covered = detected + d, covered + c
    if total:
        print(f"| **Total** | **{killed}** | **{total}** | **{pct(killed, total)}** | **{pct(detected, covered)}** |")


if __name__ == "__main__":
    if len(sys.argv) != 2:
        sys.exit(__doc__)
    main(sys.argv[1])
