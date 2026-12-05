#!/usr/bin/env python3
import glob
import os
import sys
import xml.etree.ElementTree as ET

def main(directory: str):
    files = sorted(glob.glob(os.path.join(directory, "TEST-*.xml")))
    if not files:
        print("No Surefire reports produced.")
        return

    print("## Test results\n")
    print("| Class | Tests | Failures | Errors | Skipped | Time (s) |")
    print("|---|---|---|---|---|---|")
    total = [0, 0, 0, 0]
    seconds = 0.0
    for path in files:
        suite = ET.parse(path).getroot()
        name = suite.get("name", "").removeprefix("com.coursewise.")
        counts = [int(suite.get(k, 0)) for k in ("tests", "failures", "errors", "skipped")]
        time = float(suite.get("time", "0").replace(",", ""))
        print(f"| {name} | {' | '.join(map(str, counts))} | {time:.1f} |")
        total = [a + b for a, b in zip(total, counts)]
        seconds += time
    print(f"| **Total** | {' | '.join(f'**{n}**' for n in total)} | **{seconds:.1f}** |")

if __name__ == "__main__":
    if len(sys.argv) != 2:
        sys.exit("usage: test_summary.py <surefire-reports dir>")
    main(sys.argv[1])
