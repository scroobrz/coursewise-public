#!/usr/bin/env python3
import os
import sys
import xml.etree.ElementTree as ET
from collections import defaultdict

def main(path: str):
    if not os.path.exists(path):
        print("No PIT report produced.")
        return

    # class -> [killed, total]; nested classes roll up into their outer class
    scores = defaultdict(lambda: [0, 0])
    for m in ET.parse(path).getroot():
        cls = m.findtext("mutatedClass", default="").split("$")[0].removeprefix("com.coursewise.")
        scores[cls][1] += 1
        if m.get("status") == "KILLED":
            scores[cls][0] += 1

    print("## PIT mutation testing\n")
    print("| Class | Killed | Total | Score |")
    print("|---|---|---|---|")
    killed = total = 0
    for cls, (k, t) in sorted(scores.items()):
        print(f"| {cls} | {k} | {t} | {100 * k / t:.0f}% |")
        killed, total = killed + k, total + t
    if total:
        print(f"| **Total** | **{killed}** | **{total}** | **{100 * killed / total:.0f}%** |")


if __name__ == "__main__":
    if len(sys.argv) != 2:
        sys.exit(__doc__)
    main(sys.argv[1])
