---
name: verify
description: Use before committing a change, to run the checks that cover it and catch the usual mistakes.
---

# verify

Run the checks that cover the change, fastest first. Fix the first failure before you run the next check.

| Check | Command |
| --- | --- |
| One module | `./gradlew :<module>:testDebugUnitTest --tests '<Class>'` |
| Format, lint and unit tests (the commit gate) | `make format lint test` |
| Wiki | `python3 scripts/test_wiki_style.py && python3 scripts/test_wiki_nav.py && python3 scripts/test_wiki_seo.py` |
| Changelog, for a `feat` or `fix` | `python3 scripts/check_changelog.py` |
| Instrumented, with a device attached | `make smoke-test` |

## Watch for

- Gradle needs JDK 17 (`mise.toml`).
- A cold build takes over 10 min. Iterate on one module's tests.
- `make smoke-test` uninstalls the app first.

**Reply:** each command you ran and whether it passed.
