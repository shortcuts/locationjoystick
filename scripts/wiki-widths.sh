#!/usr/bin/env bash
# Capture wiki pages at several window widths with headless Chrome, to check the layout without a device.
# Usage: scripts/wiki-widths.sh <out-dir> [page.html ...]   (default pages: index.html map.html)
# Widths cover phone, the sidebar-only range, the 1200px rail switch and a short laptop screen.
set -euo pipefail

out=${1:?usage: wiki-widths.sh <out-dir> [page.html ...]}
shift
pages=("$@")
[[ ${#pages[@]} -eq 0 ]] && pages=(index.html map.html)
chrome=${CHROME:-"/Applications/Google Chrome.app/Contents/MacOS/Google Chrome"}
sizes=(390x844 760x1000 1024x900 1200x800 1440x900 1440x700)
port=8791

mkdir -p "$out"
# Serve the wiki under /wiki/ beside a frame page: Chrome refuses a frame from a data: URL to localhost.
root=$(mktemp -d)
ln -s "$(cd "$(dirname "$0")/../docs/wiki" && pwd)" "$root/wiki"
echo '<body style="margin:0"><iframe id="f" style="border:0"></iframe><script>var q=new URLSearchParams(location.search),f=document.getElementById("f");f.style.width=q.get("w")+"px";f.style.height=q.get("h")+"px";f.src="wiki/"+q.get("p")</script>' > "$root/frame.html"
python3 -m http.server "$port" --directory "$root" >/dev/null 2>&1 &
server=$!
trap 'kill $server; rm -rf "$root"' EXIT
sleep 1

for page in "${pages[@]}"; do
  for size in "${sizes[@]}"; do
    w=${size%x*} h=${size#*x} url="http://localhost:$port/wiki/$page" window=$size
    # Headless Chrome will not open a window narrower than about 500px, so phone widths render in a frame.
    if (( w < 500 )); then
      url="http://localhost:$port/frame.html?w=$w&h=$h&p=$page"
      window=600x$h
    fi
    "$chrome" --headless=new --disable-gpu --hide-scrollbars --virtual-time-budget=2000 \
      --window-size="${window/x/,}" --screenshot="$out/${page%.html}-$size.png" "$url" >/dev/null 2>&1
  done
done
ls "$out"
