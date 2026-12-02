# What's New Popup

An optional badge on the home screen lets users review this version's changes. Closing the badge acknowledges the version without opening the modal. It stays hidden until the next version.

Key files: the what's-new popup and view model in the app module, and the what's-new repository in `:core:data`.

## Behaviour

- The badge compares the running version with the locally acknowledged version. It appears only on the home screen and works offline.
- Opening it acknowledges the version and reads that version's changelog. The entries are grouped by category and scope, the same way as the wiki.
- Missing or invalid packaged content shows an inline error. The full changelog link stays available, but it needs a browser and a network connection.
- Dismissing the badge without opening it reads no changelog content.

## Single source of truth

`docs/wiki/changelog/<version>.json` is the only authored source for release notes. The same JSON feeds the wiki's changelog page and the in-app popup. Nothing is written twice. The JSON schema is defined by the parser in code.

The data is packaged into the app as an asset, so the popup needs no network fetch and no second list to maintain.

The GitHub APK's App update screen also lists the notes of every newer release. Those versions are not in the installed APK, so the screen reads the same JSON from the website. The GitHub release list supplies the version numbers, because the website has no index of versions. Offline, the screen shows no notes.

## Storage

The acknowledgement is per device. It is not exported as app data.

## Maintaining the changelog

Write the entry in the same commit as the user-visible change, not at release time. Waiting until release loses entries: the release PR opens on its own and can merge before anyone writes the notes.

1. Pick the next release version, not the version constant in the app. Release tooling bumps that constant when it merges the release change, so until then it still names the version already shipped. The bump follows the commit types since the last tag: a breaking change bumps major, a `feat` bumps minor, a `fix` bumps patch. A `feat` after a patch-only file means renaming that file to the minor version.
2. Write one entry per user-visible change, in plain user language.
3. Run the changelog target to regenerate the wiki changelog page. Never edit the generated page by hand.
4. Never edit the JSON of a version that has a git tag, because that text already reached users. Adding a JSON that was missing at its tag is allowed.

`make lint` runs `scripts/check_changelog.py`. It fails when the newest tagged JSON changed after its tag, or when a `feat` or `fix` since that tag has no JSON for the next version. CI runs `make lint`, so a missing file blocks the release PR and never the tagged build. The check runs `git fetch --tags` first, because stale local tags pick the wrong next version. Offline, it uses the local tags.

Release tooling controls version bumps. No app-side list or link needs updating for a new release.
