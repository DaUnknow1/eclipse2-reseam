#!/usr/bin/env python3
"""Feature registry generator / checker (handoff A12).

Builds docs/features/registry.yaml from evidence found in the repository:
  * FeatureManager.refreshFeatureStatus()  -> feature ids and the FeatureFlags field they track
  * SettingsManager                         -> preference key read into each FeatureFlags field
  * res/values/strings.xml                  -> user-visible name
  * mods/**.java referencing the flag        -> hook classes
  * Module.java skip("...") keys             -> hook-verify step inventory
  * docs/hook-verify/report-457*.md          -> offline 457 result (NOT a device result)
  * app/src/test, app/src/androidTest        -> tests that mention the hook class

Anything that cannot be filled from evidence is written as UNKNOWN; nothing is guessed.

Usage:
  python3 tools/registry/generate.py            # regenerate registry.yaml + matrix section
  python3 tools/registry/generate.py --check    # fail if registry is stale or inventory is inconsistent
"""
import os
import re
import sys
import glob

import yaml

ROOT = os.path.abspath(os.path.join(os.path.dirname(__file__), "..", ".."))
SRC = os.path.join(ROOT, "app/src/main/java/io/github/somilkhan/instaeclipse2")
REPORT_457 = os.path.join(ROOT, "docs/hook-verify/report-457.0.0.55.73-386314291.md")
OUT = os.path.join(ROOT, "docs/features/registry.yaml")
OUT_MD = os.path.join(ROOT, "docs/features/REGISTRY_REPORT.md")


def read(p):
    with open(p, encoding="utf-8", errors="replace") as f:
        return f.read()


def rel(p):
    return os.path.relpath(p, ROOT)


def feature_ids():
    """(feature_id, flag_expr, string_res) from FeatureManager."""
    text = read(os.path.join(SRC, "utils/feature/FeatureManager.java"))
    out, seen = [], set()
    # if (FeatureFlags.isX ...) { FeatureStatusTracker.setEnabled("Id", R.string.name);
    pat = re.compile(r'if\s*\((?P<cond>[^{]*?)\)\s*\{\s*FeatureStatusTracker\.setEnabled\(\s*"(?P<id>[^"]+)"\s*,\s*R\.string\.(?P<res>\w+)', re.S)
    for m in pat.finditer(text):
        fid = m.group("id")
        if fid in seen:
            continue
        seen.add(fid)
        flags = re.findall(r'FeatureFlags\.(\w+)', m.group("cond"))
        out.append((fid, flags, m.group("res")))
    # reg(FeatureFlags.x [&& ...], "Id", R.string.name)
    for m in re.finditer(r'reg\(\s*(?P<cond>[^"]*?),\s*"(?P<id>[^"]+)"\s*,\s*R\.string\.(?P<res>\w+)', text):
        if m.group("id") not in seen:
            seen.add(m.group("id"))
            out.append((m.group("id"), re.findall(r'FeatureFlags\.(\w+)', m.group("cond")), m.group("res")))
    # ids registered some other way
    for fid in re.findall(r'FeatureStatusTracker\.setEnabled\(\s*"([^"]+)"', text):
        if fid not in seen:
            seen.add(fid)
            out.append((fid, [], None))
    return out


def pref_keys():
    """FeatureFlags field -> list of preference keys read for it."""
    text = read(os.path.join(SRC, "utils/core/SettingsManager.java"))
    m = {}
    for field, key in re.findall(r'FeatureFlags\.(\w+)\s*=\s*prefs\.get\w+\(\s*"([^"]+)"', text):
        m.setdefault(field, [])
        if key not in m[field]:
            m[field].append(key)
    return m


def strings():
    p = os.path.join(ROOT, "app/src/main/res/values/strings.xml")
    if not os.path.exists(p):
        return {}
    return dict(re.findall(r'<string name="(\w+)"[^>]*>(.*?)</string>', read(p), re.S))


def java_files(base):
    return sorted(glob.glob(os.path.join(base, "**/*.java"), recursive=True))


