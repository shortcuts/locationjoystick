#!/usr/bin/env python3
"""Print the app's own translation of an English UI label, for the screenshot script.

Usage: python3 scripts/localize_label.py <locale> <english label>

The screenshot script finds nodes by a piece of their English text or content
description. In a locale pass it looks up the string resource whose English value is
that label (exact match first, else the shortest value that contains it) and searches
for that resource's value in the locale instead. A label with no resource, or no
translation, prints unchanged: system dialogs stay in the device language.
"""

import glob
import os
import re
import sys
import xml.etree.ElementTree as ET

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))


def res_dir(locale):
    lang, _, region = locale.partition("-")
    return f"values-{lang}-r{region}" if region else f"values-{lang}"


def strings(path):
    out = {}
    if os.path.exists(path):
        for node in ET.parse(path).getroot().iter("string"):
            text = "".join(node.itertext()).strip().strip('"').replace("\\'", "'")
            out[node.get("name")] = text
    return out


def localize(locale, label):
    want = label.lower()
    best = None  # (rank, length, translated)
    for path in glob.glob(os.path.join(ROOT, "**/src/main/res/values/strings.xml"), recursive=True):
        if "/build/" in path:
            continue
        translated = strings(path.replace("/values/", f"/{res_dir(locale)}/"))
        for name, value in strings(path).items():
            if name not in translated or "%" in value:
                continue
            low = value.lower()
            rank = 0 if low == want else 1 if want in low else None
            if rank is None:
                continue
            candidate = (rank, len(value), translated[name])
            if best is None or candidate < best:
                best = candidate
    return best[2] if best else label


if __name__ == "__main__":
    assert localize("ko", "Group Sync") == "그룹 동기화", "self-check: exact match must win"
    print(localize(sys.argv[1], sys.argv[2]))
