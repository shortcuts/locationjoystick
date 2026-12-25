#!/usr/bin/env python3
"""Labelled frame corpus for the reconnect control detector benchmark (docs/features/bluetooth-reconnect-tap.md, "Benchmark").

The corpus lives in scripts/reconnect-matrix/ (gitignored): frames there never enter git. This script writes
scripts/reconnect-matrix/bench/labels.csv, which `make reconnect-bench` feeds to ReconnectDetectorBench.

Subcommands:
    capture [--serial S] --seconds 60 --toggle
        Screencaps the game every second into bench/frames/<burst>/, keeping only the detector's search window
        (top-right), so the username at the bottom never lands on disk. With --toggle the Bluetooth adapter goes off
        for the first half and back on for the second, so one burst holds OFF, the game's search ring and ON.
        Each file name carries the companion link state the Bluetooth stack reported at capture time.
    label
        Rebuilds labels.csv from every frame under the corpus. The truth comes from overrides.csv when a row names
        the file (a human read of the frame), else from the label in the file name. Overrides win.
    sheet --rows N:M | --files a,b
        Writes a contact sheet of the control area of the listed rows to bench/sheet.png, for a human read.

Columns of labels.csv: path (relative to scripts/reconnect-matrix), screen_w, screen_h, truth (ON, OFF, SEARCHING or
NONE), group (frames of one cycle or burst share a group, so a held-out split never sees a near copy).
Run with: uv run --with pillow python -I scripts/reconnect_bench.py <subcommand>
"""

import argparse
import csv
import functools
import io
import re
import subprocess
import time
from pathlib import Path

ROOT = Path(__file__).resolve().parent.parent
CORPUS = ROOT / "scripts" / "reconnect-matrix"
BENCH = CORPUS / "bench"
LABELS = BENCH / "labels.csv"
OVERRIDES = BENCH / "overrides.csv"
# Screen sizes of the test phones stay out of git.
SCREENS = CORPUS / "screens.txt"

# AppConstants.ReconnectTapConstants.SEARCH_X_MIN_PCT and SEARCH_Y_MAX_PCT.
SEARCH_X_MIN_PCT = 0.55
SEARCH_Y_MAX_PCT = 0.35
# reconnect_matrix.py saves full screens with the bottom 5% dropped.
MATRIX_BOTTOM_CROP = 0.05
TRUTHS = {"ON", "OFF", "SEARCHING", "NONE"}


def search_window(w, h):
    """Left column and bottom row (exclusive) of the detector's search window on a w x h screen."""
    return int(w * SEARCH_X_MIN_PCT), int(h * SEARCH_Y_MAX_PCT)


@functools.cache
def corpus_screens():
    """(full screen heights of the matrix phones, (w, h) of the spinner phone) from SCREENS."""
    try:
        meta = dict(line.split("=", 1) for line in SCREENS.read_text().split())
        return {int(h) for h in meta["matrix_heights"].split(",")}, (int(meta["spinner_w"]), int(meta["spinner_h"]))
    except (OSError, KeyError, ValueError) as e:
        raise SystemExit(f"Cannot read the test phones' screen sizes from {SCREENS} ({e!r}). It needs three lines: "
                         "matrix_heights=<h>,<h>  spinner_w=<w>  spinner_h=<h>") from e


def matrix_screen_height(saved_h):
    """The full screen height of a reconnect_matrix.py shot: older shots kept the whole screen, later ones dropped 5%."""
    if saved_h in corpus_screens()[0]:
        return saved_h
    return round(saved_h / (1 - MATRIX_BOTTOM_CROP))


def label_from_name(name):
    m = re.search(r"_(ON|OFF|NONE|SEARCHING)\.png$", name)
    return m.group(1) if m else None


def png_size(path):
    data = path.read_bytes()[:24]
    return int.from_bytes(data[16:20], "big"), int.from_bytes(data[20:24], "big")


def rows():
    """(path, screen_w, screen_h, name_label, group) for every frame in the corpus."""
    out = []
    for p in sorted((CORPUS / "shots").glob("*.png")) + sorted((CORPUS / "corpus").glob("*.png")):
        w, h = png_size(p)
        group = re.sub(r"_(before|after)_\w+\.png$", "", p.name) if p.parent.name == "shots" else p.stem
        out.append((p, w, matrix_screen_height(h), label_from_name("_" + p.stem.split("_")[0].upper() + ".png")
                    if p.parent.name == "corpus" else label_from_name(p.name), group))
    for burst in sorted((CORPUS / "spinner").glob("*")):
        # Spinner bursts are search-window crops, so the full screen size is not in the frame.
        for p in sorted(burst.glob("*.png")):
            out.append((p, *corpus_screens()[1], label_from_name(p.name), f"spinner_{burst.name}"))
    for burst in sorted((BENCH / "frames").glob("*")):
        meta = dict(line.split("=", 1) for line in (burst / "screen.txt").read_text().split())
        # Ten frames (about 20 s) share a group: the scene barely moves within it, so one group never straddles the split.
        for i, p in enumerate(sorted(burst.glob("*.png"))):
            out.append((p, int(meta["w"]), int(meta["h"]), label_from_name(p.name), f"burst_{burst.name}_{i // 10}"))
    return out


