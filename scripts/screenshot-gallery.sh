#!/usr/bin/env bash
# screenshot-gallery.sh
#
# Captures wiki / Play Store gallery screenshots from a connected Android device.
# Re-run any time the app updates. Saves PNGs to ./screenshots/ (or --output DIR).
#
# Usage:
#   ./scripts/screenshot-gallery.sh
#   ./scripts/screenshot-gallery.sh --output /tmp/gallery
#   ./scripts/screenshot-gallery.sh --device emulator-5554
#   ./scripts/screenshot-gallery.sh --steps 16,17
#   ./scripts/screenshot-gallery.sh --steps 14-17
#   ./scripts/screenshot-gallery.sh --auto --steps 16-17
#   ./scripts/screenshot-gallery.sh --marketing-only   (no device needed — regenerates
#                                                        docs/wiki/screenshots/marketing/
#                                                        for every locale from existing
#                                                        screenshots)
#
# Prerequisites:
#   - adb in PATH, device connected with USB debugging on
#   - App installed and past onboarding (permissions granted)
#   - At least one saved route must exist in the app (required for step 10)
#
# Without --auto, the script pauses at the overlay screens (joystick + widget)
# and asks you to turn them on. Overlay shots are taken over the
# app IdleScreen so the app map does not show behind them.
#
# Android Demo Mode is enabled for the duration of the run so screenshots show
# a clean status bar (neutral clock, full battery/signal, no notifications).
# Demo mode exits automatically on completion or error.
#
# --steps allows running only specific step numbers:
#   --steps 16,17        (run steps 16 and 17 only)
#   --steps 14-17        (run steps 14, 15, 16, 17)
#   --steps 01,03,05     (run steps 1, 3, 5)
# Seeding (routes, favorites) always runs before the first selected step.
#
# Output files (32 canonical PNGs). Each file's number prefix is its step
# number, so --steps N writes N_*.png (step 19 runs out of order, see below):
#   01_idle, 02_map, 03_routes, 04_favorites (with a "Local spots" group), 05_settings,
#   06_map_routes_sheet, 07_map_favorites_sheet, 08_map_roaming_sheet,
#   09_route_creator, 10_route_detail, 11_map_picker,
#   12_qr_share,
#   13_joystick_overlay, 14_widget_overlay,
#   15_routes_add_button, 16_favorites_add_button,
#   17_group_sync, 18_debug_stats,
#   19_onboarding_mock_location, 26_onboarding_path_picker,
#   20_tap_to_walk_settings, 21_screen_access,
#   22_capture_coordinates, 23_map_paste_coordinates, 24_roaming_planting,
#   25_accessibility_disclosure, 27_favorites_history,
#   28_screen_helpers, 29_randomness_realism,
#   30_joystick_on_map, 31_widget_on_map, 32_draw_line
#
# 30 and 31 feed the Play gallery only: the wiki overlay shots (13, 14) sit over
# Home on purpose.
#
# --marketing-only: scripts/marketing-captions.json holds the gallery order, captions
# and font per locale, and scripts/marketing_assets.py the layout. English stays at
# the folder root because the wiki og:image tags point there. A new app locale needs
# a block in the JSON, and a native speaker checks its captions.
#
# `make preview-video` renders the Play video and the README preview.gif from
# scripts/preview-video/. Its footage (capture.sh) needs a device. The MP4 goes to
# YouTube by hand, so it stays out of git.
#
# --locale ko|ja|zh-CN|zh-TW|fr|es captures the Play gallery sources (06, 07, 08, 15, 17,
# 30, 31) in that app language into <output>/<locale>/, so each locale's gallery
# shows translated screens. Onboarding and seeding run in English first; then the
# per-app language is set and every tapped label is looked up in the app's own
# translations (scripts/localize_label.py). Switching the language mid-step does
# not work: it sends the app back to Home. `make screenshot-locales` runs every locale.
#
# 19_onboarding_mock_location ("Set as fake GPS app" onboarding step) is only
# captured on a genuinely fresh install — it's taken mid-onboarding, before
# mock_location is granted, inside the onboarding auto-complete branch above.
# 26_onboarding_path_picker (the last onboarding screen, Game setup) is captured
# in the same branch on a fresh install only. The branch then taps "Start using
# locationjoystick" to finish onboarding, with or without step 26 requested.
# If the app is already past onboarding when the script runs, that branch
# never executes and step 19 is silently skipped, no matter --steps. Run
# `make reinstall-on-phone` right before `make screenshot` to guarantee it.

set -euo pipefail

# ── Config ───────────────────────────────────────────────────────────────────

PACKAGE="com.locationjoystick.app"
ACTIVITY=".MainActivity"
OUTPUT_DIR="docs/wiki/screenshots"
ADB_DEVICE=""
AUTO=false
STEPS_FILTER=""  # Comma-separated or range, e.g. "16,17" or "14-17"
ENABLED_STEPS=" "  # Space-separated list of enabled step numbers (01 02 03 etc)
MARKETING_ONLY=false
LOCALE=""  # app language of a --locale pass
LOCALE_ACTIVE=false  # true once that language is applied; labels are English until then

# ── Arg parsing ──────────────────────────────────────────────────────────────

while [[ $# -gt 0 ]]; do
  case "$1" in
    --output)          OUTPUT_DIR="$2"; shift 2 ;;
    --device)          ADB_DEVICE="-s $2"; export ANDROID_SERIAL="$2"; shift 2 ;;
    --auto)            AUTO=true; shift ;;
    --steps)           STEPS_FILTER="$2"; shift 2 ;;
    --marketing-only)  MARKETING_ONLY=true; shift ;;
    --locale)          LOCALE="$2"; shift 2 ;;
    *) echo "Unknown arg: $1"; exit 1 ;;
  esac
done

