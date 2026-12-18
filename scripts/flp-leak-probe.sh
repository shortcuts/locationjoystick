#!/bin/sh
# Polls Google Play services' fused location provider (FLP) while the app spoofs, and flags any
# fix that is not the mock: the test providers cannot reach the FLP, so a real fix there is the
# rubberband for every app that reads the FLP. Read-only: it changes no setting. Toggle Google Location Accuracy and Wi-Fi
# scanning by hand to compare the two cases.
#
# Usage: scripts/flp-leak-probe.sh <serial> [seconds=180] [lag_metres=100]
# Output: one CSV row per poll: time,flp_lat,flp_lon,flp_mock,gps_lat,gps_lon,distance_m,verdict
# Verdict: LEAK = the FLP fix is not marked mock (a real position). LAG = a mock FLP fix farther than
# lag_metres from the gps mock, which is the FLP not yet refreshed after a jump, not a leak.
set -eu

serial=${1:?usage: flp-leak-probe.sh <serial> [seconds] [lag_metres]}
seconds=${2:-180}
lag_m=${3:-100}
export ANDROID_SERIAL="$serial"

# The game must not see the probe's location churn on its account.
adb shell am force-stop com.nianticlabs.pokemongo
if [ -n "$(adb shell pidof com.nianticlabs.pokemongo || true)" ]; then
  echo "Pokémon GO still running on $serial, aborting" >&2
  exit 1
fi
if [ -z "$(adb shell pidof com.locationjoystick.app || true)" ]; then
  echo "com.locationjoystick.app is not running on $serial: start spoofing first" >&2
  exit 1
fi

echo "nlp_consent: $(adb shell dumpsys activity service com.google.android.gms/com.google.android.location.internal.GoogleLocationManagerService | grep -m1 -o 'nlp consent=[a-z]*')"
echo "wifi_scan_always_enabled: $(adb shell settings get global wifi_scan_always_enabled)"
# Maps holds a high-accuracy FLP request, so the FLP computes fresh fixes while the probe runs.
adb shell monkey -p com.google.android.apps.maps -c android.intent.category.LAUNCHER 1 >/dev/null 2>&1

echo "time,flp_lat,flp_lon,flp_mock,gps_lat,gps_lon,distance_m,verdict"
end=$(($(date +%s) + seconds))
while [ "$(date +%s)" -lt "$end" ]; do
  flp=$(adb shell dumpsys activity service com.google.android.gms/com.google.android.location.internal.GoogleLocationManagerService |
    grep -m1 'last location (fine):' || true)
  gps=$(adb shell dumpsys location | grep -E -A2 '^    gps provider( \[mock\])?:' | grep -m1 'last location=' || true)
  printf '%s\n%s\n' "$flp" "$gps" | awk -v t="$(date +%H:%M:%S)" -v lag="$lag_m" '
    NR == 1 {
      mock = ($0 ~ /, mock,/) ? "yes" : "no"
      if (match($0, /-?[0-9]+\.[0-9]+,-?[0-9]+\.[0-9]+/)) { split(substr($0, RSTART, RLENGTH), f, ",") }
    }
    NR == 2 {
      if (match($0, /-?[0-9]+\.[0-9]+,-?[0-9]+\.[0-9]+/)) { split(substr($0, RSTART, RLENGTH), g, ",") }
    }
    END {
      if (f[1] == "" || g[1] == "") { print t ",,,,,,,NO_FIX"; exit }
      r = 6371000; p = 3.14159265358979 / 180
      dlat = (g[1] - f[1]) * p; dlon = (g[2] - f[2]) * p
      a = sin(dlat / 2) ^ 2 + cos(f[1] * p) * cos(g[1] * p) * sin(dlon / 2) ^ 2
      d = 2 * r * atan2(sqrt(a), sqrt(1 - a))
      verdict = (mock == "no") ? "LEAK" : (d > lag) ? "LAG" : "ok"
      printf "%s,%s,%s,%s,%s,%s,%.0f,%s\n", t, f[1], f[2], mock, g[1], g[2], d, verdict
    }'
  sleep 2
done
