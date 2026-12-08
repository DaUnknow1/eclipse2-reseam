#!/usr/bin/env python3
"""API 102 packaging gate (handoff A10). Fails (exit 1) when the built APK:

  * contains any `de.robv.android.xposed` reference in its DEX files or a bundled api-82.jar;
  * ships the legacy entry list `assets/xposed_init`;
  * lacks META-INF/xposed/module.prop, java_init.list or scope.list;
  * has module.prop without integer minApiVersion/targetApiVersion, target < 102 or min > target;
  * lists an entry class in java_init.list that is not present in the DEX;
  * has a scope.list without com.instagram.android, or with blank/duplicate lines.

Usage: scan-apk.py <app.apk> [--expect-target 102]
Local, offline; prints one line per finding and a summary.
"""
import re
import sys
import zipfile

LEGACY = b"Lde/robv/android/xposed/"
LEGACY_DOTTED = b"de.robv.android.xposed"


def main(argv):
    if len(argv) < 2:
        print("usage: scan-apk.py <app.apk> [--expect-target N]")
        return 2
    apk = argv[1]
    expect_target = 102
    if "--expect-target" in argv:
        expect_target = int(argv[argv.index("--expect-target") + 1])
    problems = []
    with zipfile.ZipFile(apk) as z:
        names = set(z.namelist())
        dex_names = sorted(n for n in names if re.fullmatch(r"classes\d*\.dex", n))
        dex = b"".join(z.read(n) for n in dex_names)
        if not dex_names:
            problems.append("no classes*.dex in APK")
        hits = dex.count(LEGACY) + dex.count(LEGACY_DOTTED)
        if hits:
            problems.append(f"legacy Xposed API referenced in DEX ({hits} occurrence(s) of de/robv/android/xposed)")
        for n in names:
            if n.endswith("api-82.jar") or "api-82" in n:
                problems.append(f"legacy jar bundled: {n}")
        if "assets/xposed_init" in names:
            problems.append("legacy entry list assets/xposed_init is packaged")

        def text(name):
            if name not in names:
                problems.append(f"missing {name}")
                return None
            return z.read(name).decode("utf-8", "replace")

        prop = text("META-INF/xposed/module.prop")
        if prop is not None:
            kv = dict(l.split("=", 1) for l in prop.splitlines() if "=" in l and not l.startswith("#"))
            kv = {k.strip(): v.strip() for k, v in kv.items()}
            try:
                mn, tg = int(kv.get("minApiVersion", "")), int(kv.get("targetApiVersion", ""))
                if tg < expect_target:
                    problems.append(f"targetApiVersion={tg} < {expect_target}")
                if mn > tg:
                    problems.append(f"minApiVersion={mn} > targetApiVersion={tg}")
            except ValueError:
                problems.append("module.prop needs integer minApiVersion and targetApiVersion")
            if "staticScope" in kv and kv["staticScope"] not in ("true", "false"):
                problems.append(f"staticScope must be true/false, got {kv['staticScope']!r}")
            if "exceptionMode" in kv and kv["exceptionMode"] not in ("default", "protective", "passthrough"):
                problems.append(f"unknown exceptionMode {kv['exceptionMode']!r}")

        init = text("META-INF/xposed/java_init.list")
        if init is not None:
            entries = [l.strip() for l in init.splitlines() if l.strip() and not l.startswith("#")]
            if len(entries) != 1:
                problems.append(f"java_init.list must name exactly one entry class, found {len(entries)}")
            for e in entries:
                desc = ("L" + e.replace(".", "/") + ";").encode()
                if desc not in dex:
                    problems.append(f"java_init.list entry {e} not found in DEX")

        scope = text("META-INF/xposed/scope.list")
        if scope is not None:
            lines = scope.splitlines()
            pk = [l.strip() for l in lines if l.strip()]
            if "com.instagram.android" not in pk:
                problems.append("scope.list lacks com.instagram.android")
            if len(pk) != len(set(pk)):
                problems.append("scope.list has duplicate packages")
            if any(l != l.strip() for l in lines if l.strip()):
                problems.append("scope.list has surrounding whitespace")
            bad = [p for p in pk if not re.fullmatch(r"[A-Za-z][\w]*(\.[A-Za-z][\w]*)+", p)]
            if bad:
                problems.append(f"scope.list has invalid package names: {bad}")

    for p in problems:
        print("APK-SCAN FAIL:", p)
    print(f"APK-SCAN {'FAIL' if problems else 'OK'} {apk} dex={len(dex_names)} problems={len(problems)}")
    return 1 if problems else 0


if __name__ == "__main__":
    sys.exit(main(sys.argv))
