#!/usr/bin/env python3
"""Frozen literal recount for the B8 token migration (master-fix-plan 8.0).

Usage:
    python3 tools/audit/recount_literals.py [--root PATH] [--json]

    --root PATH   Repository root to scan. Default: the repo root implied by
                  this script's location (tools/audit/../../).
    --json        Print one JSON object instead of the human table.

Frozen counting method (do not change between phases; change only with a
written note in the batch report, and recount the baseline when you do):

    layout_dp_sp_literals  Occurrences of -?<number>(dp|sp) in
                           app/src/main/res/layout/**/*.xml, comments included.
    layout_dimen_refs      Occurrences of the literal text "@dimen/" in the
                           same layout files.
    java_hex_string_literals
                           Occurrences of "#RRGGBB" / "#AARRGGBB" inside a
                           double-quoted Java string, in
                           app/src/main/java/**/*.java.
    java_0x_literals       Occurrences of 0x<hex> tokens (word-boundary
                           match) in the same Java files, colour ints and
                           bit masks alike.
    java_0x_color_literals Subset of the above: 0xFFxxxxxx literals (opaque
                           ARGB colour ints), tracked separately because the
                           8.2 Java-palette pass moves this number, not the
                           raw 0x total (bit masks stay).

Files are read as UTF-8 with undecodable bytes replaced; files are visited
in sorted path order. Output carries no timestamps so runs are comparable
byte-for-byte by diffing the JSON.
"""

import argparse
import glob
import json
import os
import re
import sys

DP_SP_RE = re.compile(r"-?\d+(?:\.\d+)?(?:dp|sp)\b")
HEX_STRING_RE = re.compile(r'"#[0-9A-Fa-f]{6}(?:[0-9A-Fa-f]{2})?"')
HEX_INT_RE = re.compile(r"\b0x[0-9A-Fa-f]+\b")
HEX_COLOR_INT_RE = re.compile(r"\b0[xX][Ff][Ff][0-9A-Fa-f]{6}\b")


def read(path):
    with open(path, encoding="utf-8", errors="replace") as fh:
        return fh.read()


def recount(root):
    layout_files = sorted(
        glob.glob(os.path.join(root, "app/src/main/res/layout/**/*.xml"), recursive=True)
    )
    java_files = sorted(
        glob.glob(os.path.join(root, "app/src/main/java/**/*.java"), recursive=True)
    )

    layout_dp_sp = 0
    layout_dimen_refs = 0
    for path in layout_files:
        text = read(path)
        layout_dp_sp += len(DP_SP_RE.findall(text))
        layout_dimen_refs += text.count("@dimen/")

    java_hex_strings = 0
    java_0x = 0
    java_0x_color = 0
    for path in java_files:
        text = read(path)
        java_hex_strings += len(HEX_STRING_RE.findall(text))
        java_0x += len(HEX_INT_RE.findall(text))
        java_0x_color += len(HEX_COLOR_INT_RE.findall(text))

    return {
        "layout_files_scanned": len(layout_files),
        "layout_dp_sp_literals": layout_dp_sp,
        "layout_dimen_refs": layout_dimen_refs,
        "java_files_scanned": len(java_files),
        "java_hex_string_literals": java_hex_strings,
        "java_0x_literals": java_0x,
        "java_0x_color_literals": java_0x_color,
    }


def main(argv=None):
    parser = argparse.ArgumentParser(description=__doc__.splitlines()[0])
    default_root = os.path.abspath(
        os.path.join(os.path.dirname(os.path.abspath(__file__)), "..", "..")
    )
    parser.add_argument("--root", default=default_root, help="repo root to scan")
    parser.add_argument("--json", action="store_true", help="print JSON")
    args = parser.parse_args(argv)

    counts = recount(args.root)
    if args.json:
        print(json.dumps(counts, indent=2, sort_keys=True))
    else:
        for key in sorted(counts):
            print("%-28s %d" % (key, counts[key]))
    return 0


if __name__ == "__main__":
    sys.exit(main())
