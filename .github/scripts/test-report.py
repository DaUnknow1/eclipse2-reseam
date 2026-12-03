#!/usr/bin/env python3
"""Regression report from JUnit XML: results grouped by area, plus what still needs the owner's phone.

Usage: test-report.py <results-dir> <out-prefix>   -> <out-prefix>.md and <out-prefix>.html
Also appends the Markdown to $GITHUB_STEP_SUMMARY. Local files only, no network.
"""
import glob, html, os, sys
import xml.etree.ElementTree as ET

root = sys.argv[1] if len(sys.argv) > 1 else "app/build/test-results"
prefix = sys.argv[2] if len(sys.argv) > 2 else "app/build/reports/regression"

def area(cls):
    parts = cls.split(".")
    for p in ("regression", "screenshots", "mods", "utils", "hooks", "xposed"):
        if p in parts:
            i = parts.index(p)
            return p if p in ("regression", "screenshots") else (parts[i + 1] if i + 1 < len(parts) - 1 else p)
    return parts[-2] if len(parts) > 1 else "other"

groups, failures = {}, []
for p in glob.glob(os.path.join(root, "**", "TEST-*.xml"), recursive=True):
    r = ET.parse(p).getroot()
    for su in ([r] if r.tag == "testsuite" else r.findall("testsuite")):
        for tc in su.findall("testcase"):
            g = groups.setdefault(area(tc.get("classname", "")), [0, 0, 0, 0])
            g[0] += 1
            bad = tc.find("failure") if tc.find("failure") is not None else tc.find("error")
            if bad is not None:
                g[1] += 1
                failures.append((tc.get("classname"), tc.get("name"), (bad.get("message") or "")[:300]))
            elif tc.find("skipped") is not None:
                g[2] += 1
            else:
                g[3] += 1

total = sum(g[0] for g in groups.values()); failed = sum(g[1] for g in groups.values())
skipped = sum(g[2] for g in groups.values()); passed = sum(g[3] for g in groups.values())

DEVICE = [
    "Real Instagram runtime (LSPosed + root): run `bash tools/acceptance/run-acceptance.sh` on the phone",
    "Taps that start a download and the files they create",
    "Look and feel of the in-Instagram menu, button positions on other Instagram builds",
    "Analyzer on an account (Quick check first; Full update only on an alt account)",
]

md = ["# Eclipse 2 regression report", "",
      f"**{passed} passed, {failed} failed, {skipped} skipped, {total} total.** "
      "These tests run without a phone. They do **not** prove Instagram hooks work at runtime.", "",
      "| Area | Tests | Passed | Failed | Skipped |", "|---|---|---|---|---|"]
for a, g in sorted(groups.items()):
    md.append(f"| {a} | {g[0]} | {g[3]} | {g[1]} | {g[2]} |")
if failures:
    md += ["", "## Failures", ""] + [f"- `{c}.{n}`: {m}" for c, n, m in failures]
md += ["", "## Still needs the owner's phone", ""] + [f"- {d}" for d in DEVICE]
text = "\n".join(md) + "\n"

os.makedirs(os.path.dirname(prefix) or ".", exist_ok=True)
open(prefix + ".md", "w").write(text)
rows = "".join(f"<tr><td>{html.escape(a)}</td><td>{g[0]}</td><td>{g[3]}</td><td>{g[1]}</td><td>{g[2]}</td></tr>"
               for a, g in sorted(groups.items()))
fl = "".join(f"<li><code>{html.escape(c)}.{html.escape(n)}</code>: {html.escape(m)}</li>" for c, n, m in failures)
dv = "".join(f"<li>{html.escape(d)}</li>" for d in DEVICE)
open(prefix + ".html", "w").write(
    "<!doctype html><meta charset=utf-8><title>Eclipse 2 regression report</title>"
    "<style>body{font:15px system-ui;max-width:800px;margin:2em auto}td,th{padding:4px 10px;border-bottom:1px solid #ccc}"
    ".f{color:#b00}</style>"
    f"<h1>Eclipse 2 regression report</h1><p><b>{passed} passed, <span class=f>{failed} failed</span>, {skipped} skipped</b>"
    " (no phone; does not prove Instagram runtime behaviour)</p>"
    f"<table><tr><th>Area<th>Tests<th>Passed<th>Failed<th>Skipped{rows}</table>"
    f"{'<h2>Failures</h2><ul>' + fl + '</ul>' if failures else ''}"
    f"<h2>Still needs the owner's phone</h2><ul>{dv}</ul>")
print(f"REPORT {prefix}.md total={total} passed={passed} failed={failed} skipped={skipped}")
out = os.environ.get("GITHUB_STEP_SUMMARY")
if out:
    open(out, "a").write(text)
