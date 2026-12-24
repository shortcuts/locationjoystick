# Wiki Contributing Guide

## General writing guidelines

All wiki pages are read by **app users, not developers**. Write every sentence as if the reader has never seen a line of code.

**Rules that apply to every page:**

- No code symbols, class names, method names, permission constants, or file paths — ever. If you need to refer to something technical, describe what it does instead.
  - Bad: `MockLocationService` keeps running in the background.
  - Good: The app keeps running in the background.
  - Bad: The `hot_` ID prefix identifies entries added by this feature.
  - Good: The entries added by this feature are removed when the toggle is turned off. Your own entries are never deleted.
- No internal Android or programming concepts: no "service", "foreground service", "StateFlow", "ViewModel", "dependency injection", "SQL database", "HTTP", "DHCP", "annotation processing", "serialization", "reactive streams", etc. Replace with plain English.
  - Bad: A foreground service runs location updates at 1 Hz.
  - Good: Location updates run continuously in the background.
- No library or framework names in descriptions unless the library itself is the subject (e.g. the Acknowledgements page). Even then, describe what it does for the user, not how it works internally.
- No XML tag literals, code paths, or module paths.
- `<code>` is allowed **only** for UI labels the user must type or read verbatim (e.g. `geo:` links, URL parameters like `lat` and `lon`).
- Active voice, present tense. One idea per sentence.
- Audience test: could a non-technical friend understand every sentence? If not, rewrite.
- Game names (Pokémon Go, Pikmin Bloom) are allowed **only** as the option labels in the Game setup page (`game-setup.html`). Everywhere else, write "your game" or "some game setups". The source names and links in `acknowledgements.html` are the one exception.

---

## Page structure

### Content type

Every page is one of four types; keep each page to a single type.

- **Tutorial.** Learn by doing on a topic for the first time.
  - Structure: goal statement → step-by-step instructions → verifiable result after each step → final working outcome.
- **How-to guide.** Complete a specific task or solve a problem.
  - Structure: goal statement → prerequisites → numbered steps → expected result.
- **Reference.** Look up facts: options, parameters, controls, API endpoints.
  - Structure: one child heading per entry, with a description and default below it; see "Reference pages".
- **Explanation.** Understand why a feature works the way it does.
  - Structure: context → core concept → alternatives and trade-offs → broader perspective.

Do not mix types on one page. If content fits multiple types (e.g. an explanation alongside how-to steps), create separate pages and link between them.

### Screenshots

Put a screenshot in the section it illustrates. Wrap the section in `<section class="has-shot">` and place `<aside class="shot"><img class="phone-shot" …></aside>` right after the section heading. From 1200 px wide the right rail shows the screenshot of the section being read in a phone frame; click it to enlarge. Below that, the text column decides, not the window: a wide column wraps the text around the phone, and a narrow one keeps it under the heading. On `getting-started.html` the rail starts with the hero screenshot, so wide screens never show two phones. Use one screenshot per section.

Check a layout change at every width with `scripts/wiki-widths.sh <out-dir> [page.html ...]`. It saves headless Chrome screenshots at phone, tablet, laptop and short-laptop sizes.

### Home page

`index.html` presents the app. It has its own layout in `home.css` and no sidebar. `getting-started.html` is the tutorial.

- The orange route starts at the blue dot of `screenshots/home-map.webp`, a crop of `screenshots/30_joystick_on_map.png`. Its first points are fractions of that image. When you replace the image, set the points again so the route stays on the streets.
- The old tutorial lived at `/`. The home page sends its old section links to `getting-started.html`. Keep that line.
- The outline in the right rail repeats the route: walked up to the section you read, with the dot on it.

Only `getting-started.html` carries a hero (`.hero`). Use `.btn` for the one primary action on a page, never two.

### Length and clarity

- Sentences must be under 20 words. One idea per sentence.
- Settings, options, controls, and API parameters get one child heading each, or a bullet list for short items — never a table, never paragraph form.
- Link to an explanation once, then reuse the link text or reference. Do not repeat the same explanation inline.
- Cut history, marketing tone ("powerful", "seamless"), and repeated phrasing. Every sentence must earn its place.

### Reference pages

Never use a `<table>`. Tables scroll sideways or squash on phones, and cells cannot hold lists or links cleanly. Give each entry a child heading instead.

