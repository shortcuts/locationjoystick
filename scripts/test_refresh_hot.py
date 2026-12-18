#!/usr/bin/env python3
"""Tests for refresh_hot.py. Run: python3 scripts/test_refresh_hot.py"""

import unittest

import refresh_hot as hot


class RefreshHotTest(unittest.TestCase):
    def test_merge_only_adds_new_places(self):
        current = [hot.spot("Fælledparken", 55.6991, 12.5750, "Denmark", "Copenhagen")]
        found = [
            hot.spot("Faelledparken", 10, 10, "Denmark", "Copenhagen"),  # same name
            hot.spot("Next door", 55.6992, 12.5751, "Denmark", "Copenhagen"),  # same place
            hot.spot("Nyhavn", 55.6797, 12.5910, "Denmark", "Copenhagen"),
        ]
        merged = hot.merge(current, found)
        self.assertEqual(["Fælledparken", "Nyhavn"], [e["name"] for e in merged])

    def test_bad_input_is_rejected(self):
        for lat, lon, name in ((91, 0, "a"), (0, 0, "a"), (float("nan"), 1, "a"), (1, 1, " ")):
            with self.assertRaises(ValueError):
                hot.spot(name, lat, lon, "c", "d")

    def test_us_state_suffix_is_dropped(self):
        entry = hot.spot("Boston, MA", 42.3, -71.0, "USA", "Boston, MA")
        self.assertEqual(("Boston", "United States", "Boston"), (entry["name"], entry["country"], entry["city"]))

    def test_page_card_layouts(self):
        body = (
            '<a aria-label="Open Pier 39 hotspot details"></a><div><span>x</span>San Francisco<!-- --> · '
            '<!-- -->USA</div><div class="m">37.808673, -122.409821</div>'
            '<div class="text-sm font-bold">Ala Moana &amp; Waikiki</div><div class="m"><span>x</span>Honolulu'
            "<!-- -->, <!-- -->United States</div></div><code>21.290860, -157.843970</code>"
        )
        self.assertEqual(
            [("Pier 39", "San Francisco"), ("Ala Moana & Waikiki", "Honolulu")],
            [(e["name"], e["city"]) for e in hot.parse_pgc(body)],
        )

    def test_one_route_per_name_and_place(self):
        def route(name, lat):
            return {"name": name, "country": "j", "city": "c", "waypoints": [[lat, 0], [lat, 0.001]]}

        merged = hot.merge([route("Park", 1)], [route("Park", 1.01), route("Other", 1.001), route("Park", 2)])
        self.assertEqual(1, len(merged))  # same name nearby, same spot, same name and city
        self.assertEqual(2, len(hot.merge([route("Park", 1)], [route("Other", 1.01)])))

    def test_only_ended_event_entries_expire(self):
        self.assertTrue(hot.expired({"until": "2000-01-01T00:00:00"}))
        self.assertFalse(hot.expired({"until": "2999-01-01T00:00:00"}))
        self.assertFalse(hot.expired({"name": "a park"}))

    def test_geocoder_hit_must_carry_the_name(self):
        office = {"type": "post_office", "name": "Akiu Onsen Post Office"}
        other = {"type": "attraction", "name": "Sendai"}
        castle = {"type": "castle", "name": "x", "namedetails": {"name:en": "Sendai Castle Site"}}
        self.assertIsNone(hot.pick("Akiu Onsen", [office]))
        self.assertEqual(castle, hot.pick("Site of Sendai Castle", [other, castle]))

    def test_rally_post_sections(self):
        body = (
            '<h2 id="a">How to</h2><h3>Step</h3><h2 id="b">Explore Sendai • Tohoku</h2><h3 id="c">Akiu Onsen</h3>'
            '<h2 id="d">Explore Mexico City</h2><ul><li>Museo Soumaya</li></ul>'
        )
        self.assertEqual([("Sendai", ["Akiu Onsen"]), ("Mexico City", ["Museo Soumaya"])], hot.parse_rally(body))

    def test_gpx_tracks_with_one_name_merge_into_one(self):
        track = (
            "<trk><name>Park</name><extensions><p:country>Japan</p:country><p:city>Tokyo</p:city></extensions>"
            '<trkseg><trkpt lat="1" lon="2"/><trkpt lat="3" lon="4"/></trkseg></trk>'
        )
        gpx = (
            '<gpx xmlns="http://www.topografix.com/GPX/1/1" '
            f'xmlns:p="https://spence.com.au/pogo-utils/gpx/1">{track}{track}</gpx>'
        )
        _, routes = hot.parse_gpx(gpx)
        self.assertEqual(["Park"], [r["name"] for r in hot.merge([], routes)])


if __name__ == "__main__":
    unittest.main()