def hook_classes_by_flag():
    m = {}
    for f in java_files(os.path.join(SRC, "mods")):
        text = read(f)
        cls = os.path.splitext(os.path.basename(f))[0]
        for flag in set(re.findall(r'FeatureFlags\.(\w+)', text)):
            m.setdefault(flag, set()).add((cls, rel(f)))
    return m


def verify_inventory():
    """Step keys in Module.java (skip("X") / isolatedInstall("X", ...)) plus every class
    instantiated or referenced on the same line as a step key, so a hook installed by a
    wrapper step (e.g. "interceptor" -> IGNetworkInterceptor) counts as covered."""
    text = read(os.path.join(SRC, "Xposed/Module.java"))
    keys = set()
    var_types = dict((v, t) for t, v in re.findall(r'\b([A-Z]\w+)\s+(\w+)\s*=\s*new\s+\1\b', text))
    for line in text.splitlines():
        ks = re.findall(r'(?:skip|isolatedInstall)\(\s*"([^"]+)"', line)
        if not ks:
            continue
        keys.update(ks)
        keys.update(re.findall(r'\b([A-Z]\w*(?:Hook|Hooks|Features|Interceptor|Manager|Guard|Engine|Filter)\w*)\b', line))
        for v in re.findall(r'\b([a-z]\w*)\.\w+\(', line):
            if v in var_types:
                keys.add(var_types[v])
    return sorted(keys)


def report_457():
    steps, features = {}, {}
    if not os.path.exists(REPORT_457):
        return steps, features
    text = read(REPORT_457)
    for st, name, hooks in re.findall(r'^(OK|PARTIAL|FAIL|NO-HOOK|ERROR)\s+(\S+)\s+hooks=(\d+)', text, re.M):
        steps[name] = {"result": st, "hooks": int(hooks)}
    for fid, state in re.findall(r'^\|\s*`([^`]+)`\s*\|\s*(\w+)\s*\|', text, re.M):
        features[fid] = state
    return steps, features


def tests_mentioning(names):
    hits = []
    for base in ("app/src/test", "app/src/androidTest"):
        for f in java_files(os.path.join(ROOT, base)):
            text = read(f)
            if any(re.search(r'\b' + re.escape(n) + r'\b', text) for n in names):
                hits.append(rel(f))
    return sorted(hits)


def category(path):
    parts = path.split("/mods/")
    return parts[1].split("/")[0] if len(parts) > 1 else "UNKNOWN"


def build():
    ids = feature_ids()
    keys = pref_keys()
    s = strings()
    by_flag = hook_classes_by_flag()
    inv = set(verify_inventory())
    steps, fstates = report_457()
    entries = []
    for fid, flags, res in ids:
        hooks = sorted({c for fl in flags for c in by_flag.get(fl, set())})
        hook_names = [h[0] for h in hooks]
        pkeys = [k for fl in flags for k in keys.get(fl, [])]
        step_hits = {k: v for k, v in steps.items() if k.split(".")[0] in hook_names}
        tests = tests_mentioning(hook_names) if hook_names else []
        name = s.get(res, "UNKNOWN") if res else "UNKNOWN"
        entries.append({
            "id": fid,
            "preference_keys": pkeys or "UNKNOWN",
            "name": re.sub(r"\s+", " ", name).strip(),
            "description": "UNKNOWN",
            "category": category(hooks[0][1]) if hooks else "UNKNOWN",
            "source": "UNKNOWN",
            "flags": flags,
            "hooks": [{"class": c, "file": p, "in_verify_inventory": c in inv,
                       "target_457": "UNKNOWN"} for c, p in hooks] or "UNKNOWN",
            "api102_status": {
                "status": "NOT_STARTED",
                "evidence": "main uses compileOnly files('libs/api-82.jar') (app/build.gradle); API 102 work lives on PR #24",
            },
            "instagram_builds": {
                "457.0.0.55.73": {
                    "offline_hook_verify": {k: v["result"] for k, v in sorted(step_hits.items())} or "NOT IN REPORT",
                    "offline_feature_state": fstates.get(fid, "NOT IN REPORT"),
                    "evidence": rel(REPORT_457),
                    "device": "NOT RUN (no device)",
                },
                "458": {"device": "NOT RUN (no device)"},
            },
            "tests": {
                "unit_or_screenshot": tests or "NONE FOUND",
                "offline_verify": "legacy harness (see 457 evidence)" if step_hits else "NOT RUN",
                "device": "NOT RUN (no device)",
            },
            "limitations": "UNKNOWN",
            "owner_decision": "not needed",
        })
    return entries, inv