Rules:
- Put one heading per entry, one level below the section heading (`<h3>` under `<h2>`, `<h4>` under `<h3>`). Add `class="item"` so the page outline skips it.
- Give every item heading a unique `id`. Prefix it with the section `id` (e.g. `available-widget-controls-lock-joystick`).
- Write the heading as the entry name only: the control, option, mode, or situation.
- Below the heading, write the description in plain sentences. Use a bullet list for steps or sub-points.
- End with `<p><strong>Default:</strong> …</p>` when the entry has a default. Use the same bold label for any other fact, such as `Shows when:` or `License:`.
- Keep the same facts, in the same order, for every entry in a section.
- Use a plain bullet list for short name-to-value lookups, such as `<strong>10 m:</strong> 3 seconds`.
- Do not list entries twice. If each entry already has its own card or heading further down, link to those instead of adding an index.

Open a reference section with one sentence that says what the entries are. Add prose paragraphs only for behavior the entries cannot carry.

---

## Developer reference sections

A wiki page may include one clearly labelled "For developers" reference section, such as an API reference for integrators. This section is an exception to the general rules above: it may contain code symbols, HTTP paths, JSON fields, and wire-level protocol details. All other content on the page must follow the general writing guidelines.

Each reference section must:
- Be headed with "(for developers)" to set expectations
- Open with a plain-language paragraph explaining what users need to know (even if they never read the reference), linking to related app features
- Keep technical detail to endpoints, request/response format, and error codes — no class names, module paths, or implementation details

---

## Writing or editing wiki prose

Whenever a change adds or edits prose on a `docs/wiki/*.html` page, run the `/no-ai-slop`
skill on the page first, then the `/documentation` skill, before considering the page done.
`/no-ai-slop` cuts filler and AI-sounding phrasing while preserving meaning; `/documentation`
checks structure against the Diátaxis type rules in "Page structure" above. Judge
the result against the audience test above — could a non-technical friend understand every
sentence? — not against either skill's own output in isolation.

This applies to prose edits only. Screenshot regeneration, nav wiring in `wiki-init.js`, and
`changelog.html` generation (see below) are unaffected.

---

## Navigation and page moves

### Sidebar structure

The sidebar is organized into six groups in fixed order:

- **Start.** First-time setup and getting going.
- **Guides.** Goal-based task pages.
- **Features.** One page per everyday feature you navigate while using the app.
- **Configure.** Settings and data backup or transfer.
- **Help.** Fixing problems and integrations for developers.
- **About.** Meta pages for the project.

All nav items live in `docs/wiki/wiki-init.js`, in the `NAV_ITEMS` array. Each group is an object with a `group` name and an `items` array. See the current `NAV_ITEMS` at the top of `docs/wiki/wiki-init.js` for the live list and label wording — don't copy an example here, it drifts.

### Adding a new page

1. Create `docs/wiki/<page>.html` following the same shell as any existing page (DOCTYPE, head with metadata and `style.css` + `@docsearch/css@4`, `<div class="layout"><main>…</main></div>`, `<script src="wiki-init.js"></script>`).
2. Add `{ href: '<page>.html', label: '<Label>' }` to the `items` array of the group where it belongs. Use `&amp;` for ampersands in labels. See the table above to choose the right group.
3. Add the page to `sitemap.xml` and `llms.txt`. `make test` fails until both list it. `wiki-init.js` injects the sidebar into every page at runtime, so no page needs a nav edit.

External links (GitHub, issue tracker) go in `EXT_ITEMS` below `NAV_ITEMS`, not in `NAV_ITEMS`.

### When to merge pages instead of adding a new one

Merge a feature into an existing page if:
- The feature is a variation or sub-topic of the existing page's subject, **or**
- The feature would have under roughly 300 words of content on its own.

Worked examples:
- Tap to Walk gets its own page. It is about half of the Overlays content (over 300 words), so it no longer merges.
- Routes and Favorites are two pages. Routes is over 2000 words on its own, so Favorites is not merged into it.
- Language/Localization (a setting) merges into Settings.

Add a new page only if the feature is a distinct user goal that does not fit an existing group item. A new group needs explicit reasoning and a user decision — do not add one on your own. The **Guides** group is the decided exception: it holds goal-based pages (a user arrives with a goal and needs the page that answers it).

### Redirect stubs for moved or merged pages

When a page is moved or merged into another:

