#!/usr/bin/env bash
# Records the device footage of the preview video into public/footage/<key>.mp4.
#
# Needs the locationjoystick debug app past onboarding with the seeded routes and
# favorites: `make screenshot` in that repo leaves the phone in that state. The script
# starts spoofing on the map and shows the joystick itself. Several devices attached:
# set ANDROID_SERIAL.
set -euo pipefail
cd "$(dirname "$0")"
PKG=com.locationjoystick.app
OUT=public/footage
mkdir -p "$OUT"

adb shell input keyevent KEYCODE_WAKEUP
adb shell settings put global sysui_demo_allowed 1
demo() { adb shell am broadcast -a com.android.systemui.demo -e command "$@" >/dev/null; }
demo enter
demo clock -e hhmm 1200
demo notifications -e visible false
demo battery -e level 100 -e plugged false
trap 'demo exit' EXIT

# Prints the centre "x y" of a node whose text or content-desc contains $1. With a
# second argument "exact" the label must match whole; with "last" the last such node
# wins (a closed drawer can hold an earlier "Start"). --windows includes the overlays.
center_of() {
  adb shell uiautomator dump --windows /sdcard/lj_ui.xml >/dev/null 2>&1
  adb shell cat /sdcard/lj_ui.xml | python3 -c '
import re, sys
label, mode = sys.argv[1].lower(), (sys.argv[2] if len(sys.argv) > 2 else "")
hits = []
for node in re.findall(r"<node [^>]*>", sys.stdin.read()):
    texts = [t.lower() for t in re.findall(r"(?:text|content-desc)=\"([^\"]*)\"", node)]
    if any(label == t for t in texts) or (mode == "" and any(label in t for t in texts)):
        x1, y1, x2, y2 = map(int, re.search(r"bounds=\"\[(\d+),(\d+)\]\[(\d+),(\d+)\]\"", node).groups())
        hits.append(f"{(x1 + x2) // 2} {(y1 + y2) // 2}")
if not hits:
    sys.exit(f"no node labelled {sys.argv[1]!r}")
print(hits[-1] if mode == "last" else hits[0])' "$@"
}

tap() { local xy; xy=$(center_of "$1" ${3:-}) || return 1; adb shell input tap $xy; sleep "${2:-1.5}"; }

# record <key> <seconds> <prepare> <act>: <prepare> runs first, so its slow label lookups
# stay out of the clip; screenrecord then runs while <act> drives the app. The video uses
# the first 3.5 s of each clip, so <act> must show its result by then.
record() {
  local key=$1 secs=$2 prepare=$3 act=$4
  "$prepare"
  adb shell screenrecord --time-limit "$secs" "/sdcard/lj_$key.mp4" &
  local rec=$!
  sleep 0.3
  "$act"
  wait "$rec"
  adb pull "/sdcard/lj_$key.mp4" "$OUT/$key.mp4" >/dev/null
  adb shell rm "/sdcard/lj_$key.mp4"
  echo "recorded $OUT/$key.mp4"
}

setup() {
  adb shell am force-stop "$PKG"
  adb shell am start -n "$PKG/.MainActivity" >/dev/null
  sleep 4
  tap "Dismiss" 1 exact || true  # the What's new chip
  # A session running at the last force-stop reopens on the map, already spoofing.
  tap "Map" 3 exact || true
  tap "Start location simulation" 3 exact || true
  # Jumping to a saved place zooms the map to street level, where movement shows.
  tap "open favorites" 1.5
  tap "Paris" 1.5
  tap "Set location" 3 exact
  adb shell am startservice -n "$PKG/com.locationjoystick.feature.widget.impl.FloatingWidgetService" >/dev/null 2>&1 || true
  sleep 2
  tap "Expand widget" 1
  tap "Show/hide joystick" 2
  tap "Collapse widget" 1
  fast_profile
}

# Movement reads in a 3.5 s scene only at bike speed. The speed cycle button keeps its
# state between runs and shows no label, so push the stick, read the speed chip, and
# cycle until it reads 10 km/h or more.
fast_profile() {
  local x y kmh i
  for i in 1 2 3; do
    read -r x y < <(center_of "Joystick" exact)
    adb shell input motionevent DOWN "$x" "$y"
    adb shell input motionevent MOVE "$x" $((y - 100))
    sleep 1
    adb shell uiautomator dump /sdcard/lj_speed.xml >/dev/null 2>&1
    kmh=$(adb shell cat /sdcard/lj_speed.xml | grep -o '[0-9.]* km/h' | head -1 | cut -d' ' -f1)
    adb shell input motionevent UP "$x" "$y"
    echo "joystick speed: ${kmh:-?} km/h"
    awk -v v="${kmh:-0}" 'BEGIN { exit !(v >= 10) }' && return 0
    tap "Expand widget" 1
    tap "Speed cycle" 1
    tap "Collapse widget" 1
  done
  echo "warning: no profile reached 10 km/h" >&2
}

XY=""
JX=0 JY=0
prep_joystick() { read -r JX JY < <(center_of "Joystick" exact); }
steer() {
  adb shell input motionevent DOWN "$JX" "$JY"
  for step in 1 2 3 4 5; do adb shell input motionevent MOVE "$JX" $((JY - 20 * step)); done
  sleep 2.4
  for step in 1 2 3 4 5; do adb shell input motionevent MOVE $((JX + 20 * step)) $((JY - 100 + 20 * step)); done
  sleep 2.2
  adb shell input motionevent UP "$JX" "$JY"
}

# A label lookup takes seconds while screenrecord runs, so each prep opens the second sheet
# once to measure its button, then closes it; the act only taps known positions.
XY2=""
prep_route() {
  tap "open routes" 1.5
  XY=$(center_of "Start route")
  adb shell input tap $XY; sleep 1.5
  XY2=$(center_of "Walk and start" exact)
  tap "Cancel" 1.5 exact
  tap "open routes" 1.5
}
replay() { adb shell input tap $XY; sleep 0.8; adb shell input tap $XY2; }

prep_widget() { XY=$(center_of "Expand widget"); }
widget() { adb shell input tap $XY; }

prep_favorites() {
  tap "open favorites" 1.5
  XY=$(center_of "London")
  adb shell input tap $XY; sleep 1.5
  XY2=$(center_of "Set location" exact)
  tap "Do nothing" 1.5 exact
  tap "open favorites" 1.5
}
favorites() { adb shell input tap $XY; sleep 0.8; adb shell input tap $XY2; }

setup
record joystick 6 prep_joystick steer
record route 6 prep_route replay
record widget 5 prep_widget widget
record favorites 6 prep_favorites favorites
adb shell am force-stop "$PKG"
echo "Now run ./render.sh"
