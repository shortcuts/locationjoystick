#!/usr/bin/env python3
"""Add new spots and routes from public sources to docs/wiki/hot/*.json.

Add-only: an app drops a user's selection when an entry is removed or renamed, and a
broken source must not do that. The one removal is an event entry past its "until" date.
Delete a bad entry by hand and add it to IGNORE.

Run: python3 scripts/refresh_hot.py
"""

import html
import json
import math
import re
import sys
import time
import unicodedata
import urllib.parse
import urllib.request
import xml.etree.ElementTree as ET
from datetime import datetime, timezone
from pathlib import Path

HOT = Path(__file__).resolve().parent.parent / "docs/wiki/hot"
POKECOORD = "https://pokecoord.com/locations/api/locations.php"
PGC = "https://pokemongocoordinates.com/hotspots/"
GPX_DIR = "https://api.github.com/repos/spence-com-au/pogo-utils/contents/data"
GPX_NS = "{http://www.topografix.com/GPX/1/1}"
PGR_NS = "{https://spence.com.au/pogo-utils/gpx/1}"
LEEKDUCK = "https://leekduck.com"
MYMAPS = "https://www.google.com/maps/d/kml?forcekml=1&mid="
NOMINATIM = "https://nominatim.openstreetmap.org/"
KML_NS = "{http://www.opengis.net/kml/2.2}"

COUNTRIES = {
    "England": "United Kingdom",
    "UK": "United Kingdom",
    "USA": "United States",
    "UAE": "United Arab Emirates",
}
CITIES = {"New York": "New York City", "Taipei City": "Taipei", "Kaohsiung City": "Kaohsiung"}
# (name, city), lower case: entries removed by hand that a source still lists.
IGNORE: set = set()
NEAR_M = 300  # sources disagree by a block or two about the same place
SAME_NAME_M = 5000  # one name this close is one place, whatever the city spelling
ROUTE_SPAN_M = 5000  # rally stops spread wider than this do not make a walking route
MAX_PER_SOURCE = 1000  # more than this means the source is broken or hostile


def fetch(url):
    request = urllib.request.Request(url, headers={"User-Agent": "hot-list-refresh"})
    with urllib.request.urlopen(request, timeout=30) as response:
        return response.read(5_000_000).decode("utf-8")


def clean(text):
    return " ".join("".join(c for c in html.unescape(str(text)) if c.isprintable()).split())[:80]


def point(lat, lon):
    lat, lon = float(lat), float(lon)
    if not (-90 <= lat <= 90 and -180 <= lon <= 180) or (lat == 0 and lon == 0):
        raise ValueError(f"bad coordinate {lat},{lon}")
    return round(lat, 6), round(lon, 6)


def place(name, country, city):
    """One spelling per place: sources write "Boston, MA", "Boston" and "UK"."""
    name, country, city = clean(name), clean(country), clean(city)
    country = COUNTRIES.get(country, country)
    city = city.split(",")[0]
    return re.sub(r", [A-Z]{2}$", "", name), country, CITIES.get(city, city)


def spot(name, lat, lon, country, city):
    lat, lon = point(lat, lon)
    name, country, city = place(name, country, city)
    if not (name and country and city):
        raise ValueError(f"missing text near {lat},{lon}")
    return {"name": name, "lat": lat, "lon": lon, "country": country, "city": city}


def parse_pokecoord(body):
    return [
        spot(o["name"], *o["coordinates"].split(","), o["country"], o["city"])
        for o in json.loads(body)["locations"]
    ]


def parse_pgc(body):
    """The page has no data feed: read its two card layouts."""
    body = body.replace("<!-- -->", "")
    coords = r"(-?\d+\.\d+), (-?\d+\.\d+)"
    photo = re.findall(
        r'aria-label="Open ([^"]+?) hotspot details"(?:(?!aria-label="Open ).){0,900}?'
        r"</span>([^<·]+) · ([^<]+)</div><div[^>]*>" + coords,
        body,
        re.S,
    )
    plain = re.findall(
        r'<div class="text-sm font-bold">([^<]+)</div><div[^>]*><span[^>]*>[^<]*</span>'
        r"([^<,]+), ([^<]+)</div>(?:(?!text-sm font-bold).){0,600}?<code[^>]*>" + coords,
        body,
        re.S,
    )
    return [spot(name, lat, lon, country, city) for name, city, country, lat, lon in photo + plain]


