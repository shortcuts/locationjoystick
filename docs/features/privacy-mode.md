# Privacy Mode

GitHub APK only. The Play build has none of this code, and its manifest declares no install or delete permission.

## Why GitHub only

Installing another app needs `REQUEST_INSTALL_PACKAGES`. Play policy restricts it, so `play` must not hold it. `scripts/check_play_strip.py` fails `make bundle` when the AAB gains it, or `REQUEST_DELETE_PACKAGES`, or the signing libraries.

## What it does

It rewrites the installed APK into a clone under a random package ID, a user-chosen name and a shifted icon hue. It hides the package name, the label and the icon colours from other apps. The icon hue shift covers background and glyph with one record hue. The clone drops the `locationjoystick` scheme filter and the verified-link filter, because the host's asset-links file lists the original's signature. It also drops the intent filters of the external teleport shim, so the clone never answers the same teleport command as the original.

## Remaining leaks

- The dex is untouched, so the inner component names and class names still carry the original name. Renaming them is a separate spike.
- The accessibility-service entry in system settings keeps the original service class name.
- The widget module ships its own unshifted icon image (`ic_app_launcher`) inside the clone.
- The mock-location setting stays visible to apps that read it.

The disclosure and the wiki page say so.

## Decisions

- **Opt-in.** The Settings card shows in every `github` build. A switch on its screen, off by default, gates the controls. A one-time disclosure runs when the switch first turns on.
- **Switch storage.** `PrivacyFlagsStore`, a file outside `AppSettings`. The flag exists in `github` only, and `AppSettings` is shared with Play and the export. It sits outside `privacy-clone/`, so Remove keeps it.
- **Switch off keeps the clone.** The switch is a visibility switch. Destroying the key on a toggle would orphan an installed clone.
- **One clone.** Update reuses the package ID, hue and signing key, so the system accepts it as an update. Update also renames.
- **Hidden inside a clone.** `SettingsExtension.isAvailable` is false when `packageName` differs from `BuildConfig.APPLICATION_ID`. A clone would otherwise offer to clone itself with an empty store. The builder never rewrites dex, so `BuildConfig` keeps the original ID.
- **Install hand-off.** `PackageInstaller` with a user confirm. The UI starts the confirm screen, because a receiver start from the background is blocked on API 34. The result flow has no replay, so leaving the screen mid-install loses the status.
- **Install permission checked before the build.** A missing "Install unknown apps" grant sends the user to that system screen. The user taps Start again. An automatic resume would run a hidden 57 MB build on return from a system screen.
- **Remove uses the result code.** `ACTION_UNINSTALL_PACKAGE` with `EXTRA_RETURN_RESULT`. `RESULT_OK` and `RESULT_FIRST_USER` (the clone is already gone) clear the key and record. Detecting an installed clone would need `QUERY_ALL_PACKAGES`, a heavier permission than this flow needs.
- **The original stays.** The app never uninstalls itself. The post-install note tells the user how to move data and that they may uninstall the original.
- **The copy updates itself.** Settings, App update (`AppUpdater`) downloads the latest GitHub release APK in both the original and a copy. A copy rewrites that APK with its own record and signs it with its own key. Before, only the original could update a copy, so uninstalling the original stranded the copy on its version.
- **The key travels inside the copy.** The builder adds the record, the key and the original's signer digests as an APK asset. The copy moves them to its private store at its first update. Its own rewrite omits the asset, so the key leaves the APK at that update. Until then, an app that can see the copy can read the key from its APK; Android still asks the user to confirm any install. The safer alternative, a hand-off from the original at first launch, fails when the user uninstalls the original before opening the copy.
- **System installer fallback.** Some phone makers abort a session that an app commits to update itself, for example with "Self update is blocked by unknown source package". The same APK installs when the system installer opens it. An aborted or blocked status keeps the APK and offers that hand-off through the FileProvider. Only the GitHub flavor's `file_paths.xml` shares the cache path, so the Play AAB does not gain it. The fallback stays a button: the user's own Cancel also reports aborted, and an automatic hand-off would reopen the installer after the user said no.
- **Signer check before install.** A download installs only when its signers match the original's: the installed signers in the original, the stored digests in a copy. A copy cannot read the original's signature from its own APK, because its own key signs it.
- **Key per device.** The clone key never enters an export or QR transfer. See [export-import.md](export-import.md).
- **R8.** `app/proguard-rules.pro` keeps ARSCLib, apksig and BouncyCastle. R8 removed the builder when nothing called it, and these libraries reach classes by reflection and provider lookup.

## Stored state

`filesDir/privacy-clone/` holds the clone record and key (`CloneStore`), and in a copy also the original's signer digests. `filesDir/privacy-mode/flags.properties` holds the switch. `cacheDir/privacy-clone/clone.apk` is deleted at each terminal install status, except aborted and blocked, which keep it for the system installer fallback. App update writes its APK to the same path, so the same cleanup covers it.
