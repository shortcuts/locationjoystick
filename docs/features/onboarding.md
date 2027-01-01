# Onboarding

Multi-step first-run flow. Completion is one stored flag. The module is the onboarding feature.

Key files: the onboarding screen and view model in `:feature:onboarding:impl`.

## Steps

The flow is one route. A local flag inside it switches between two screens. There is no separate welcome screen: the header is the welcome. Back on the path picker returns to the permission screen.

Screen 1 asks for two things, in order:

1. Fine location permission.
2. Mock location. One card shows only the step that is still missing: first turn on Developer options, then choose the app. With Developer options off, Android refuses to open that page and returns at once, so a button to it is a dead end. Both buttons ask Settings to scroll to the right row. That extra is not a public API, so the text must make sense without it.

The overlay and notification permissions are not part of setup, because nothing needs them before spoofing runs. See "Permissions asked after setup".

Before any of these, on a fresh install, the accessibility disclosure is shown on every API level. It is shown until the user answers. Accept, Decline and Skip each record an answer, so it never returns. The disclosure's full rules are in [tap-to-walk.md](tap-to-walk.md), "Prominent Disclosure". Installs that already finished onboarding never see it.

Screen 2 is the path picker. It has no skip, and finishing it is what marks onboarding complete.

- Choose a guided path. Default is preselected. The paths and what they hide are in [guided-paths.md](guided-paths.md).
- One line says that some GPS-based games refuse a fake location without root. It stands once for the whole step and names no game.
- An optional row picks the app to open on Start. It is the same picker and the same stored setting as in General settings, and it stays on None even when a game path is chosen. See [mock-location.md](mock-location.md), "Open an app on Start".
- An optional Tap to Walk card is shown on paths that use Tap to Walk. It is not required to continue. Its disclosure can also appear here as a fallback, if the user did not answer on screen 1.

The finish button is pinned under the scrolling content, so optional rows never push it off a small screen.

The progress label counts granted permissions on screen 1. The picker always shows the last step.

A language choice sits in the header of both screens, outside the step count. See [localization.md](localization.md).

## Permission checks

Each permission has its own check: the platform permission check for location, and the app-ops check for mock location.

There is no manual "check again" button. The screen re-runs every check when it resumes, so returning from system settings updates every card without a tap.

## Mock location skip

Some mock-location apps are not detected by the app-ops check, so the check reports "not allowed" even though spoofing works. The mock step therefore has a skip action, behind a warning that most devices need the check to pass.

The skip is an onboarding-only action. There is no setting to turn the check back on, short of a fresh install or a full reset ([export-import.md](export-import.md)).

The skip is stored and honoured in two places. The onboarding checks treat the step as done. The navigation gate also reads it, so a user who skipped is never sent back to onboarding.

## Permissions asked after setup

- **Overlay:** a card on the main screens offers it while spoofing runs without it. "Not now" holds until the app restarts, because nothing else in the app offers this permission. A grant shows the joystick and widget at once.
- **Notifications:** Android's dialog opens at the first Start. A refusal changes nothing else.
- The first Start without the overlay permission does not open the app picked under "After Start, open". That app would cover the card and run without a joystick. Later starts open it, whatever the user answered.

## Revoking permissions after onboarding

Once onboarding is complete, revoking the overlay permission does not send the user back through onboarding. Only location and mock location still gate the app. The joystick and widget stay unavailable until the overlay permission returns, and everything else keeps working. Revoking location does send the user back, because nothing works without it.

## Navigation gate

The gate is one pure function: the app is reachable only when core permissions are granted and onboarding is complete. A first-run user cannot jump past the path picker by granting permissions, because only finishing the picker sets the flag.

A cold start with everything already granted still shows onboarding until the picker is finished. Installs that already finished it go straight to the main screen.

An adb command can also finish onboarding (see "Local control over adb" in [group-sync.md](group-sync.md)). The gate therefore watches the shown screen, not the start screen: an open onboarding screen closes when the flag is set from outside.

## Edge cases

- Only the mock location step can be skipped. Location must be granted. After a permanent location denial, Grant opens the app settings page, because Android no longer shows the dialog. A banner shows when a required permission is still missing.
- Permissions are re-checked on resume.