1. Keep the old file as a redirect stub.
2. Remove the old file from `NAV_ITEMS` and from `sitemap.xml`.
3. Structure: copy the format of `docs/wiki/share.html`. The stub includes:
   - A `<title>` matching the new location (e.g. "Location Links — locationjoystick").
   - A `<meta http-equiv="refresh">` redirecting to the new page's relative URL (and anchor if merged into a section).
   - A `<link rel="canonical">` pointing to the custom domain `https://locationjoystick.shrtcts.fr/<new-page>.html`.
   - A `<meta name="robots" content="noindex">` to exclude it from search.
   - One plain-text link in the `<body>`: "This page moved. See <a href="...">Page Name</a>."

Example: `docs/wiki/tap-to-walk.html` becomes:
```html
<!DOCTYPE html>
<html lang="en">
<head>
  <meta charset="UTF-8">
  <title>Overlays — locationjoystick</title>
  <meta http-equiv="refresh" content="0; url=overlays.html#tap-to-walk">
  <link rel="canonical" href="https://locationjoystick.shrtcts.fr/overlays.html">
  <meta name="robots" content="noindex">
</head>
<body>
<p>This page moved. See <a href="overlays.html#tap-to-walk">Overlays</a>.</p>
</body>
</html>
```

Stubs are never deleted — old links from outside the wiki will resolve.

---

## SEO basics

Every real page (not a redirect stub) must have:

### Meta tags

`scripts/test_wiki_seo.py` (run by `make test`) checks the length limits and that the tags below agree. It holds the numbers; this section holds the intent.

- **Title:** `<title>` of the form "<what the page covers, in the words people search> | locationjoystick". Lead with the search words, such as "fake GPS", "route" or "teleport", because the start of a title is what a search result shows. Must be unique per page.
- **Description:** A unique `<meta name="description">` of one or two plain sentences. Say what the reader can do on the page, using facts from the page only. Search engines rewrite a description that is too short to fill the snippet.
- **Open Graph and Twitter:** Repeat the title and description in `og:title`, `og:description`, `twitter:title`, `twitter:description`.
- **Canonical and URL:** `<link rel="canonical">` pointing to `https://locationjoystick.shrtcts.fr/<page>.html`. Set `og:url` to the same canonical URL.
- **Stubs:** Stub canonicals and `og:image`/`twitter:image` also use `https://locationjoystick.shrtcts.fr`; `robots.txt` and `sitemap.xml` list real pages only.
- **Structured data:** Only `index.html` carries JSON-LD. It states facts about the app that are true for every release, so it never needs a version bump.

### Headings and IDs

- Every page has exactly one `<h1>` with a unique `id` attribute.
- Every `<h2>` and `<h3>` has a unique `id`. The right-rail outline uses these IDs to build the page's table of contents.
- Use descriptive IDs matching the heading text (e.g. `id="tap-to-move"` for "Tap to Move").

### Links and images

- Use descriptive link text. Never "click here" or "more". Examples: good: "See the [troubleshooting guide](troubleshooting.html)"; bad: "[click here](troubleshooting.html)".
- Link to sibling pages using relative `href`s (e.g. `href="map.html"`, not full URLs).
- Link each related page once per section; reuse the link text if you need to refer to it again.
- Every image must have `alt` text describing its content.
- Give every screenshot `width="1080" height="2400"`, so the page does not jump while it loads. Add `loading="lazy"` to every image except the hero of `getting-started.html` and the home page.

### Sitemap

- Add new real pages to `sitemap.xml` with `<loc>https://locationjoystick.shrtcts.fr/<page>.html</loc>`.
- Do not list redirect stubs in `sitemap.xml`.

### llms.txt

`llms.txt` lists every real page for AI search tools, grouped like the sidebar. Most of these tools do not run the script that draws the sidebar, so this file and the sitemap are how they find every page. Add a new page to both. Use the page's `<h1>` as the link text and its meta description as the summary.

---

## Maintaining `changelog.html`

`changelog.html` is **generated**, not hand-written — running `scripts/generate-changelog.py`
(`make wiki-changelog`) rebuilds it from every `docs/wiki/changelog/<version>.json` file. Never
hand-edit `changelog.html` directly; edits are overwritten on the next generation.

See docs/features/whats-new.md, "Maintaining the Changelog", for the authoring workflow and the
JSON schema (`category`/`scope`/`summary` per entry).

Note on the general writing guidelines above: unlike other wiki pages, a changelog entry's
`summary` field must be **plain text only** — no `<code>` — even for a UI literal like a `geo:`
link. Wrap it in single quotes instead (`'geo:'`), since the same string is also rendered by a
Compose `Text` in the in-app popup, which can't render HTML.