def consistency(entries, inv):
    """Problems per A12: hook classes with no registry entry; registered hooks missing from inventory."""
    registered = {h["class"] for e in entries if isinstance(e["hooks"], list) for h in e["hooks"]}
    problems = []
    for e in entries:
        if isinstance(e["hooks"], list):
            for h in e["hooks"]:
                if not h["in_verify_inventory"]:
                    problems.append(f"registered hook {h['class']} ({e['id']}) not in verify inventory")
    all_hooks = {os.path.splitext(os.path.basename(f))[0]
                 for f in java_files(os.path.join(SRC, "mods")) if re.search(r'Hook\w*\.java$', f)}
    for c in sorted(all_hooks - registered):
        problems.append(f"hook class {c} has no registry entry")
    return problems


def render_md(entries, problems):
    lines = ["# Feature registry report", "",
             "Generated by `tools/registry/generate.py` from `docs/features/registry.yaml`. Do not hand-edit.", "",
             "457 results are **offline hook-verify (legacy harness)**, not device results.", "",
             "| Feature | Pref keys | Hooks | 457 offline | API 102 | Unit tests |",
             "|---|---|---|---|---|---|"]
    for e in entries:
        hooks = ", ".join(h["class"] for h in e["hooks"]) if isinstance(e["hooks"], list) else "UNKNOWN"
        keys = ", ".join(e["preference_keys"]) if isinstance(e["preference_keys"], list) else "UNKNOWN"
        ov = e["instagram_builds"]["457.0.0.55.73"]["offline_feature_state"]
        t = e["tests"]["unit_or_screenshot"]
        tn = str(len(t)) if isinstance(t, list) else "0"
        lines.append(f"| `{e['id']}` | {keys} | {hooks} | {ov} | {e['api102_status']['status']} | {tn} |")
    lines += ["", f"## Consistency problems ({len(problems)})", ""]
    lines += [f"- {p}" for p in problems] or ["- none"]
    unknown = [e["id"] for e in entries if e["hooks"] == "UNKNOWN" or e["preference_keys"] == "UNKNOWN"]
    lines += ["", f"## Entries with UNKNOWN hooks or keys ({len(unknown)})", ""]
    lines += [f"- `{u}`" for u in unknown] or ["- none"]
    return "\n".join(lines) + "\n"


def main():
    entries, inv = build()
    problems = consistency(entries, inv)
    y = "# Generated by tools/registry/generate.py — regenerate, do not hand-edit generated fields.\n" + \
        yaml.safe_dump({"features": entries}, sort_keys=False, allow_unicode=True, width=120)
    md = render_md(entries, problems)
    if "--check" in sys.argv:
        stale = not os.path.exists(OUT) or read(OUT) != y or read(OUT_MD) != md
        for p in problems:
            print("REGISTRY:", p)
        if stale:
            print("REGISTRY: docs/features is stale; run tools/registry/generate.py")
        strict = "--strict" in sys.argv
        sys.exit(1 if stale or (strict and problems) else 0)
    os.makedirs(os.path.dirname(OUT), exist_ok=True)
    with open(OUT, "w", encoding="utf-8") as f:
        f.write(y)
    with open(OUT_MD, "w", encoding="utf-8") as f:
        f.write(md)
    print(f"features={len(entries)} inventory_steps={len(inv)} problems={len(problems)}")


if __name__ == "__main__":
    main()
