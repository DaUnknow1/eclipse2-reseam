#!/usr/bin/env python3
"""Resolve an Instagram 457 string-table literal to the index its users load.

IG 457 moved many literals into a static (int) -> String table (a giant packed-switch).
A user method no longer contains const-string; it does `const v0, <index>` then
`invoke-static {v0}, LX/0000;->A00(I)String`. Reseam queries therefore need the numeric
index instead of `strings("...")`.

Usage:
    python tools/string_table_index.py <dex_dir> <dump_dir> <string> [<string> ...]

The dex dir must contain classes*.dex extracted from the target APK. Dumps are made with
`dexdump -d` when missing (Android SDK build-tools).
"""

import os
import re
import struct
import subprocess
import sys

DEXDUMP = os.environ.get(
    "DEXDUMP", "dexdump"
)


def find_dex_with(dex_dir, needle):
    found = []
    for name in sorted(os.listdir(dex_dir)):
        if not re.fullmatch(r"classes\d*\.dex", name):
            continue
        with open(os.path.join(dex_dir, name), "rb") as f:
            if needle.encode("utf-8", "surrogatepass") in f.read():
                found.append(name)
    return found


def dump_path(dump_dir, dex_name):
    return os.path.join(dump_dir, dex_name.replace(".dex", ".dump"))


def ensure_dump(dex_dir, dump_dir, dex_name):
    path = dump_path(dump_dir, dex_name)
    if not os.path.exists(path):
        os.makedirs(dump_dir, exist_ok=True)
        with open(path, "wb") as out:
            subprocess.run(
                [DEXDUMP, "-d", os.path.join(dex_dir, dex_name)],
                stdout=out,
                stderr=subprocess.DEVNULL,
                check=True,
            )
    return path


LINE_RE = re.compile(r"^([0-9a-f]+):.*\|([0-9a-f]+): (.*)$")
CLASS_RE = re.compile(r"Class descriptor\s+:\s+'(L[^']+;)'")
NAME_RE = re.compile(r"name\s+:\s+'([^']+)'")
TYPE_RE = re.compile(r"type\s+:\s+'([^']+)'")


def parse_payload(data, file_off):
    ident, size = struct.unpack_from("<HH", data, file_off)
    if ident == 0x0100:
        first, = struct.unpack_from("<i", data, file_off + 4)
        targets = struct.unpack_from("<%di" % size, data, file_off + 8)
        return {
            "kind": "packed",
            "first": first,
            "targets": targets,
        }
    if ident == 0x0200:
        keys = struct.unpack_from("<%di" % size, data, file_off + 4)
        targets = struct.unpack_from("<%di" % size, data, file_off + 4 + 4 * size)
        return {"kind": "sparse", "keys": keys, "targets": targets}
    return None


def resolve(dex_dir, dump_dir, needle):
    for dex_name in find_dex_with(dex_dir, needle):
        dump = ensure_dump(dex_dir, dump_dir, dex_name)
        data = open(os.path.join(dex_dir, dex_name), "rb").read()
        with open(dump, "r", encoding="utf-8", errors="replace") as f:
            lines = f.readlines()

        for i, line in enumerate(lines):
            if f'"{needle}"' not in line or "const-string" not in line:
                continue
            m = LINE_RE.match(line.strip())
            if not m:
                continue
            code_addr = int(m.group(2), 16)

            # Enclosing method: nearest class descriptor, then the name/type pair after it.
            class_name = None
            method_name = None
            method_type = None
            class_line = -1
            for j in range(i, max(-1, i - 60000), -1):
                cm = CLASS_RE.search(lines[j])
                if cm:
                    class_name = cm.group(1)
                    class_line = j
                    break
            if class_line >= 0:
                for j in range(i, class_line, -1):
                    nm = NAME_RE.search(lines[j])
                    if nm and method_name is None:
                        method_name = nm.group(1)
                    tm = TYPE_RE.search(lines[j])
                    if tm and method_type is None:
                        method_type = tm.group(1)
                    if method_name and method_type:
                        break

            if method_type != "(I)Ljava/lang/String;":
                # The literal is inline in this method; no table index is needed.
                return {
                    "string": needle,
                    "dex": dex_name,
                    "class": class_name,
                    "method": method_name,
                    "proto": method_type,
                    "index": None,
                }

            # Find the switch payload in the same method (before the instruction is normal).
            payload = None
            for j in range(max(0, i - 2000), min(len(lines), i + 20000)):
                pm = LINE_RE.match(lines[j].strip())
                if not pm or "switch-data" not in pm.group(3):
                    continue
                file_off = int(pm.group(1), 16)
                candidate = parse_payload(data, file_off)
                if not candidate:
                    continue
                targets = candidate["targets"]
                if code_addr in targets:
                    payload = candidate
                    break
            if not payload:
                continue

            if payload["kind"] == "packed":
                for idx, target in enumerate(payload["targets"]):
                    if target == code_addr:
                        return {
                            "string": needle,
                            "dex": dex_name,
                            "class": class_name,
                            "method": method_name,
                            "proto": method_type,
                            "index": payload["first"] + idx,
                        }
            else:
                for key, target in zip(payload["keys"], payload["targets"]):
                    if target == code_addr:
                        return {
                            "string": needle,
                            "dex": dex_name,
                            "class": class_name,
                            "method": method_name,
                            "proto": method_type,
                            "index": key,
                        }
    return None


def main():
    if len(sys.argv) < 4:
        print(__doc__)
        return 1
    dex_dir, dump_dir = sys.argv[1], sys.argv[2]
    for needle in sys.argv[3:]:
        result = resolve(dex_dir, dump_dir, needle)
        if result:
            index = result["index"]
            where = "inline" if index is None else f"0x{index:x} ({index})"
            print(
                f'{result["string"]}\t{result["dex"]}\t{result["class"]}->{result["method"]}'
                f'{result["proto"]}\t{where}'
            )
        else:
            print(f"{needle}\tnot found")
    return 0


if __name__ == "__main__":
    sys.exit(main())
