# locationjoystick — Agent Reference

> Primary reference for AI coding agents. Read before touching any file.

---

## Project

Android-only mock GPS app. Background operation, minimal battery.

| Field | Value |
|---|---|
| Package | `com.locationjoystick.app` |
| Language | Kotlin |
| UI | Jetpack Compose |
| Min SDK | API 28 |
| Distribution | GitHub Releases APK (`github` flavor) + Play Store (AAB, `play` flavor, live: https://play.google.com/store/apps/details?id=com.locationjoystick.app) |
| Storage | Room + DataStore |
| Backend | None |
| Open source | Yes, `GPL-3.0-only` with a linking exception for Google Play libraries ([NOTICE.md](NOTICE.md)) |

Constraints:

- Offline-first
- No accounts
- All data on-device in Room + DataStore

---

## Documentation Maintenance Policy

**Docs give context; code holds the data.** Never copy what a symbol, string resource, constant or type already states (field lists, enum values, defaults, UI wording, numeric cadences, hex or dp values, layout). Point to the symbol or file instead. Keep the why: constraints, platform policy, tradeoffs, rejected approaches, and anything a reader cannot find in code.

Work is NOT complete until affected docs are updated where they state context. These files must stay accurate:

| File | Update when |
|------|-------------|
| `docs/architecture.md` — module table | Adding or removing a Gradle module (also update `docs/architecture.md` for architecture pattern changes) |
| `docs/domain-models.md` | A model's rationale or a cross-module rule changes (a new field or enum value needs no edit) |
| `docs/design-system.md` | A design rule or a use-when judgement changes (a new token or component needs no edit) |
| `docs/features/<feature>.md` | Adding or removing a feature, or its rationale or a constraint changes |
| `docs/features/export-import.md` | The import/export scope or its rationale changes |
| `README.md` — feature list | Adding or removing a user-visible feature |
| `docs/wiki/<feature>.html` | Adding or changing any user-visible feature (new page: follow `docs/wiki/CONTRIBUTING.md`) |
| `app/src/androidTest/kotlin/com/locationjoystick/app/smoke/` (docs/testing.md) | Any app UI or flow change: a label, content description, screen, onboarding step or default the smoke tests tap or assert. Update the test in the same commit; `make smoke-test` must stay green. |
| `scripts/release_smoke.py` (docs/testing.md) | Renaming or removing a main screen or the label that opens it, or an onboarding label it taps. Run `make release-smoke`. |
| `scripts/screenshot-gallery.sh` | Renaming, moving, or reordering any UI element it taps (labels, content descriptions, screen flow, defaults such as a FAB or setting that ships off). Run the affected step with `make screenshot` args `--auto --steps <N>` and confirm no `Could not find UI element` warning. |
| `docs/wiki/changelog/<version>.json` + `docs/wiki/changelog.html` (docs/features/whats-new.md) | Every `feat` or `fix` commit with a user-visible change. Add the entry to the next version's JSON in the same commit, then run `make wiki-changelog`. The JSON is the only authored source: it feeds the in-app What's New popup and the generated HTML. `make lint` fails when the next version's JSON is missing. |

Rules:
- Doc changes go in the same commit as the code change, not a follow-up.
- Wiki pages are for **app users, not developers**: no code symbols, class names, Android internals or library names.
- Wiki prose must pass the audience test in `docs/wiki/CONTRIBUTING.md`: could a non-technical user understand every sentence? If not, rewrite.
- **README.md and the wiki are user-facing, not developer docs.** Wiki is the source of truth for feature detail; README only covers what the app does, how to install it, and how to join the Discord — for everything else, link to the wiki or to AGENTS.md/CONTRIBUTING.md. Write both in plain English: short sentences, no code symbols, no class/module names, no build steps. Assume the reader already knows how to install an app. Developer-facing detail (build steps, architecture, tech stack) goes in CONTRIBUTING.md/AGENTS.md, never README.md.

### Docs carry no session data

This repo is public and open source. It is not tied to any game, device or debugging session. Docs, code comments and commit messages never contain:

- Device models, serial numbers, OS builds or screen sizes from a test phone. Write "the test phone".
- Game or app versions, in-game text, usernames or account details. Write "the target app".
- Calendar dates of a run, a decision or a measurement. Git history holds the date. A dated read of an outside source, such as a licence page, is the one exception.
- Raw measurements from one run: timings, battery or CPU figures, error distances, logcat lines, per-city or per-row result tables. State the conclusion and the constraint it set.
- Names of people or roles, such as "the lead" or "the owner", and "decided with" lines.
- Investigation or debug logs. Do not commit one. Keep raw data in the git-ignored `scripts/registration-bench/` or in the scratchpad.

A game name is allowed only where the product itself names it: the game setup options, their strings and tests, and the guided-path docs. The source URLs of `scripts/refresh_hot.py` also carry it. Everywhere else write "the game". `docs/wiki/CONTRIBUTING.md` holds the wiki rule.

---

## Pre-Commit Validation Policy

Work is NOT complete until lint and test passes.

```bash
make format
make lint
make test
```

To verify the AAB builds locally (manual Play Store upload — no automated CI deployment):

```bash
make bundle
```

Rules:
- Fix every lint error before declaring done. Warnings acceptable; errors not.
- While you iterate, run one module's tests. Run all three before a commit.
- If check fails, fix root cause. Don't suppress unless genuine false positive + inline comment explaining why.
- Never suppress `Errors` category rules. Never batch-suppress with `@file:Suppress`.
- Never add co-authoring or "Claude-Sessions" to the commit
- If the disk is full, run `make clean` or clear the previous gradle caches.

---

## Architecture

→ See docs/architecture.md

---

## Constants

→ See docs/constants.md

---

## Feature Specifications

One doc per feature in `docs/features/`. Read it before you change the feature.

Working memory for long-running features: a feature doc with a "Status" line is the memory between sessions. Before work on it, read that section and its backlog epic (`radin backlog show`). Before a session ends, update the status, the open work and any kill there, and update the epic's entries through `radin backlog`. Write the rationale and each constraint, not the measurements.

---

## Domain Models

→ See docs/domain-models.md

---

## Design System

→ See docs/design-system.md

Any UI or UX change must respect docs/design-system.md.

---

## Key Services

Each service, coordinator and repository states its job in its class KDoc. Find it by name. Rules that cross classes:

- Every teleport goes through `TeleportUseCase`, so all paths share persistence and cooldown.
- `MockLocationService` starts only through `MockLocationServiceStarter`, which checks the location permission first.
- Collaborators send events to `SpoofingStateMachine`, never states.
- `AgpsResetter` and `RealPositionSnapshotter` run before the mock provider registers.

---

## Permissions

→ See docs/permissions.md

---

## Technical Constraints

→ See docs/technical-constraints.md

GitHub-only code goes in `app/src/github` and nowhere else. The Play AAB must never gain it, and `make bundle` fails when it does. See "Build flavors" in docs/architecture.md.

Before changing maps, read docs/features/map-tiles.md. Initialize MapLibre through `MapTileHttp.install`, construct maps through `createMapView`/`rememberMapView`, retain tile-client concurrency and R8 rules, and use `rememberMapView(overlay = true)` for overlay maps.

---

## Code Style Rules

→ See docs/code-style.md

### Explicit state machines

Model a lifecycle as one state value, never as several flags. Flags that change together allow combinations that must never happen, such as "paused but not running" or a stale `resumeFrom` after a stop. Each writer must then reset every flag by hand, and one forgotten reset is a bug.

Treat these as an implicit state machine and refactor them:

- Two or more booleans, nullable fields or `Job?` handles that a lifecycle sets and clears together.
- A comment such as "true while X and not Y", or a guard that checks several flags at once.
- Raw `state.value = X` writes from several places with no check of the current state.

The pattern:

- One `sealed interface` (or an `enum` when no state carries data). Each state carries only the data valid in it.
- One owner holds one `MutableStateFlow` or `@Volatile var` of that type.
- Every change goes through one transition function with an exhaustive `when`. That function ignores and logs an illegal transition.
- Derived booleans are extension properties on the state, never stored fields.
- One unit test per legal transition and one per rejected transition.

Settings and options (`isLooping`, `hideTeleportFeatures`) are configuration, not state. Leave them as fields. `WalkMode` (`:core:location`) is the in-repo model to copy, with its derived properties in `MapSharedState.kt`.

```kotlin
// Bad: three fields, and "paused with no job" is a legal value.
private var activeJob: Job? = null
private var isPaused = false
private var resumeFrom: LatLng? = null

// Good: each state holds only what is valid in it.
sealed interface RoamingState {
    data object Idle : RoamingState
    data class Running(val job: Job) : RoamingState
    data class Paused(val job: Job, val resumeFrom: LatLng?) : RoamingState
}

private val state = MutableStateFlow<RoamingState>(RoamingState.Idle)

fun pause() = transition { s -> if (s is RoamingState.Running) RoamingState.Paused(s.job, null) else null }

private inline fun transition(next: (RoamingState) -> RoamingState?) {
    state.update { current -> next(current) ?: current.also { Log.w(TAG, "ignored transition from $it") } }
}

val RoamingState.isPaused: Boolean get() = this is RoamingState.Paused
```

---

## Testing Strategy

→ See docs/testing.md

Agents that need a device (smoke tests, screenshots, live checks) follow "Driving the app on a device" in docs/testing.md. Never ask the user for device state.

### Verification without the user (backlog tasks)

Before you commit, run the checks in the `verify` skill (`.claude/skills/verify/SKILL.md`).

A backlog task (radin) never ends `blocked`, `inconclusive` or "needs a live check from the user". The agent verifies the task itself:

1. Run `adb devices`. Any attached device or emulator qualifies.
2. Device attached: the agent runs the check. Run `make smoke-test-one` for the affected screen, drive the flow over adb (docs/testing.md), and read `adb logcat` and `dumpsys` for the result. Unlock, grant, relaunch and recover without asking.
3. No device: the test harness is the proof. Write or extend the unit or integration test so it goes red, then green. Run `make format`, `make lint` and `make test`. Mark the limit in the commit body ("not run on a device"). Do not park the task.
4. A step the agent cannot do over adb (for example tapping Accept on the accessibility disclosure) is not a blocker. Test the layer below it, or state the exact limit in the task note and finish the rest.
5. A force-stop or fresh install can land on onboarding. The agent completes it over adb (docs/testing.md, "Driving the app on a device") and never asks the user.
6. Ask the user only for a product decision that code, docs and tests cannot settle. Never ask for a device action, a screenshot, a log paste or a "does it look right" confirmation.

---

## Website (GitHub Pages)

Static site at `docs/wiki/`. `make wiki-serve` serves it at http://localhost:8080.

- Read `docs/wiki/CONTRIBUTING.md` before you edit a page. `NAV_ITEMS` in `docs/wiki/wiki-init.js` is the only page list to edit by hand, with `sitemap.xml` and `llms.txt`.
- Refresh screenshots with the `screenshots` skill, and commit them with the UI change. A page references a screenshot by its number, so rename both together. The header of `scripts/screenshot-gallery.sh` covers the Play images.
- Never hand-edit `changelog.html` or `docs/wiki/screenshots/marketing/`: scripts generate both.
- Load no external resource for page content: no CDN font and no JS library. `wiki-init.js` may load DocSearch and the GitHub star count.
- Invoke `/frontend-design:frontend-design` for a visual redesign, then check every page with `make wiki-serve`.