def cmd_label(_args):
    overrides = {}
    if OVERRIDES.exists():
        with OVERRIDES.open() as f:
            overrides = {r["path"]: r["truth"] for r in csv.DictReader(f)}
    BENCH.mkdir(parents=True, exist_ok=True)
    n = 0
    with LABELS.open("w", newline="") as f:
        out = csv.writer(f)
        out.writerow(["path", "screen_w", "screen_h", "truth", "group"])
        for p, w, h, name_label, group in rows():
            rel = str(p.relative_to(CORPUS))
            truth = overrides.get(rel, name_label)
            if truth not in TRUTHS:
                continue
            out.writerow([rel, w, h, truth, group])
            n += 1
    print(f"{n} labelled frames -> {LABELS}")


def adb(serial, *args):
    return subprocess.run(["adb", "-s", serial, *args], capture_output=True, check=True)


def link_state(serial):
    text = adb(serial, "shell", "dumpsys", "bluetooth_manager").stdout.decode(errors="replace")
    states = re.findall(r"aclStateChangeCallback: State:(Connected|Disconnected)", text)
    return {"Connected": "ON", "Disconnected": "OFF"}.get(states[-1] if states else "", "NONE")


def cmd_capture(args):
    from PIL import Image

    stamp = time.strftime("%Y%m%d%H%M%S")
    out = BENCH / "frames" / stamp
    out.mkdir(parents=True, exist_ok=True)
    if args.toggle:
        adb(args.serial, "shell", "cmd", "bluetooth_manager", "disable")
    start = time.monotonic()
    toggled_on = not args.toggle
    i = 0
    while time.monotonic() - start < args.seconds:
        if not toggled_on and time.monotonic() - start >= args.seconds / 2:
            adb(args.serial, "shell", "cmd", "bluetooth_manager", "enable")
            toggled_on = True
        png = adb(args.serial, "exec-out", "screencap", "-p").stdout
        img = Image.open(io.BytesIO(png))
        w, h = img.size
        x0, y1 = search_window(w, h)
        if i == 0:
            (out / "screen.txt").write_text(f"w={w} h={h}\n")
        state = link_state(args.serial) if toggled_on else "OFF"
        img.crop((x0, 0, w, y1)).save(out / f"{i:03d}_{time.monotonic() - start:05.1f}_{state}.png")
        i += 1
        time.sleep(max(0.0, 1.0 - (time.monotonic() - start) % 1.0))
    if not toggled_on:
        adb(args.serial, "shell", "cmd", "bluetooth_manager", "enable")
    print(f"{i} frames -> {out}")


def cmd_sheet(args):
    from PIL import Image, ImageDraw

    with LABELS.open() as f:
        table = list(csv.DictReader(f))
    if args.files:
        wanted = set(args.files.split(","))
        picked = [r for r in table if r["path"] in wanted]
    else:
        a, b = (int(x) for x in args.rows.split(":"))
        picked = table[a:b]
    tiles = []
    for r in picked:
        img = Image.open(CORPUS / r["path"]).convert("RGB")
        sw, sh = int(r["screen_w"]), int(r["screen_h"])
        x0, _ = search_window(sw, sh)
        off = 0 if img.width == sw else x0
        # The control sits near 86% across and 12% down on every screen measured; show a generous box around it.
        short = min(sw, sh)
        cx, cy = int(sw * 0.86) - off, int(sh * 0.12)
        box = (max(0, cx - short // 8), max(0, cy - short // 8), cx + short // 8, cy + short // 8)
        tile = img.crop(box).resize((180, 180))
        ImageDraw.Draw(tile).text((3, 3), f"{table.index(r)} {r['truth']}", fill=(255, 0, 255))
        tiles.append(tile)
    cols = 8
    sheet = Image.new("RGB", (cols * 180, ((len(tiles) + cols - 1) // cols) * 180), (40, 40, 40))
    for i, t in enumerate(tiles):
        sheet.paste(t, ((i % cols) * 180, (i // cols) * 180))
    sheet.save(BENCH / "sheet.png")
    print(f"{len(tiles)} tiles -> {BENCH / 'sheet.png'}")


def main():
    ap = argparse.ArgumentParser()
    sub = ap.add_subparsers(dest="cmd", required=True)
    c = sub.add_parser("capture")
    c.add_argument("--serial", required=True)
    c.add_argument("--seconds", type=int, default=60)
    c.add_argument("--toggle", action="store_true")
    sub.add_parser("label")
    s = sub.add_parser("sheet")
    s.add_argument("--rows")
    s.add_argument("--files")
    args = ap.parse_args()
    {"capture": cmd_capture, "label": cmd_label, "sheet": cmd_sheet}[args.cmd](args)


if __name__ == "__main__":
    main()