def parse_gpx(body):
    """Waypoints become locations, tracks become routes."""
    root = ET.fromstring(body)

    def meta(element):
        name = element.findtext(GPX_NS + "name")
        country = element.findtext(f"{GPX_NS}extensions/{PGR_NS}country")
        # A waypoint without a city is a city itself.
        city = element.findtext(f"{GPX_NS}extensions/{PGR_NS}city") or name
        return place(name or "", country or "", city or "")

    locations = []
    for wpt in root.findall(GPX_NS + "wpt"):
        name, country, city = meta(wpt)
        locations.append(spot(name, wpt.get("lat"), wpt.get("lon"), country, city))

    routes = []
    for trk in root.findall(GPX_NS + "trk"):
        name, country, city = meta(trk)
        points = [list(point(p.get("lat"), p.get("lon"))) for p in trk.iter(GPX_NS + "trkpt")]
        if not (name and country and city) or len(points) < 2:
            continue
        routes.append({"name": name, "country": country, "city": city, "type": "STRAIGHT", "waypoints": points})
    return locations, routes


def nominatim(endpoint, **params):
    time.sleep(1.1)  # usage policy: one request per second
    query = urllib.parse.urlencode({**params, "format": "jsonv2", "accept-language": "en"})
    return json.loads(fetch(f"{NOMINATIM}{endpoint}?{query}"))


def words(text):
    skip = {"the", "site", "los", "las", "del"}
    return {w for w in re.findall(r"\w{3,}", fold(re.sub(r"\(.*?\)", "", text))) if w not in skip}


def pick(name, results):
    """The first result that really carries the searched name, else None."""
    for result in results:
        if result.get("type") in ("post_office", "bus_stop", "parking"):
            continue
        names = " ".join([result.get("name", ""), *(result.get("namedetails") or {}).values()])
        if words(name) <= words(names):
            return result
    return None


def parse_rally(body):
    """[(city, [stop names])] from the "Explore <city>" sections of a stamp rally post."""
    rallies = []
    for section in re.split(r"<h2[^>]*>", body)[1:]:
        title, _, rest = section.partition("</h2>")
        title = clean(re.sub(r"<[^>]+>", "", title))
        if not title.startswith("Explore "):
            continue
        rest = rest.split("<h2")[0]
        stops = re.findall(r"<h3[^>]*>(.*?)</h3>", rest, re.S) or re.findall(r"<li[^>]*>(.*?)</li>", rest, re.S)
        stops = [clean(re.sub(r"<[^>]+>", "", s)) for s in stops]
        rallies.append((title[len("Explore "):].split("•")[0].strip(), [s for s in stops if s]))
    return rallies


def parse_kml(body):
    """[(name, lat, lon)] of every pin in a Google My Maps export."""
    pins = []
    for mark in ET.fromstring(body.encode()).iter(KML_NS + "Placemark"):
        coordinates = mark.findtext(f"{KML_NS}Point/{KML_NS}coordinates")
        name = clean(mark.findtext(KML_NS + "name") or "")
        if coordinates and name:
            lon, lat = coordinates.strip().split(",")[:2]
            pins.append((name, *point(lat, lon)))
    return pins


def rally_entries(city, stops):
    """Locate each stop by name. A route only when all of them are found close together."""
    found = []
    for stop in stops:
        hit = pick(stop, nominatim("search", q=f"{stop}, {city}", limit=5, namedetails=1, addressdetails=1))
        if hit:
            found.append(spot(stop, hit["lat"], hit["lon"], hit["address"]["country"], city))
        else:
            print(f"::notice::not located: {stop}, {city}")
    routes = []
    if len(found) == len(stops) >= 2 and all(meters(found[0], f) < ROUTE_SPAN_M for f in found):
        routes.append({
            "name": f"Stamp Rally: {city}",
            "country": found[0]["country"],
            "city": found[0]["city"],
            "type": "STRAIGHT",
            "waypoints": [[f["lat"], f["lon"]] for f in found],
        })
    return found, routes


def pin_entry(name, lat, lon):
    """A map pin has no city or country: ask for them."""
    address = nominatim("reverse", lat=lat, lon=lon, zoom=10).get("address", {})
    city = next((address[k] for k in ("city", "town", "village", "municipality", "county", "state") if k in address), "")
    return spot(name, lat, lon, address.get("country", ""), city)


def expired(entry):
    """"until" is the event's local end time: compared with UTC, good to within a day."""
    return "until" in entry and entry["until"] < datetime.now(timezone.utc).strftime("%Y-%m-%dT%H:%M:%S")


