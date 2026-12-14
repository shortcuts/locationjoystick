# Play Review Prompt (Play build only)

The Play build asks once for a Google Play rating, after the user has had a few successes with the app. Google Play draws and quotas the dialog through its In-App Review API.

Key files: `ReviewPrompt`, `ReviewPromptStore` and `ReviewPromptState.kt` in `app/src/play`, and the `MainActivityExtension` seam in the app module.

## Why Play only

The GitHub APK is installed outside Play, where the review API does nothing. The Play review library is a `play`-only dependency, so the APK does not carry it. `MainActivityExtension` is an empty Hilt multibinding in main. The `play` source set binds the prompt into it, and the `github` set binds nothing. This copies the `SettingsExtension` seam in "Build flavors" in [architecture.md](../architecture.md).

## Trigger rule

- A finished route replay or roam counts as a success. A finished walk does not, because tap to walk makes many short walks.
- The prompt is due after a fixed number of successes, on a later day than the first success. One long first session is not yet a returning user.
- The prompt never shows before onboarding is complete.
- The prompt shows only while the main screen is in front, because the review flow needs a resumed activity. A success while the user is in another app makes the prompt due; it shows at the next return to the app.
- The app asks once. The "asked" flag is written before the request, because Play reports no outcome and a failed request must not retry on every return.

## Storage and privacy

The counters live in their own DataStore file, not in the app settings store. GitHub builds and exports never see them. The app sends nothing for the prompt: the Play Store app owns the dialog and its traffic.

The prompt is not a teleport feature, so "Hide teleport features" and the game setup paths do not change it.

## Not shown on a sideloaded Play build

Google Play shows the dialog only for an install from Play. A debug or sideloaded `play` build logs the request (tag `ReviewPrompt`) and shows nothing.
