#!/usr/bin/env bash
# Renders out/locationjoystick-preview.mp4 (1920x1080, 16.5 s, no sound track).
# Stills come from the locationjoystick repo screenshots, the same ones as the Play gallery.
# A scene uses public/footage/<key>.mp4 instead when capture.sh recorded it.
set -euo pipefail
cd "$(dirname "$0")"
REPO="$(cd ../.. && pwd)"
[[ -d node_modules ]] || npm ci --no-audit --no-fund
mkdir -p public/stills out

python3 - "$REPO" <<'PY'
import os, sys
sys.path.insert(0, os.path.join(sys.argv[1], "scripts"))
import marketing_assets as m
from PIL import Image
shot = lambda name: Image.open(os.path.join(m.SRC_DIR, name)).convert("RGB")
for key, name in [("joystick", "30_joystick_on_map.png"), ("route", "06_map_routes_sheet.png"),
                  ("widget", "31_widget_on_map.png"), ("favorites", "07_map_favorites_sheet.png")]:
    shot(name).save(f"public/stills/{key}.png")
m.app_icon(400).save("public/stills/icon.png")
PY

props='{"footage":{'
sep=""
for key in joystick route widget favorites; do
  if [[ -f "public/footage/$key.mp4" ]]; then have=true; else have=false; fi
  props+="$sep\"$key\":$have"; sep=","
done
props+='}}'
echo "footage: $props"

chrome="${CHROME_BIN:-/Applications/Google Chrome.app/Contents/MacOS/Google Chrome}"
npx --no-install remotion render src/index.jsx Preview out/locationjoystick-preview.mp4 \
  --props="$props" --browser-executable="$chrome" --muted

# GitHub plays a GIF in the README but not a relative MP4, so the repo gets a GIF copy only.
gif="$REPO/docs/wiki/screenshots/marketing/preview.gif"
ffmpeg -loglevel error -y -i out/locationjoystick-preview.mp4 \
  -vf "fps=12,scale=600:-1:flags=lanczos,split[a][b];[a]palettegen=max_colors=128:stats_mode=diff[p];[b][p]paletteuse=dither=bayer:bayer_scale=4:diff_mode=rectangle" \
  -loop 0 "$gif"
echo "gif: $gif ($(du -h "$gif" | cut -f1))"
