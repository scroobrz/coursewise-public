#!/usr/bin/env python3
import csv
import os
import sys
from collections import defaultdict

def percentage(missed: int, covered: int):
    total = missed + covered
    return f"{100 * covered / total:.1f}%" if total else "n/a"

def main(path: str):
    if not os.path.exists(path):
        print("No JaCoCo report produced.")
        return

    # package -> [instr missed, instr covered, branch missed, branch covered]
    totals = defaultdict(lambda: [0, 0, 0, 0])
    with open(path, newline="") as f:
        for row in csv.DictReader(f):
            v = totals[row["PACKAGE"]]
            v[0] += int(row["INSTRUCTION_MISSED"])
            v[1] += int(row["INSTRUCTION_COVERED"])
            v[2] += int(row["BRANCH_MISSED"])
            v[3] += int(row["BRANCH_COVERED"])

    print("## JaCoCo coverage\n")
    print("| Package | Instruction | Branch |")
    print("|---|---|---|")
    overall = [0, 0, 0, 0]
    for package, v in sorted(totals.items()):
        print(f"| {package} | {percentage(v[0], v[1])} | {percentage(v[2], v[3])} |")
        overall = [a + b for a, b in zip(overall, v)]
    print(f"| **Total** | **{percentage(overall[0], overall[1])}** | **{percentage(overall[2], overall[3])}** |")


if __name__ == "__main__":
    if len(sys.argv) != 2:
        sys.exit(__doc__)
    main(sys.argv[1])