def leekduck(current):
    """Maps linked from running events, and stamp rally posts. current skips known pins."""
    events = {e["eventID"]: e for e in json.loads(fetch(LEEKDUCK + "/feeds/events.json"))}
    pages = set(re.findall(r'href="(/events/[a-z0-9-]+/)"', fetch(LEEKDUCK + "/events/")))
    pages = {LEEKDUCK + p for p in pages}
    pages |= set(re.findall(rf"<loc>({LEEKDUCK}/posts/[^<]*stamp-rally[^<]*)</loc>", fetch(LEEKDUCK + "/sitemap.xml")))
    if not pages:
        raise ValueError("no event pages")
    locations, routes, maps = [], [], {}
    for page in sorted(pages):
        event = events.get(page.rstrip("/").split("/")[-1])
        body = fetch(page)
        # A map without an end date would stay in the list forever: skip it.
        if event and event.get("end"):
            group = {"group": clean(event["name"]), "until": event["end"][:19]}
            if not expired(group):
                for mid in re.findall(r"google\.com/maps/d/[^\"']*?mid=([\w-]+)", body):
                    maps[mid] = group
        # Event pages also use "Explore ..." headings for things that are not places.
        for city, stops in parse_rally(body) if "stamp-rally" in page else []:
            found, found_routes = rally_entries(city, stops)
            group = {"group": f"Stamp Rally: {city}"}
            locations += [{**entry, **group} for entry in found]
            routes += [{**entry, **group} for entry in found_routes]
    for mid, group in sorted(maps.items()):
        for name, lat, lon in parse_kml(fetch(MYMAPS + mid))[:MAX_PER_SOURCE]:
            here = {"name": name, "city": "", "lat": lat, "lon": lon}
            if not any(duplicate(here, other) for other in current + locations):
                try:
                    locations.append({**pin_entry(name, lat, lon), **group})
                except ValueError as error:
                    print(f"::notice::{name}: {error}")
    return locations, routes


def meters(a, b):
    x = math.radians(b["lon"] - a["lon"]) * math.cos(math.radians((a["lat"] + b["lat"]) / 2))
    y = math.radians(b["lat"] - a["lat"])
    return 6_371_000 * math.hypot(x, y)


def fold(text):
    text = unicodedata.normalize("NFKD", text.casefold().replace("æ", "ae"))
    return "".join(c for c in text if not unicodedata.combining(c))


def key(entry):
    return fold(entry["name"]), fold(entry["city"])


def position(entry):
    """A route counts as the middle of its waypoints."""
    if "lat" in entry:
        return entry
    points = entry["waypoints"]
    return {"lat": sum(p[0] for p in points) / len(points), "lon": sum(p[1] for p in points) / len(points)}


def duplicate(a, b):
    distance = meters(position(a), position(b))
    same_name = fold(a["name"].split(",")[0]) == fold(b["name"].split(",")[0])
    return key(a) == key(b) or distance < NEAR_M or (same_name and distance < SAME_NAME_M)


def merge(current, found):
    """current plus each new entry from found, grouped by country and city."""
    merged = list(current)
    for entry in found:
        if key(entry) not in IGNORE and not any(duplicate(entry, other) for other in merged):
            merged.append(entry)
    return sorted(merged, key=lambda e: (e["country"], e["city"], e["name"]))


def dump(field, entries):
    """One entry per line, so a refresh reads as a diff of added lines."""
    lines = ",\n".join("    " + json.dumps(e, ensure_ascii=False) for e in entries)
    return f'{{\n  "schema": 1,\n  "{field}": [\n{lines}\n  ]\n}}\n'


def main():
    locations, routes, failed = [], [], []

    def gpx():
        files = [f for f in json.loads(fetch(GPX_DIR)) if f["name"].endswith(".gpx")]
        parsed = [parse_gpx(fetch(f["download_url"])) for f in files]
        return [e for p in parsed for e in p[0]], [e for p in parsed for e in p[1]]

    for name, source in (
        ("pokecoord", lambda: (parse_pokecoord(fetch(POKECOORD)), [])),
        ("pokemongocoordinates", lambda: (parse_pgc(fetch(PGC)), [])),
        ("pogo-utils", gpx),
        ("leekduck", lambda: leekduck(json.loads((HOT / "locations.json").read_text("utf-8"))["locations"] + locations)),
    ):
        try:
            found, found_routes = source()
            # LeekDuck may have nothing new: its pins are skipped once known.
            if not (name == "leekduck" or found) or len(found) > MAX_PER_SOURCE or len(found_routes) > MAX_PER_SOURCE:
                raise ValueError(f"{len(found)} locations, {len(found_routes)} routes")
            locations += found
            routes += found_routes
            print(f"{name}: {len(found)} locations, {len(found_routes)} routes")
        except Exception as error:  # one dead source must not block the others
            failed.append(name)
            print(f"::error::{name}: {error}")

    for field, found in (("locations", locations), ("routes", routes)):
        path = HOT / f"{field}.json"
        current = json.loads(path.read_text("utf-8"))[field]
        kept = [e for e in current if not expired(e)]
        merged = merge(kept, [e for e in found if not expired(e)])
        if len(merged) != len(kept) or len(kept) != len(current):
            path.write_text(dump(field, merged), "utf-8")
        print(f"{field}: +{len(merged) - len(kept)} -{len(current) - len(kept)}")
    return 1 if failed else 0


if __name__ == "__main__":
    sys.exit(main())
