#!/usr/bin/env python3
"""Self-check for wiki search metadata. Run directly: python3 scripts/test_wiki_seo.py"""

import html
import json
import re
from pathlib import Path

WIKI = Path(__file__).parent.parent / "docs" / "wiki"
SITE = "https://locationjoystick.shrtcts.fr/"
TITLE_MAX = 60
DESCRIPTION_RANGE = (100, 160)


def pages():
    found = {}
    for path in sorted(WIKI.glob("*.html")):
        text = path.read_text()
        if 'name="robots" content="noindex' not in text:
            found[path.name] = text
    return found


def url(name):
    return SITE if name == "index.html" else SITE + name


def meta(text, attr, key):
    found = re.search(rf'<meta {attr}="{re.escape(key)}" content="([^"]*)"', text)
    return html.unescape(found.group(1)) if found else None


def title(text):
    return html.unescape(re.search(r"<title>(.*?)</title>", text, re.S).group(1))


def test_sitemap_lists_every_indexable_page():
    listed = set(re.findall(r"<loc>(.*?)</loc>", (WIKI / "sitemap.xml").read_text()))
    expected = {url(name) for name in pages()}
    assert listed == expected, f"missing {sorted(expected - listed)}, extra {sorted(listed - expected)}"


def test_llms_txt_lists_every_indexable_page():
    listed = set(re.findall(r"\]\((https://[^)]+)\)", (WIKI / "llms.txt").read_text()))
    expected = {url(name) for name in pages()}
    assert listed == expected, f"missing {sorted(expected - listed)}, extra {sorted(listed - expected)}"


def test_titles_are_unique_and_fit_a_result_line():
    titles = {name: title(text) for name, text in pages().items()}
    long = {n: t for n, t in titles.items() if len(t) > TITLE_MAX}
    assert not long, f"titles over {TITLE_MAX} chars: {long}"
    dupes = [t for t in titles.values() if list(titles.values()).count(t) > 1]
    assert not dupes, f"duplicate titles: {sorted(set(dupes))}"


def test_descriptions_fit_a_result_snippet():
    low, high = DESCRIPTION_RANGE
    bad = {}
    for name, text in pages().items():
        description = meta(text, "name", "description") or ""
        if not low <= len(description) <= high:
            bad[name] = len(description)
    assert not bad, f"description length outside {DESCRIPTION_RANGE}: {bad}"


def test_social_tags_repeat_title_and_description():
    for name, text in pages().items():
        description = meta(text, "name", "description")
        for attr, key, want in [
            ("property", "og:title", title(text)),
            ("name", "twitter:title", title(text)),
            ("property", "og:description", description),
            ("name", "twitter:description", description),
            ("property", "og:url", url(name)),
        ]:
            assert meta(text, attr, key) == want, f"{name}: {key} does not match"


def test_canonical_points_at_the_page_itself():
    for name, text in pages().items():
        found = re.search(r'<link rel="canonical" href="([^"]*)"', text)
        assert found and found.group(1) == url(name), f"{name}: canonical {found and found.group(1)}"


def test_images_reserve_their_space_and_have_alt_text():
    for name, text in pages().items():
        for tag in re.findall(r"<img\b[^>]*>", text):
            assert re.search(r'\bwidth="\d+"', tag) and re.search(r'\bheight="\d+"', tag), f"{name}: {tag}"
            assert re.search(r'\balt="[^"]+"', tag), f"{name}: {tag}"


def test_structured_data_parses():
    for name, text in pages().items():
        for block in re.findall(r'<script type="application/ld\+json">(.*?)</script>', text, re.S):
            json.loads(block)


if __name__ == "__main__":
    test_sitemap_lists_every_indexable_page()
    test_llms_txt_lists_every_indexable_page()
    test_titles_are_unique_and_fit_a_result_line()
    test_descriptions_fit_a_result_snippet()
    test_social_tags_repeat_title_and_description()
    test_canonical_points_at_the_page_itself()
    test_images_reserve_their_space_and_have_alt_text()
    test_structured_data_parses()