# Parse --steps into a space-separated list of enabled step numbers
if [[ -n "$STEPS_FILTER" ]]; then
  ENABLED_STEPS=" "
  for part in $(echo "$STEPS_FILTER" | tr ',' '\n'); do
    if [[ "$part" =~ ^([0-9]+)-([0-9]+)$ ]]; then
      # Range: e.g. "14-17"
      start=$((10#${BASH_REMATCH[1]}))
      end=$((10#${BASH_REMATCH[2]}))
      for (( i=start; i<=end; i++ )); do
        step_num=$(printf "%02d" "$i")
        ENABLED_STEPS="${ENABLED_STEPS}${step_num} "
      done
    elif [[ "$part" =~ ^[0-9]+$ ]]; then
      # Single number: e.g. "16"
      step_num=$(printf "%02d" "$((10#$part))")
      ENABLED_STEPS="${ENABLED_STEPS}${step_num} "
    else
      echo "Invalid --steps format: $part (expected '16' or '14-17')"
      exit 1
    fi
  done
else
  # No filter: enable all steps (a locale pass: only the Play gallery sources)
  [[ -n "$LOCALE" ]] && ENABLED_STEPS=" 06 07 08 15 17 30 31 "
  [[ -z "$LOCALE" ]] && for i in $(seq 1 32); do ENABLED_STEPS="${ENABLED_STEPS}$(printf '%02d' "$i") "; done
fi

# Helper to check if a step should run (e.g. should_run_step "16")
should_run_step() {
  local step="$1"
  [[ "$ENABLED_STEPS" =~ " ${step} " ]]
}

ADB="adb $ADB_DEVICE"
[[ -n "$LOCALE" ]] && OUTPUT_DIR="$OUTPUT_DIR/$LOCALE"

# The on-screen form of an English label: itself, or its translation in a locale pass.
L() {
  if $LOCALE_ACTIVE; then python3 "$(dirname "$0")/localize_label.py" "$LOCALE" "$1"; else echo "$1"; fi
}

# ── Helpers ──────────────────────────────────────────────────────────────────

log()  { echo "▶ $*"; }
warn() { echo "⚠ $*"; }

# Dump UI hierarchy to a temp file and return its path.
ui_dump() {
  local tmp
  # macOS mktemp only substitutes a trailing XXXXXX — with ".xml" after it, the
  # whole template is used literally, so a leftover file from an earlier run
  # (or one this same run failed to clean up) makes every later call collide.
  rm -f /tmp/uidump.XXXXXX.xml
  tmp=$(mktemp /tmp/uidump.XXXXXX.xml)
  $ADB shell uiautomator dump /sdcard/uidump.xml >/dev/null 2>&1
  $ADB pull /sdcard/uidump.xml "$tmp" >/dev/null 2>&1
  echo "$tmp"
}

# Given UI dump file and a search term (matched against text= or content-desc=),
# echo the centre point as "X Y" of the first matching node.
# Uses [^>]* between the text match and bounds= to stay within one XML node
# (the uiautomator dump is a single line; [^>]* prevents crossing node boundaries).
bounds_of() {
  local dump="$1" term="$2"
  perl -lne '
    if (/(?:text|content-desc)="[^"]*'"${term}"'[^"]*"[^>]*bounds="\[(\d+),(\d+)\]\[(\d+),(\d+)\]"/i) {
      printf "%d %d\n", int(($1+$3)/2), int(($2+$4)/2);
      last;
    }
  ' "$dump" 2>/dev/null
}

# Is the switch on the row labelled "$1" currently checked? Echoes True or False.
switch_is_on() {
  local dump result
  dump=$(ui_dump)
  result=$(python3 -c '
import sys
data = open(sys.argv[1]).read()
idx = data.find(sys.argv[2])
# The row node holding the switch state wraps the label, so it precedes it.
i = data.rfind("checkable=\"true\"", 0, idx) if idx >= 0 else -1
print("checked=\"true\"" in data[i:i + 40] if i >= 0 else False)
' "$dump" "$1")
  rm -f "$dump"
  echo "$result"
}

# Tap the toggle switch on the same row as a label (settings rows place the
# label text and its Switch as separate nodes sharing one y-centre, with the
# switch always in the fixed right-hand column at x=970 — the label itself is
# not clickable, so tap_text's own bounds miss the switch entirely).
tap_switch_for() {
  local text="$1"
  local dump centre y
  dump=$(ui_dump)
  centre=$(bounds_of "$dump" "$text")
  rm -f "$dump"
  if [[ -z "$centre" ]]; then
    warn "Could not find row \"$text\" — skipping switch tap."
    return 1
  fi
  read -r _ y <<< "$centre"
  log "Tapping switch for \"$text\" at (970, $y)"
  $ADB shell input tap 970 "$y"
}

# Tap a UI element by its visible text or content-desc (case-insensitive substring).
tap_text() {
  local text; text=$(L "$1")
  local dump centre x y
  dump=$(ui_dump)
  centre=$(bounds_of "$dump" "$text")
  rm -f "$dump"
  if [[ -z "$centre" ]]; then
    warn "Could not find UI element containing \"$text\" — skipping tap."
    return 1
  fi
  read -r x y <<< "$centre"
  log "Tapping \"$text\" at ($x, $y)"
  $ADB shell input tap "$x" "$y"
}

# Tap a UI element whose text or content-desc is exactly the given string.
tap_text_exact() {
  local text; text=$(L "$1")
  local dump centre x y
  dump=$(ui_dump)
  centre=$(perl -lne '
    if (/(?:text|content-desc)="'"${text}"'"[^>]*bounds="\[(\d+),(\d+)\]\[(\d+),(\d+)\]"/i) {
      printf "%d %d\n", int(($1+$3)/2), int(($2+$4)/2);
      last;
    }
  ' "$dump" 2>/dev/null)
  rm -f "$dump"
  if [[ -z "$centre" ]]; then
    warn "Could not find UI element with exact text \"$text\" — skipping tap."
    return 1
  fi
  read -r x y <<< "$centre"
  log "Tapping \"$text\" (exact) at ($x, $y)"
  $ADB shell input tap "$x" "$y"
}

# Tap a UI element by text/content-desc, but only match nodes whose vertical
# centre is at or below min_y. Filters out closed-drawer items that remain in
# the semantics tree and would otherwise ambiguate IdleScreen card taps.
tap_text_below() {
  local text min_y="$2"; text=$(L "$1")
  local dump centre x y attempt
  # Launch is slow once the accessibility service is enabled; the first dump can miss the idle screen.
  for attempt in 1 2 3; do
    dump=$(ui_dump)
    centre=$(perl -lne '
      while (/(?:text|content-desc)="[^"]*'"${text}"'[^"]*"[^>]*bounds="\[(\d+),(\d+)\]\[(\d+),(\d+)\]"/gi) {
        my $cy = int(($2+$4)/2);
        next if $cy < '"${min_y}"';
        printf "%d %d\n", int(($1+$3)/2), $cy;
        last;
      }
    ' "$dump" 2>/dev/null)
    rm -f "$dump"
    [[ -n "$centre" ]] && break
    sleep 3
  done
  if [[ -z "$centre" ]]; then
    warn "Could not find \"$text\" below y=$min_y — skipping tap."
    return 1
  fi
  read -r x y <<< "$centre"
  log "Tapping \"$text\" at ($x, $y) [y≥$min_y filter]"
  $ADB shell input tap "$x" "$y"
}

# Press the hardware back button.
back() { $ADB shell input keyevent KEYCODE_BACK; }

# Tap the Nth (0-indexed) EditText on screen by top-to-bottom order. Used
# instead of tap_text on a field's hint label, since the hint disappears once
# a dialog field already holds a value from a prior seeding iteration.
tap_edit_field() {
  local index="$1"
  local dump centre x y
  dump=$(ui_dump)
  centre=$(perl -lne '
    push @b, [$1,$2,$3,$4] while /class="android\.widget\.EditText"[^>]*bounds="\[(\d+),(\d+)\]\[(\d+),(\d+)\]"/g;
    END {
      @b = sort { $a->[1] <=> $b->[1] } @b;
      my $n = '"${index}"';
      if (defined $b[$n]) {
        printf "%d %d\n", int(($b[$n][0]+$b[$n][2])/2), int(($b[$n][1]+$b[$n][3])/2);
      }
    }
  ' "$dump" 2>/dev/null)
  rm -f "$dump"
  if [[ -z "$centre" ]]; then
    warn "Could not find EditText #$index — skipping tap."
    return 1
  fi
  read -r x y <<< "$centre"
  log "Tapping EditText #$index at ($x, $y)"
  $ADB shell input tap "$x" "$y"
}

# Clear the focused text field by sending 80 backspace keypresses in one adb call.
# Needed when a dialog reopens with a field that retains its previous value
# (hint text disappears, so tap_text on the hint label fails to find the element).
clear_field() {
  local i keys=""
  for (( i=0; i<80; i++ )); do keys+="KEYCODE_DEL "; done
  $ADB shell input keyevent $keys
}

# Wait N seconds with a visible countdown.
wait_s() {
  local n="$1" msg="${2:-Waiting}" i
  for (( i=n; i>0; i-- )); do
    printf "\r  %s… %ds " "$msg" "$i"
    sleep 1
  done
  printf "\r%*s\r" 40 ""
}

# Swipe the current screen up until a row with this exact text is on screen.
# Returns 1 if not found after max swipes. A fixed swipe count overshoots on tall devices.
scroll_until_text() {
  local text="$1" max="${2:-8}" i dump found
  for (( i=0; i<max; i++ )); do
    dump=$(ui_dump)
    found=$(grep -c "text=\"$text\"" "$dump" || true)
    rm -f "$dump"
    (( found > 0 )) && return 0
    $ADB shell input swipe 540 1600 540 400 500
    wait_s 1 "Scrolling to $text"
  done
  return 1
}

# Enter Android Demo Mode: clean status bar (neutral clock, full battery/signal,
# no notifications) so screenshots don't leak personal phone information.
demo_mode_enter() {
  log "Entering demo mode (clean status bar)..."
  # Developer overlays (pointer location, touch dots) would be baked into every capture.
  $ADB shell settings put system pointer_location 0 2>/dev/null || true
  $ADB shell settings put system show_touches 0 2>/dev/null || true
  $ADB shell settings put global sysui_demo_allowed 1 2>/dev/null || true
  $ADB shell am broadcast -a com.android.systemui.demo \
    -e command enter >/dev/null 2>&1 || true
  $ADB shell am broadcast -a com.android.systemui.demo \
    -e command clock -e hhmm 1200 >/dev/null 2>&1 || true
  $ADB shell am broadcast -a com.android.systemui.demo \
    -e command battery -e level 100 -e plugged false >/dev/null 2>&1 || true
  $ADB shell am broadcast -a com.android.systemui.demo \
    -e command network -e mobile show -e level 4 -e datatype lte \
    -e wifi show -e level 4 >/dev/null 2>&1 || true
  $ADB shell am broadcast -a com.android.systemui.demo \
    -e command notifications -e visible false >/dev/null 2>&1 || true
}

# Exit Android Demo Mode and restore the real status bar.
demo_mode_exit() {
  $ADB shell am broadcast -a com.android.systemui.demo \
    -e command exit >/dev/null 2>&1 || true
  # A locale pass leaves the app in the system language, whatever stopped it.
  [[ -z "$LOCALE" ]] || $ADB shell cmd locale set-app-locales "$PACKAGE" --locales "" >/dev/null 2>&1 || true
  log "Demo mode exited"
}

# Re-save a PNG over 1 MB as a 256-colour palette PNG (flat UI shots survive;
# lossless optimize alone only gets ~2.0 MB down). Needs Pillow; never fails the run.
shrink_png() {
  local f="$1"
  [[ "$(wc -c < "$f")" -le 1048576 ]] || python3 -c '
import sys
from PIL import Image
f = sys.argv[1]
Image.open(f).convert("RGB").quantize(256).save(f, optimize=True)
' "$f" >/dev/null 2>&1 || true
}

# Capture screen and pull to OUTPUT_DIR/<name>.png (idempotent overwrite).
screenshot() {
  local name="$1"
  local dest="$OUTPUT_DIR/${name}.png"
  log "Capturing → $dest"
  $ADB exec-out screencap -p > "$dest"
  shrink_png "$dest"
  echo "  Saved: $dest"
}

# Pause and wait for the user to perform a manual step.
pause_for_user() {
  local msg="$1"
  echo ""
  echo "━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━"
  echo "  MANUAL STEP:"
  echo "  $msg"
  echo "━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━"
  read -rp "  Press ENTER when ready..."
  echo ""
}

# Ensure routes exist in the list. If empty, navigate to the creator and create
# two seed routes so list screenshots and route detail are non-empty.
seed_route_if_needed() {
  log "Checking if routes exist..."
  wait_s 2 "Routes list settling"
  local dump
  dump=$(ui_dump)
  if grep -q 'Menu' "$dump" 2>/dev/null; then
    rm -f "$dump"
    log "Routes found — no seeding needed."
    return 0
  fi
  rm -f "$dump"
  log "No routes — creating seed routes..."
  local cx=$(( SCREEN_W / 2 ))
  # Distinct waypoint layouts per route so seeded routes don't look identical.
  local -a route_names=("Morning Walk" "City Loop")
  local -a route_wp1_dx=(0 -80)
  local -a route_wp1_y=(35 30)
  local -a route_wp2_dx=(60 100)
  local -a route_wp2_y=(55 50)
  local -a route_wp3_dx=(0 -40)
  local -a route_wp3_y=(45 65)
  for i in "${!route_names[@]}"; do
    local name="${route_names[$i]}"
    go_idle
    tap_text_below "Routes" "$CARD_Y_MIN"
    wait_s 2 "Routes loading"
    tap_text "Add route"
    wait_s 1 "Add menu opening"
    tap_text "Draw on map"
    wait_s 4 "Route creator loading"
    # Need ≥2 waypoints before Save FAB appears.
    $ADB shell input tap "$(( cx + route_wp1_dx[i] ))" "$(( SCREEN_H * route_wp1_y[i] / 100 ))"
    wait_s 2 "Placing waypoint 1"
    $ADB shell input tap "$(( cx + route_wp2_dx[i] ))" "$(( SCREEN_H * route_wp2_y[i] / 100 ))"
    wait_s 2 "Placing waypoint 2"
    $ADB shell input tap "$(( cx + route_wp3_dx[i] ))" "$(( SCREEN_H * route_wp3_y[i] / 100 ))"
    wait_s 2 "Placing waypoint 3"
    tap_text "Save route"
    wait_s 1 "Save dialog opening"
    $ADB shell input text "${name// /%s}"
    wait_s 1
    tap_text_exact "Save"
    wait_s 2 "Saving route"
  done
  go_idle
  tap_text_below "Routes" "$CARD_Y_MIN"
  wait_s 2 "Routes loading"
}

# Ensure favorites exist in the list. If empty, add three named locations via
# the coordinates dialog so list screenshots are non-empty.
seed_favorites_if_needed() {
  log "Checking if favorites exist..."
  wait_s 2 "Favorites list settling"
  local dump
  dump=$(ui_dump)
  # Favorite list items expose "More options" overflow buttons in the UI tree.
  if grep -q 'More options\|Walk to\|Teleport to' "$dump" 2>/dev/null; then
    rm -f "$dump"
    log "Favorites found — no seeding needed."
    return 0
  fi
  rm -f "$dump"
  log "No favorites — creating seed favorites..."
  local -a fav_names=("Tokyo" "Paris" "London")
  local -a fav_lats=("35.6762" "48.8566" "51.5074")
  local -a fav_lons=("139.6503" "2.3522" "-0.1278")
  for i in "${!fav_names[@]}"; do
    # Navigate fresh to Favorites each iteration so dialog always opens with empty fields.
    go_idle
    tap_text_below "Favorites" "$CARD_Y_MIN"
    wait_s 2 "Favorites loading"
    tap_text "Add favorite"
    wait_s 1 "Add menu opening"
    tap_text "from coordinates"
    wait_s 1 "Dialog opening"
    tap_edit_field 0
    wait_s 1
    clear_field
    $ADB shell input text "${fav_names[$i]}"
    wait_s 1
    tap_edit_field 1
    wait_s 1
    clear_field
    $ADB shell input text "${fav_lats[$i]}"
    wait_s 1
    tap_edit_field 2
    wait_s 1
    clear_field
    $ADB shell input text "${fav_lons[$i]}"
    wait_s 1
    tap_text_exact "Save"
    wait_s 2 "Saving favorite"
  done
}

# Put the first favorite into a "Local spots" group so the Favorites screen and
# the map favorites sheet (04, 07, 16) show a group header above the rest. Expects
# the Favorites screen to be open. No-op when the group already exists.
group_seed_favorite_if_needed() {
  local dump
  dump=$(ui_dump)
  if grep -q 'Local spots' "$dump" 2>/dev/null; then
    rm -f "$dump"
    log "Favorites group found — no grouping needed."
    return 0
  fi
  rm -f "$dump"
  log "Grouping first favorite under \"Local spots\"..."
  tap_text "More options" || return 0
  wait_s 1 "Menu opening"
  tap_text "Move to group" || return 0
  wait_s 1 "Dialog opening"
  tap_edit_field 0
  wait_s 1
  $ADB shell input text "Local%sspots"
  wait_s 1
  tap_text_exact "Create and move"
  wait_s 2 "Grouping favorite"
}

# Start MockLocationService via direct intent (ACTION_START with default coords).
start_mock_location() {
  log "Starting location simulation..."
  $ADB shell am start-foreground-service \
    -n "${PACKAGE}/com.locationjoystick.core.location.MockLocationService" \
    -a "com.locationjoystick.core.location.ACTION_START" 2>/dev/null || true
  wait_s 2 "Starting simulation"
}

# Start JoystickOverlayService and show overlay immediately via EXTRA_SHOW_OVERLAY.
start_joystick_overlay() {
  log "Starting joystick overlay..."
  $ADB shell am startservice \
    -n "${PACKAGE}/com.locationjoystick.feature.joystick.impl.JoystickOverlayService" \
    --ez extra_show_overlay true 2>/dev/null || true
  wait_s 3 "Joystick overlay appearing"
  # Verify service is running via dumpsys
  local attempts=0
  while ! $ADB shell dumpsys window windows 2>/dev/null | grep -q "JoystickOverlayService"; do
    if (( ++attempts > 3 )); then
      warn "Joystick overlay service failed to start after 3 retries"
      return 1
    fi
    wait_s 1 "Retrying joystick startup"
  done
}

# Tap an overlay button by content-desc substring. Plain `uiautomator dump` only
# sees the focused app window; --windows also lists overlay windows, and their
# on-screen position shifts (the panel clamps to the screen edge), so pixel math drifts.
tap_overlay() {
  local desc centre x y; desc=$(L "$1"); desc="${desc//\//\\/}"
  $ADB shell uiautomator dump --windows /sdcard/uidump_w.xml >/dev/null 2>&1
  centre=$($ADB shell cat /sdcard/uidump_w.xml | perl -lne '
    while (/<node [^>]*content-desc="[^"]*'"${desc}"'[^"]*"[^>]*bounds="\[(\d+),(\d+)\]\[(\d+),(\d+)\]"/g) {
      printf "%d %d\n", int(($1+$3)/2), int(($2+$4)/2);
      last;
    }
  ')
  if [[ -z "$centre" ]]; then
    warn "Could not find overlay button \"$desc\" — skipping tap."
    return 1
  fi
  read -r x y <<< "$centre"
  log "Tapping overlay \"$desc\" at ($x, $y)"
  $ADB shell input tap "$x" "$y"
}

# Show joystick via widget panel toggle.
# EXTRA_SHOW_OVERLAY via am startservice is unreliable when the service is already
# running (the extra is not re-delivered). The correct flow is:
#   1. Start FloatingWidgetService (collapsed FAB appears)
#   2. Tap the master FAB to expand the panel
#   3. Tap the joystick toggle
show_joystick_via_widget() {
  log "Starting widget service and toggling joystick..."
  $ADB shell am startservice \
    -n "${PACKAGE}/com.locationjoystick.feature.widget.impl.FloatingWidgetService" 2>/dev/null || true
  wait_s 2 "Widget overlay appearing"
  tap_overlay "Expand widget"
  wait_s 1 "Panel expanding"
  tap_overlay "Show/hide joystick"
  wait_s 2 "Joystick appearing"
}

# Toggle the widget panel (the master FAB is "Collapse widget" when open, "Expand widget" when closed).
collapse_widget_panel() {
  tap_overlay "Collapse widget" || tap_overlay "Expand widget"
  wait_s 1 "Panel toggling"
}

# Generate the Play Store marketing assets (feature graphic + 8-image gallery per
# locale) from the current docs/wiki/screenshots/*.png. Layout lives in
# scripts/marketing_assets.py; order, captions and fonts in scripts/marketing-captions.json.
generate_marketing_variants() {
  log "Generating Play Store marketing assets..."
  if ! python3 -c "import PIL" >/dev/null 2>&1; then
    warn "Pillow not installed — skipping marketing assets."
    warn "Install with: python3 -m pip install --user --break-system-packages Pillow"
    return 0
  fi
  python3 "$(dirname "$0")/marketing_assets.py"
}

# Expand the widget panel (master FAB reads 'Expand widget' when closed).
expand_widget_panel() {
  tap_overlay "Expand widget"
  wait_s 1 "Panel expanding"
}

# Stop JoystickOverlayService (removes the overlay).
stop_joystick_overlay() {
  log "Stopping joystick overlay..."
  $ADB shell am stopservice \
    -n "${PACKAGE}/com.locationjoystick.feature.joystick.impl.JoystickOverlayService" 2>/dev/null || true
  wait_s 1 "Stopping joystick"
}

# Start FloatingWidgetService (showOverlayOnStart=true, shows immediately).
start_widget_overlay() {
  log "Starting widget overlay..."
  $ADB shell am startservice \
    -n "${PACKAGE}/com.locationjoystick.feature.widget.impl.FloatingWidgetService" 2>/dev/null || true
  wait_s 3 "Widget overlay appearing"
  # Verify service is running via dumpsys
  local attempts=0
  while ! $ADB shell dumpsys window windows 2>/dev/null | grep -q "FloatingWidgetService"; do
    if (( ++attempts > 3 )); then
      warn "Widget overlay service failed to start after 3 retries"
      return 1
    fi
    wait_s 1 "Retrying widget startup"
  done
}

# Force-stop and restart the app to guarantee a clean IdleScreen landing.
# --activity-single-top only redelivers the intent; the Compose nav stack stays
# wherever it was. Force-stop is the only reliable way to reset it.
go_idle() {
  log "Returning to IdleScreen..."
  $ADB shell am force-stop "$PACKAGE"
  sleep 1
  $ADB shell am start -n "${PACKAGE}/${ACTIVITY}" >/dev/null
  wait_s 4 "App starting"
  # A session running at kill time is restored on launch and opens the map, not the idle hub.
  # Relaunching would restore it again, so stop it and go Home instead.
  local stop_dump restored=false
  stop_dump=$(ui_dump)
  grep -qE "(text|content-desc)=\"$(L Stop)\"" "$stop_dump" && restored=true
  rm -f "$stop_dump"
  if $restored && tap_text_exact "Stop"; then
    wait_s 3 "Stopping restored session"
    # The restored map is the nav root, so back would leave the app; use the drawer.
    local dump; dump=$(ui_dump)
    if ! grep -q "$(L 'Replay saved routes')" "$dump"; then
      tap_text "Open navigation menu"
      wait_s 1 "Drawer opening"
      tap_text_exact "Home"
      wait_s 2 "Home loading"
    fi
    rm -f "$dump"
  fi
  # The What's new chip would show in every capture; closing it acknowledges the version for good.
  tap_text_exact "Dismiss" >/dev/null &&wait_s 1 "Chip closing" || true
}

# Grant the Tap to Walk accessibility service over adb (test device only).
# The force-stop in go_idle clears the grant, so call this after go_idle.
# Appends to enabled_accessibility_services so other services stay enabled.
grant_tap_to_walk_accessibility() {
  local svc="${PACKAGE}/com.locationjoystick.feature.widget.impl.ScreenAccessibilityService"
  local current attempt
  # The force-stop clears the grant asynchronously, so a list read right after it can still show the
  # service; trust only the bound-service check and re-grant until it holds.
  for attempt in 1 2 3 4 5; do
    current=$($ADB shell settings get secure enabled_accessibility_services | tr -d '\r')
    if [[ -z "$current" || "$current" == "null" ]]; then
      $ADB shell settings put secure enabled_accessibility_services "$svc"
    elif [[ ":$current:" != *":$svc:"* ]]; then
      $ADB shell settings put secure enabled_accessibility_services "$current:$svc"
    fi
    $ADB shell settings put secure accessibility_enabled 1
    sleep 2
    $ADB shell dumpsys accessibility | grep -q "locationjoystick screen helper" && break
  done
}

# Back out to IdleScreen without killing the app: go_idle's force-stop would
# also kill the overlay services the caller is about to photograph.
go_idle_keep_overlays() {
  log "Backing out to IdleScreen (overlays stay up)..."
  local i dump
  for (( i=0; i<4; i++ )); do
    dump=$(ui_dump)
    # Widget buttons and the closed map drawer reuse the card titles, so match a card description.
    if grep -q "$(L 'Replay saved routes')" "$dump"; then
      rm -f "$dump"
      break
    fi
    rm -f "$dump"
    back
    wait_s 2 "Backing out"
  done
}

# Set an App Features checkbox (Settings → Menus) to on/off, by the checkbox's
# content-desc ("<Feature> on map" / "<Feature> on widget"). Idempotent: the
# checkbox is a toggle, so a blind tap would disable an already-enabled feature.
set_app_feature() {
  local cd="$1" want="$2" dump state
  go_idle
  tap_text_below "Settings" "$CARD_Y_MIN"
  wait_s 2 "Settings loading"
  tap_text "Menus"
  wait_s 2 "Menus loading"
  for _ in 1 2 3 4 5; do
    dump=$(ui_dump)
    # Only accept a row fully above the gesture-nav strip; a tap on the clipped bottom row is swallowed.
    state=$(perl -lne 'print $1 if /content-desc="'"$cd"'"[^>]*checked="(true|false)"[^>]*bounds="\[\d+,\d+\]\[\d+,(\d+)\]"/i && $2 < '"$(( SCREEN_H * 90 / 100 ))"'; ' "$dump" | head -1)
    rm -f "$dump"
    [[ -n "$state" ]] && break
    $ADB shell input swipe 540 1600 540 900
    wait_s 1 "Scrolling to App Features"
  done
  if [[ -z "$state" ]]; then
    warn "Could not find feature checkbox \"$cd\" — skipping."
    return 1
  fi
  if [[ "$state" != "$want" ]]; then
    tap_text "$cd"
    wait_s 2 "Setting \"$cd\" to $want"
  fi
}

# ── Marketing-only mode: skip device entirely ─────────────────────────────────

if [[ "$MARKETING_ONLY" == true ]]; then
  mkdir -p "$OUTPUT_DIR"
  generate_marketing_variants
  exit 0
fi

# ── Setup ────────────────────────────────────────────────────────────────────

mkdir -p "$OUTPUT_DIR"

log "Checking device..."
if ! $ADB devices | grep -q "device$"; then
  echo "Error: no device found. Connect a device or pass --device <serial>."
  exit 1
fi
if [[ -z "$ADB_DEVICE" && -z "${ANDROID_SERIAL:-}" && $($ADB devices | grep -c "device$") -gt 1 ]]; then
  echo "Error: several devices attached. Pick one with --device <serial>:"
  $ADB devices | grep "device$"
  exit 1
fi

DEVICE_MODEL=$($ADB shell getprop ro.product.model | tr -d '\r')
SCREEN_SIZE=$($ADB shell wm size | awk '{print $NF}')
log "Device: $DEVICE_MODEL ($SCREEN_SIZE)"

# A locked screen yields a keyguard UI dump, so no later step finds app text.
if $ADB shell dumpsys window | grep -q "isKeyguardShowing=true\|mDreamingLockscreen=true"; then
  log "Screen locked — waking and swiping to unlock..."
  $ADB shell input keyevent KEYCODE_WAKEUP
  sleep 1
  $ADB shell input swipe $(( ${SCREEN_SIZE%x*} / 2 )) $(( ${SCREEN_SIZE#*x} * 95 / 100 )) $(( ${SCREEN_SIZE%x*} / 2 )) $(( ${SCREEN_SIZE#*x} / 20 )) 400
  sleep 2
fi

demo_mode_enter
trap demo_mode_exit EXIT

# An install over an old build keeps its data and its version, so start from this commit with no data.
log "Reinstalling the debug APK from this commit..."
$ADB uninstall "$PACKAGE" >/dev/null 2>&1 || true
./gradlew :app:installGithubDebug

# Screen height for Y-threshold disambiguation of IdleScreen card taps.
SCREEN_W=$(echo "$SCREEN_SIZE" | awk -F'x' '{print $1}')
SCREEN_H=$(echo "$SCREEN_SIZE" | awk -F'x' '{print $2}')
# IdleScreen cards live roughly in the bottom 70% of the display.
CARD_Y_MIN=$(( SCREEN_H * 30 / 100 ))

# ── 1. Launch app ────────────────────────────────────────────────────────────

log "Launching app (force-stop to clear any saved nav state)..."
$ADB shell am force-stop "$PACKAGE"
sleep 1
$ADB shell am start -n "${PACKAGE}/${ACTIVITY}" >/dev/null
wait_s 4 "App launching"

dump=$(ui_dump)
if grep -qi "onboarding\|Welcome\|grant\|permission\|Accessibility" "$dump" 2>/dev/null; then
  rm -f "$dump"
  if $AUTO; then
    log "App appears to be on onboarding screen — completing via adb..."
    # Grant location + overlay only — mock_location stays ungranted for now so
    # the app lands on the "Set as fake GPS app" step below, letting step 19
    # capture it before the flow completes.
    $ADB shell pm grant "$PACKAGE" android.permission.ACCESS_FINE_LOCATION 2>/dev/null || true
    $ADB shell pm grant "$PACKAGE" android.permission.ACCESS_COARSE_LOCATION 2>/dev/null || true
    $ADB shell appops set "$PACKAGE" SYSTEM_ALERT_WINDOW allow 2>/dev/null || true
    log "Location + overlay granted. Restarting app..."
    $ADB shell am force-stop "$PACKAGE"
    sleep 1
    $ADB shell am start -n "${PACKAGE}/${ACTIVITY}" >/dev/null
    wait_s 3 "App starting"
    # Dismiss notification permission dialog — "Allow" is on the right side.
    if ! tap_text_exact "Allow" 2>/dev/null; then
      allow_x=$(( SCREEN_W * 65 / 100 ))
      allow_y=$(( SCREEN_H * 60 / 100 ))
      log "Allow button not found in UI tree — tapping at ($allow_x, $allow_y)"
      $ADB shell input tap "$allow_x" "$allow_y"
    fi
    wait_s 2 "Dialog dismissing"
    # A fresh install opens the Accessibility disclosure over the permission screen; Decline reveals it.
    tap_text_exact "Decline" 2>/dev/null || log "No Accessibility disclosure shown (choice already stored)"
    wait_s 1 "Disclosure dismissing"

    if should_run_step "19"; then
      log "=== 19 ONBOARDING MOCK LOCATION ==="
      screenshot "19_onboarding_mock_location"
    fi

    $ADB shell appops set "$PACKAGE" android:mock_location allow 2>/dev/null || true
    log "Mock location granted. Restarting app..."
    $ADB shell am force-stop "$PACKAGE"
    sleep 1
    $ADB shell am start -n "${PACKAGE}/${ACTIVITY}" >/dev/null
    wait_s 3 "App starting"

    # The restart lands on permission screen 1; its Continue button opens the path picker.
    tap_text_exact "Continue" 2>/dev/null || log "Continue button not found; the check below will catch it"
    wait_s 2 "Opening path picker"

    if should_run_step "26"; then
      log "=== 26 ONBOARDING PATH PICKER ==="
      screenshot "26_onboarding_path_picker"
    fi
    # The path picker is the last onboarding screen; finish it with its button.
    tap_text_exact "Start using locationjoystick" 2>/dev/null || log "Start button not found; the check below will catch it"
    wait_s 3 "Finishing onboarding"

    # Verify onboarding is past
    dump=$(ui_dump)
    if grep -qi "onboarding\|Welcome\|grant\|permission" "$dump" 2>/dev/null; then
      rm -f "$dump"
      echo ""
      echo "Error: Auto-onboarding failed — still on onboarding screen."
      echo "Complete onboarding manually then re-run."
      exit 1
    fi
    rm -f "$dump"
    log "Onboarding auto-completed successfully."
  else
    echo ""
    echo "Error: App appears to be on the onboarding screen."
    echo "Complete onboarding (grant permissions, enable mock location) then re-run."
    exit 1
  fi
fi
rm -f "$dump"

# ── Seed data (--auto only) ───────────────────────────────────────────────────
# Routes and favorites must be non-empty before capturing list screenshots (03,
# 04, 06, 07) and the route detail (10). Seed them once up front so every
# subsequent step sees populated lists.

if $AUTO; then
  log "=== SEEDING ROUTES ==="
  go_idle
  tap_text_below "Routes" "$CARD_Y_MIN"
  wait_s 2 "Routes loading"
  seed_route_if_needed

  log "=== SEEDING FAVORITES ==="
  go_idle
  tap_text_below "Favorites" "$CARD_Y_MIN"
  wait_s 2 "Favorites loading"
  seed_favorites_if_needed
  group_seed_favorite_if_needed
fi

if [[ -n "$LOCALE" ]]; then
  log "Switching the app language to $LOCALE..."
  $ADB shell cmd locale set-app-locales "$PACKAGE" --locales "$LOCALE"
  LOCALE_ACTIVE=true
  wait_s 3 "App restarting in $LOCALE"
fi

# ── 01. IdleScreen ───────────────────────────────────────────────────────────

if should_run_step "01"; then
  log "=== 01 IDLE ==="
  go_idle
  screenshot "01_idle"
fi

# ── 02. Map screen ───────────────────────────────────────────────────────────

if should_run_step "02"; then
  log "=== 02 MAP ==="
  # Y-min filter prevents matching the closed drawer "Map" item in the semantics tree.
  tap_text_below "Map" "$CARD_Y_MIN"
  wait_s 3 "Map loading"
  # Start spoofing so the map screenshot shows the running state (stop button visible).
  # content-desc is "Start location simulation" — "location simulation" is a reliable substring.
  tap_text "location simulation"
  wait_s 3 "Starting simulation"
  screenshot "02_map"
fi

# ── 03. Routes screen ────────────────────────────────────────────────────────

if should_run_step "03"; then
  log "=== 03 ROUTES ==="
  go_idle
  tap_text_below "Routes" "$CARD_Y_MIN"
  wait_s 2 "Routes loading"
  screenshot "03_routes"
fi

# ── 04. Favorites screen ─────────────────────────────────────────────────────

if should_run_step "04"; then
  log "=== 04 FAVORITES ==="
  go_idle
  tap_text_below "Favorites" "$CARD_Y_MIN"
  wait_s 2 "Favorites loading"
  screenshot "04_favorites"
fi

# ── 05. Settings screen ──────────────────────────────────────────────────────

if should_run_step "05"; then
  log "=== 05 SETTINGS ==="
  go_idle
  tap_text_below "Settings" "$CARD_Y_MIN"
  wait_s 2 "Settings loading"
  # Scroll to top to show the Settings landing page with all section headers visible
  $ADB shell input swipe 540 400 540 1200
  wait_s 1 "Scrolling to top"
  screenshot "05_settings"
fi

# ── 06. Map → Routes bottom sheet ────────────────────────────────────────────

if should_run_step "06"; then
  log "=== 06 MAP ROUTES SHEET ==="
  go_idle
  tap_text_below "Map" "$CARD_Y_MIN"
  wait_s 3 "Map loading"
  # Use content-desc of the FAB, not the bare label "Routes" which would match the drawer.
  tap_text "open routes"
  wait_s 2 "Routes sheet opening"
  screenshot "06_map_routes_sheet"
  back
  wait_s 1 "Dismissing sheet"
fi

# ── 07. Map → Favorites bottom sheet ─────────────────────────────────────────

if should_run_step "07"; then
  log "=== 07 MAP FAVORITES SHEET ==="
  tap_text "open favorites"
  wait_s 2 "Favorites sheet opening"
  screenshot "07_map_favorites_sheet"
  back
  wait_s 1 "Dismissing sheet"
fi

# ── 08. Map → Roaming bottom sheet ───────────────────────────────────────────

if should_run_step "08"; then
  log "=== 08 MAP ROAMING SHEET ==="
  tap_text "start roaming"
  wait_s 2 "Roaming sheet opening"
  screenshot "08_map_roaming_sheet"
  back
  wait_s 1 "Dismissing sheet"
fi

# ── 09. Route creator ────────────────────────────────────────────────────────

if should_run_step "09"; then
  log "=== 09 ROUTE CREATOR ==="
  go_idle
  tap_text_below "Routes" "$CARD_Y_MIN"
  wait_s 2 "Routes loading"
  tap_text "Add route"
  wait_s 1 "Add menu opening"
  tap_text "Draw on map"
  wait_s 3 "Route creator loading"
  screenshot "09_route_creator"
  back
  wait_s 1 "Returning to Routes"
fi

# ── 10. Route detail ─────────────────────────────────────────────────────────

if should_run_step "10"; then
  log "=== 10 ROUTE DETAIL ==="
  if $AUTO; then
    seed_route_if_needed
  else
    pause_for_user "Ensure at least one route exists in the Routes list, then press ENTER."
  fi
  # Open the overflow menu on the first visible route and tap Edit.
  # tap_text_below filters out the TopAppBar hamburger which shares content-desc "Menu".
  tap_text_below "Menu" 230
  wait_s 1 "Menu opening"
  tap_text "Edit"
  wait_s 2 "Route detail loading"
  screenshot "10_route_detail"
  back
  wait_s 1 "Returning to Routes"
fi

# ── 11. Map picker (from Favorites add flow) ──────────────────────────────────

if should_run_step "11"; then
  log "=== 11 MAP PICKER ==="
  go_idle
  tap_text_below "Favorites" "$CARD_Y_MIN"
  wait_s 2 "Favorites loading"
  tap_text "Add favorite"
  wait_s 1 "Add menu opening"
  tap_text "from map"
  wait_s 3 "Map picker loading"
  screenshot "11_map_picker"
  back
  wait_s 1 "Returning to Favorites"
fi

# ── 12. QR share dialog ──────────────────────────────────────────────────────

if should_run_step "12"; then
  log "=== 12 QR SHARE ==="
  go_idle
  tap_text_below "Settings" "$CARD_Y_MIN"
  wait_s 2 "Settings loading"
  # The hub is taller than the screen, so Backup is below the fold.
  scroll_until_text "Backup and transfer" || true
  tap_text "Backup and transfer"
  wait_s 1 "Backup screen opening"
  tap_text "Export via QR code"
  wait_s 2 "QR share dialog opening"
  # Dialog opens on a loading state ("Starting local export server…") until the
  # local HTTP server + NSD advertising are up — poll until the QR image replaces it.
  for _ in 1 2 3 4 5; do
    dump=$(ui_dump)
    ready=$(grep -c 'Export QR code' "$dump" || true)
    rm -f "$dump"
    (( ready > 0 )) && break
    wait_s 1 "Waiting for QR server to start"
  done
  screenshot "12_qr_share"
  back
  wait_s 1 "Dismissing QR dialog"
fi

# ── 13. Joystick overlay ─────────────────────────────────────────────────────

if should_run_step "13"; then
  log "=== 13 JOYSTICK OVERLAY ==="
  if $AUTO; then
    go_idle
    tap_text_below "Map" "$CARD_Y_MIN"
    wait_s 3 "Map loading"
    # Start spoofing first — required for JoystickOverlayService to bind correctly.
    # content-desc is "Start location simulation"; "location simulation" is a safe substring.
    tap_text "location simulation"
    wait_s 3 "Starting simulation"
    # Show joystick via widget panel toggle (EXTRA_SHOW_OVERLAY via am startservice is
    # unreliable when the service is already running — the extra is not re-delivered).
    show_joystick_via_widget
    # Collapse the widget panel so the joystick is the focus of the screenshot.
    collapse_widget_panel
  else
    pause_for_user "Start mock location then enable the Floating Joystick.
    The joystick overlay should be visible on screen before you press ENTER.
    Tip: Map screen → start spoofing → enable joystick from widget or drawer."
  fi
  go_idle_keep_overlays
  screenshot "13_joystick_overlay"
fi

# ── 14. Floating widget ──────────────────────────────────────────────────────

if should_run_step "14"; then
  log "=== 14 FLOATING WIDGET ==="
  if $AUTO; then
    # Widget service already running; expand the panel for the screenshot.
    expand_widget_panel
  else
    pause_for_user "Dismiss the joystick (if open) and enable the Floating Widget instead.
    The widget bubble should be visible on screen before you press ENTER."
  fi
  go_idle_keep_overlays
  screenshot "14_widget_overlay"
fi

# ── 15. Routes add button (FAB) ───────────────────────────────────────────────

if should_run_step "15"; then
  log "=== 15 ROUTES ADD BUTTON ==="
  go_idle
  tap_text_below "Routes" "$CARD_Y_MIN"
  wait_s 2 "Routes loading"
  tap_text "Add route"
  wait_s 1 "Add menu opening"
  screenshot "15_routes_add_button"
fi

# ── 16. Favorites add button (FAB) ────────────────────────────────────────────

if should_run_step "16"; then
  log "=== 16 FAVORITES ADD BUTTON ==="
  go_idle
  tap_text_below "Favorites" "$CARD_Y_MIN"
  wait_s 2 "Favorites loading"
  tap_text "Add favorite"
  wait_s 1 "Add menu opening"
  screenshot "16_favorites_add_button"
fi

# ── 17. Group Sync screen ────────────────────────────────────────────────────

if should_run_step "17"; then
  log "=== 17 GROUP SYNC ==="
  go_idle
  tap_text_below "Group Sync" "$CARD_Y_MIN"
  wait_s 2 "Group Sync loading"
  screenshot "17_group_sync"
fi

# Set Settings → General → Debug stats to $1 (True|False). Idempotent: taps only on mismatch.
# Step 18 turns it on for its shot and back off afterwards so steps 13/14 never capture the stats block.
DEBUG_STATS_FLIPPED=0
set_debug_stats() {
  local want="$1"
  go_idle
  tap_text_below "Settings" "$CARD_Y_MIN"
  wait_s 2 "Settings loading"
  tap_text "General"
  wait_s 2 "General loading"
  # Debug section is last on the General page, well below the fold (Theme,
  # Map source, Place search, Teleport and walking, Hide the app, Other apps all come first) — keep
  # scrolling until the row actually appears.
  for _ in 1 2 3 4 5 6 7; do
    dump=$(ui_dump)
    # Row must clear the gesture-nav strip; a tap on the clipped bottom row is swallowed.
    found=$(perl -lne 'print 1 if /text="Debug stats"[^>]*bounds="\[\d+,\d+\]\[\d+,(\d+)\]"/ && $1 < '"$(( SCREEN_H * 90 / 100 ))"'' "$dump" | head -1)
    rm -f "$dump"
    (( found > 0 )) && break
    $ADB shell input swipe 540 1800 540 400
    wait_s 1 "Scrolling to Debug section"
  done
  # The Debug stats switch is clipped out of the UI dump at the very bottom of
  # the page, so its state cannot be read back. Track the flip instead: assume
  # the setting ships off, flip it on for step 18, and flip back only if we did.
  if [[ "$want" == "True" && "$DEBUG_STATS_FLIPPED" == "0" ]] || [[ "$want" == "False" && "$DEBUG_STATS_FLIPPED" == "1" ]]; then
    tap_text "Debug stats"
    wait_s 2 "Setting debug stats to $want"
    if [[ "$want" == "True" ]]; then DEBUG_STATS_FLIPPED=1; else DEBUG_STATS_FLIPPED=0; fi
  else
    log "Debug stats already $want — skipping toggle tap."
  fi
  rm -f "$dump"
}

# ── 18. Debug stats (widget panel) ───────────────────────────────────────────

if should_run_step "18"; then
  log "=== 18 DEBUG STATS ==="
  if $AUTO; then
    set_debug_stats True
    go_idle
    tap_text_below "Map" "$CARD_Y_MIN"
    wait_s 3 "Map loading"
    tap_text "location simulation"
    wait_s 3 "Starting simulation"
    $ADB shell am startservice \
      -n "${PACKAGE}/com.locationjoystick.feature.widget.impl.FloatingWidgetService" 2>/dev/null || true
    # A freshly-started overlay window reports isReadyForDisplay/isVisible in
    # dumpsys well before it's actually first in line for touch dispatch — a
    # Best-effort, same as steps 13/14: overlay touch dispatch is flaky enough
    # (seen falling through to the map beneath even after an 8s+ settle and a
    # retry) that this may still need a manual re-run. If so: expand the
    # widget panel by hand with Debug stats enabled, spoofing active, then
    #   adb exec-out screencap -p > docs/wiki/screenshots/18_debug_stats.png
    attempts=0
    while (( attempts < 3 )); do
      wait_s 8 "Widget overlay settling"
      expand_widget_panel
      dump=$(ui_dump)
      if grep -q 'Move to this location' "$dump"; then
        rm -f "$dump"
        (( ++attempts ))
        warn "Tap fell through to the map (attempt $attempts/3) — dismissing and retrying."
        back
        wait_s 2 "Dismissing map sheet"
      else
        rm -f "$dump"
        break
      fi
    done
    wait_s 2 "Stats populating"
  else
    pause_for_user "Enable Settings → General → Debug → \"Debug stats\", start spoofing,
    then expand the floating widget panel so the live stats block is visible."
  fi
  go_idle_keep_overlays
  screenshot "18_debug_stats"
  if $AUTO; then set_debug_stats False; fi
fi

# ── 20. Settings → Screen helpers → Tap to Walk section ──

if should_run_step "20"; then
  log "=== 20 TAP TO WALK SETTINGS ==="
  go_idle
  tap_text_below "Settings" "$CARD_Y_MIN"
  wait_s 2 "Settings loading"
  tap_text "Screen helpers"
  wait_s 2 "Screen helpers loading"
  # Scroll until the row is on screen; a fixed swipe count overshoots on tall devices.
  for _ in 1 2 3 4 5 6 7 8; do
    dump=$(ui_dump)
    found=$(grep -c 'text="Enable Tap to Walk"' "$dump" || true)
    rm -f "$dump"
    (( found > 0 )) && break
    $ADB shell input swipe 540 1600 540 400 500
    wait_s 1 "Scrolling to Tap to Walk"
  done
  if [[ "$(switch_is_on "Enable Tap to Walk")" != "True" ]]; then
    tap_switch_for "Enable Tap to Walk"
    wait_s 1 "Warning dialog opening"
    # Button label is "Accept" when the Accessibility disclosure is unanswered
    # (API 30+), "Enable anyway" below API 30, and no dialog once it is answered.
    # Exact match: the disclosure body contains "Tap Accept to open…".
    dump=$(ui_dump)
    agree=$(grep -c 'text="Accept"' "$dump" || true)
    anyway=$(grep -c 'text="Enable anyway"' "$dump" || true)
    rm -f "$dump"
    if (( agree > 0 )); then
      tap_text_exact "Accept"
      # Accept opens Android's Accessibility settings; return to the app.
      wait_s 2 "Accessibility settings opening"
      back
      wait_s 2 "Returning to app"
    elif (( anyway > 0 )); then
      tap_text_exact "Enable anyway"
    fi
    wait_s 1 "Enabling Tap to Walk — Screen access section expanding"
  fi
  screenshot "20_tap_to_walk_settings"
fi

# ── 21. Settings → Screen helpers → Screen access section ──
# ScreenAccessSection renders below the Tap to Walk switch (API 30+ only)
# — off-screen in step 20's screenshot. Scroll further to capture the Game
# status block on its own.

if should_run_step "21"; then
  log "=== 21 SCREEN ACCESS ==="
  go_idle
  tap_text_below "Settings" "$CARD_Y_MIN"
  wait_s 2 "Settings loading"
  tap_text "Screen helpers"
  wait_s 2 "Screen helpers loading"
  for _ in 1 2 3 4 5 6 7 8; do
    dump=$(ui_dump)
    found=$(grep -c 'text="Screen access"' "$dump" || true)
    rm -f "$dump"
    (( found > 0 )) && break
    $ADB shell input swipe 540 1600 540 400 500
    wait_s 1 "Scrolling to Screen access"
  done
  screenshot "21_screen_access"
fi

# ── 22. Capture coordinates screen ───────────────────────────────────────────

if should_run_step "22"; then
  log "=== 22 CAPTURE COORDINATES ==="
  go_idle
  tap_text_below "Capture" "$CARD_Y_MIN"
  wait_s 2 "Capture loading"
  screenshot "22_capture_coordinates"
fi

# ── 23. Map → Paste coordinates sheet (two points → route actions) ───────────

if should_run_step "23"; then
  log "=== 23 MAP PASTE COORDINATES ==="
  # The paste FAB ships off, so it is not on the map until it is turned on here.
  set_app_feature "Paste coordinates on map" true
  go_idle
  tap_text_below "Map" "$CARD_Y_MIN"
  wait_s 3 "Map loading"
  tap_text "Paste coordinates"
  wait_s 2 "Paste sheet opening"
  tap_edit_field 0
  $ADB shell input text "35.6762,%s139.6503"
  $ADB shell input keyevent KEYCODE_ENTER
  $ADB shell input text "35.6895,%s139.6917"
  wait_s 1 "Parsing pasted points"
  # Keyboard covers the route options; hide it before capturing.
  back
  wait_s 1 "Dismissing keyboard"
  screenshot "23_map_paste_coordinates"
  back
  wait_s 1 "Dismissing sheet"
  set_app_feature "Paste coordinates on map" false
fi

# ── 24. Map → Roaming sheet, Planting mode ───────────────────────────────────

if should_run_step "24"; then
  log "=== 24 ROAMING PLANTING ==="
  go_idle
  tap_text_below "Map" "$CARD_Y_MIN"
  wait_s 3 "Map loading"
  tap_text "start roaming"
  wait_s 2 "Roaming sheet opening"
  tap_text_exact "Planting mode"
  wait_s 1 "Switching to Planting"
  screenshot "24_roaming_planting"
  back
  wait_s 1 "Dismissing sheet"
fi

# ── 25. Tap to Walk accessibility disclosure ─────────────────────────────────
# Play's Accessibility API policy is reviewed against this screen, so it needs
# its own shot. It only appears while the switch is off, so the switch is turned
# off first on a device that already has Tap to Walk enabled.

if should_run_step "25"; then
  log "=== 25 ACCESSIBILITY DISCLOSURE ==="
  # Step 20 (or an earlier run) leaves the choice "accepted", which skips the dialog.
  # The app caches the choice in memory, so the patch must land before go_idle starts it.
  # "declined" has the same length, so patching the stored value keeps the file valid.
  $ADB shell am force-stop "$PACKAGE"
  prefs=files/datastore/app_preferences.preferences_pb
  $ADB exec-out run-as "$PACKAGE" cat "$prefs" \
    | python3 -c 'import sys; k=b"accessibility_disclosure_choice\x12\x0a\x2a\x08"; sys.stdout.buffer.write(sys.stdin.buffer.read().replace(k+b"accepted", k+b"declined"))' \
    > "$TMPDIR/prefs.pb"
  $ADB shell run-as "$PACKAGE" sh -c "'cat > $prefs'" < "$TMPDIR/prefs.pb"
  rm -f "$TMPDIR/prefs.pb"
  # The running app caches the old choice; go_idle restarts it so it reads the patched file.
  go_idle
  tap_text_below "Settings" "$CARD_Y_MIN"
  wait_s 2 "Settings loading"
  tap_text "Screen helpers"
  wait_s 2 "Screen helpers loading"
  scroll_until_text "Enable Tap to Walk" || true
  if [[ "$(switch_is_on "Enable Tap to Walk")" == "True" ]]; then
    tap_switch_for "Enable Tap to Walk"
    wait_s 1 "Turning Tap to Walk off"
  fi
  tap_switch_for "Enable Tap to Walk"
  wait_s 2 "Disclosure opening"
  screenshot "25_accessibility_disclosure"
  # Decline leaves the feature off and records nothing, so the device keeps the
  # state it had before this step.
  tap_text_exact "Decline"
  wait_s 1 "Dismissing disclosure"
fi

# ── 27. Favorites → History sheet ────────────────────────────────────────────

if should_run_step "27"; then
  log "=== 27 FAVORITES HISTORY ==="
  go_idle
  tap_text_below "Favorites" "$CARD_Y_MIN"
  wait_s 2 "Favorites loading"
  # A row tap opens the target sheet; "Set location" does the teleport.
  for place in Tokyo Paris; do
    tap_text_exact "$place" || true
    wait_s 1 "Target sheet opening"
    tap_text_exact "Set location" || true
    wait_s 2 "Teleporting"
  done
  tap_text "History"
  wait_s 2 "History sheet opening"
  screenshot "27_favorites_history"
  back
  wait_s 1 "Dismissing sheet"
fi

# ── 28. Settings → Screen helpers page ───────────────────────────────────────

if should_run_step "28"; then
  log "=== 28 SCREEN HELPERS ==="
  go_idle
  tap_text_below "Settings" "$CARD_Y_MIN"
  wait_s 2 "Settings loading"
  tap_text "Screen helpers"
  wait_s 2 "Screen helpers loading"
  screenshot "28_screen_helpers"
fi

# ── 29. Settings → Randomness & realism page ─────────────────────────────────

if should_run_step "29"; then
  log "=== 29 RANDOMNESS REALISM ==="
  go_idle
  tap_text_below "Settings" "$CARD_Y_MIN"
  wait_s 2 "Settings loading"
  tap_text "Randomness"
  wait_s 2 "Randomness & realism loading"
  screenshot "29_randomness_realism"
fi

# ── 30. Joystick over the map (Play gallery only) ────────────────────────────

if should_run_step "30" || should_run_step "31"; then
  log "=== 30/31 OVERLAYS ON MAP ==="
  go_idle
  tap_text_below "Map" "$CARD_Y_MIN"
  wait_s 3 "Map loading"
  tap_text_exact "Start location simulation"
  wait_s 3 "Starting simulation"
  show_joystick_via_widget
  collapse_widget_panel
  if should_run_step "30"; then screenshot "30_joystick_on_map"; fi
fi

# ── 31. Widget expanded over the map (Play gallery only) ─────────────────────

if should_run_step "31"; then
  expand_widget_panel
  screenshot "31_widget_on_map"
  collapse_widget_panel
fi

# ── 32. Draw line: a drawn line and its action sheet ─────────────────────────

if should_run_step "32"; then
  log "=== 32 DRAW LINE ==="
  # The Draw line button ships off, so it is not on the map until it is turned on here.
  set_app_feature "Draw line on map" true
  go_idle
  tap_text_below "Map" "$CARD_Y_MIN"
  wait_s 3 "Map loading"
  tap_text "Draw a line on the map"
  wait_s 1 "Draw mode arming"
  # The preview line exists only while the finger is down, so hold the touch,
  # capture, then lift. A bent path of held MOVE events shows a real stroke.
  pts=(18,52 28,44 40,40 52,44 62,52 72,56 82,50 88,42)
  first=1
  for pt in "${pts[@]}"; do
    px=$(( SCREEN_W * ${pt%,*} / 100 )); py=$(( SCREEN_H * ${pt#*,} / 100 ))
    if (( first )); then $ADB shell input motionevent DOWN "$px" "$py"; first=0
    else $ADB shell input motionevent MOVE "$px" "$py"; fi
    sleep 0.15
  done
  screenshot "32_draw_line"
  $ADB shell input motionevent UP "$px" "$py"
  wait_s 2 "Draw sheet opening"
  back
  wait_s 1 "Dismissing sheet"
  set_app_feature "Draw line on map" false
fi

# ── Done ─────────────────────────────────────────────

demo_mode_exit
trap - EXIT

# Generate the Play Store marketing gallery (a locale pass leaves that to the English run)
[[ -n "$LOCALE" ]] || generate_marketing_variants

echo ""
echo "━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━"
echo "  Screenshots complete: $OUTPUT_DIR"
echo ""
ls -1 "$OUTPUT_DIR"/*.png 2>/dev/null | while read -r f; do
  SIZE=$(du -h "$f" | cut -f1)
  DIMS=$( sips -g pixelWidth -g pixelHeight "$f" 2>/dev/null \
    | awk '/pixelWidth/{w=$2} /pixelHeight/{h=$2} END{print w"x"h}' \
    || echo "?" )
  printf "  %-35s  %s  %s\n" "$(basename "$f")" "$DIMS" "$SIZE"
done
echo "━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━"
