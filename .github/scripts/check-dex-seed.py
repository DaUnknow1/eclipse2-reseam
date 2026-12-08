#!/usr/bin/env python3
"""Validate the baked DexKit seed against the cache schema.

The seed ships in the module APK, so a seed written for another schema is never read (init
compares the whole key), yet it still bloats the APK and hides that fresh installs are cold.
Query entries are keyed by `q_<source hash>#<runtime fingerprint>`; a bare `s_q_<source hash>`
entry predates the fingerprint fix and can belong to a different runtime input, so it must not
be shipped.
"""
from __future__ import annotations

import json
import re
import sys
from pathlib import Path

ROOT = Path(__file__).resolve().parents[2]
CACHE_JAVA = ROOT / "app/src/main/java/io/github/somilkhan/instaeclipse2/utils/core/DexKitCache.java"
KEY_JAVA = ROOT / "app/src/main/java/io/github/somilkhan/instaeclipse2/utils/core/DexQueryKey.java"
SEED = ROOT / "app/src/main/assets/eclipse2_dexkit_seed.json"


def fail(message: str) -> None:
    print(f"::error::{message}")
    sys.exit(1)


def main() -> int:
    source = CACHE_JAVA.read_text(encoding="utf-8")
    match = re.search(r"CACHE_SCHEMA\s*=\s*(\d+)", source)
    if not match:
        fail(f"CACHE_SCHEMA not found in {CACHE_JAVA}")
    schema = int(match.group(1))
    suffix = re.search(r"SUFFIX_HEX\s*=\s*(\d+)", KEY_JAVA.read_text(encoding="utf-8"))
    if not suffix:
        fail(f"SUFFIX_HEX not found in {KEY_JAVA}")
    query_key = re.compile(rf"^s_q_[0-9a-f]{{16}}#[0-9a-f]{{{int(suffix.group(1))}}}$")

    seed = json.loads(SEED.read_text(encoding="utf-8"))
    key = seed.get("key", "")
    if not key.endswith(f"|s{schema}"):
        fail(f"{SEED.name} key {key!r} is not for CACHE_SCHEMA {schema}; regenerate the seed")
    entries = seed.get("entries")
    if not isinstance(entries, dict) or not entries:
        fail(f"{SEED.name} has no entries")
    if entries.get("_v") != key:
        fail(f"{SEED.name} _v {entries.get('_v')!r} does not match key {key!r}")

    for name in entries:
        if not name.startswith("s_q_"):
            continue
        if not query_key.match(name):
            fail(f"{SEED.name} has a query entry without a runtime fingerprint: {name!r}")

    print(f"ok: {SEED.name} schema={schema} entries={len(entries)}")
    return 0


if __name__ == "__main__":
    raise SystemExit(main())
