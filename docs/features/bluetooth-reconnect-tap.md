# Bluetooth Reconnect Tap

**Status:** Implemented, off by default. The tap is proven; its success rate is not measured (see "Reliability proof").

## Goal

Reconnect a Bluetooth companion device by automating the on-screen tap in the other app, with the lowest practical chance of detection. The tap is the only automated action. The Bluetooth connection itself is never driven through the Bluetooth API.

## Hard rule

Nothing is injected into, hooked into, patched in, or read from the target app's process or memory. Any approach that needs that is out of scope.

The only data taken from the target app is the pixels on screen, captured the same way as the tap-to-walk automatic fit ([tap-to-walk.md](tap-to-walk.md), "Screen access").

## Why this tap path

Four paths were considered:

- **Accessibility gesture dispatch:** chosen. The accessibility service is already enabled and disclosed for screenshots. A tap adds no permission prompt, no helper app, and no new entry in the enabled-services list. It is the only path that reaches the target app without injection, shell access or reading its view tree.
- **Shell or privileged input** (wireless debugging, a helper app, root): rejected. It needs a setup the app does not have, and a dependency outside the app. That conflicts with offline-first and no-setup use.
- **Node click** (performing a click on a view node): rejected. It reads another app's view tree, which the hard rule forbids. The game also exposes few or no nodes, so it would not work anyway.
- **Platform injection, automation instrumentation, or an overlay that passes touches through:** not possible for a normal app. Injection needs a permission only system apps hold. Instrumentation conflicts with an enabled accessibility service. An overlay cannot synthesise touches for another window.

The Bluetooth API reconnect is out of scope by definition of the task.

What the target app can observe on the chosen path: the enabled-services list (already non-empty on real devices, so this app's service adds nothing new), event flags on gesture-originated touches, the event's device and tool type, and the timing. Timing is the main lever, and the tap policy below controls it.

## Play policy

Gesture use under an accessibility service that does not declare itself an accessibility tool is a review risk. Mitigations: off by default, a separate opt-in switch, one disclosure that names the periodic screenshot, the tap and the game-only rule (enforced by Gate below), and no tap on any state other than a confident "off".

## Gate

A check (screenshot or tap) runs only while the screen is interactive and the foreground window belongs to the hardcoded game package (`AppConstants.GameConstants`). Without it the loop screenshotted whatever app was in front, which broke the narrow use the disclosure promises, and the shape-based detector could tap a lookalike control in another app. The foreground package comes from window-state-changed events, reading only the event's package name, never the view tree (hard rule above). The gate is re-checked before every capture and every tap, so a tap never lands after the user switched apps. Our Tap to Walk overlay also closes the reconnect gate: it takes every touch, so an injected gesture would land on it and walk the player. It does not close the foreground check that auto-fit uses, because learning runs while the overlay is up. A run cut short by the gate is neutral for the failure streak, unless a tap was already delivered: the game counts that tap as a connect attempt, so the run ends `FAILED` and spends the budget. Otherwise a user who leaves the game after each tap would let taps pass the prompt threshold uncounted. The soft keyboard raises a window-state event with its own package when it shows and none when it hides, so events from an enabled input method never change the foreground package. Without that rule the gate stayed closed after every typed search. The package list is read per event from the input method manager, so a keyboard change needs no cache reset. The alternative, listing windows to find the game, needs the interactive-windows capability, which is a Play review risk.

No extra event type or window-content capability is subscribed. On the test phone the game raises a window-state event after the shade closes, and the lock screen raises one from the system UI, so the foreground package already follows both. A device that raises no such event needs a keyguard check. No picker: one game, no extra setup.

Limit: the foreground package is empty after a service start and stays empty until a window-state event arrives. After an app update, a crash or a service toggle while the game is already in front, the gate stays closed until the user switches away and back. Window-content access would remove this, but it is a Play review risk, so the limit stays and the wiki gives the workaround. The app cannot tell this stuck state, or the Recents-then-Back case below, from the user using another app, so it sends no notice for either: the gate-closed notice in "Failure notification" only fires while the game itself is the foreground package. Notifying on another app, or on an empty package, meant a notice after every long stretch of other phone use while the setting was on, even on days with no play. This was chosen over any new capability or event type: it adds nothing for the user to grant and works on any device.

## Recognising the control

The control is located and classified from a screenshot, every run, with no fixed colours.

- The control is found by shape: two stacked half-discs with a dot across the split. Its size is a fraction of the short screen side, not the width. The target app scales its HUD with the short side in pixels, not with dp: a forced display size of 720x1600 and 1440x3200, and a forced density of 240 and 600, all left the dot at the same fraction of the short side on the test phone. So one fraction holds on every phone, and a width fraction would only break on a wide canvas (unfolded foldable, landscape tablet), which a synthetic landscape canvas confirmed. No real foldable or tablet recording exists.
- A shape alone is not proof. The Max Potion icon of the item bag, a white cap over a blue bottle with a dot, read as an OFF ball, and two taps opened that item (1440x3200). The game anchors the ball to the right edge at a fixed fraction of the short side, and a bag column sits further in, so a ball too far from that edge is ignored (`MAX_RIGHT_INSET`).
- The game's item reward pill slides over the ball while the companion spins a stop. It hides a half and the strip under the dot, so no whole ball is found and the read was null in up to a quarter of the reads with the companion active. The detector therefore takes the last control read as a hint: a green dot of the right size at that spot reads ON with no whole ball. The hint never reads OFF or SEARCHING, so it adds no tap path. A stale hint (HUD moved) only reads null, as before.
- The OFF ball is translucent, so its lower half takes on the colour of the map behind it. Over a background of the same colour (a pale sky, a blue skyline) the half and the background form one flat region that is too wide to be a half, and the read was null on every check. When no whole lower half sits under an upper half, the detector therefore clips each region below it to the disc the upper half sets, and keeps the clipped part as the lower half only if it fills most of that half-disc. The dot and thin strips fill far less, so they never pass. Every measure is a fraction of the upper half, so it holds on every screen size.
- Its state comes from the centre dot alone, measured in that same screenshot, so theme, brightness and tint do not matter. A green dot is on. A non-green dot that is darker than the ball's lower half is off. Every accessory shares the symbol, but the half-disc colours differ between accessories, so the detector reads neither half. The off dot is dark relative to the ball, not neutral gray: in the fixture it is a dark blue, so a saturation test would read it as unknown. There is no per-device calibration.
- The game's own search draws a near-white arc that spins around an OFF ball. The detector reads it as searching, from near-white pixels in a band of 1.15 to 1.55 ball radii, counted in 24 sectors because the arc moves. Thresholds sit between 9 to 12 sectors (ring frames) and 0 (idle OFF frames), measured on one device (`RING_MIN_SECTORS`). A pale sky behind a translucent OFF ball is near-white too and read as a ring, which never taps. So a sector counts only when the band is brighter than the band just outside it (`RING_MIN_CONTRAST`): the arc stands out from the map, a sky does not. A ring missed over a pale sky only reads OFF, and a tap during the game's own search does not cancel the connect (see "Reliability proof"). Searching is checked only on a ball that already reads OFF, so it never hides ON.
- The result is one of on, off, searching or unknown. Unknown covers "not found" and any colour set that fits neither state. **Unknown never taps.**

The search region is the top-right of the screen, where the target app puts the control. The target app's HUD moves between versions, so the region must be re-measured when it changes. A moved HUD makes classification fail safely (unknown), but reconnect then stops until the region is updated.

## Tap policy

The policy exists to avoid a tap that turns a connected companion off.

- Tap only when the control reads off, confirmed by two screenshots a short time apart.
- Make one tap per check. After it, wait one fixed `POST_TAP_WAIT_MS` for the game to load, then take `POST_TAP_READS` reads. An on read ends the run as `RECONNECTED`. Otherwise the run ends as `FAILED`: no second tap in the same run. The reads close the window at about 16 s after the tap: on the test phones the first read at 10 s already read on, and a read costs a fraction of a second, so the extra reads only protect a slow connect from spending a budget tap.
- Take a fresh read right before the tap. A companion that connects during the pause must not be tapped away.
- A read that returns nothing is unknown, never "connected". Before the tap it ends the run as `NOT_FOUND`. After the tap it counts as not on, so the run ends as `FAILED`. `FAILED` needs a delivered tap and no on read.
- A null read in the confirm phase (before any tap) waits `UNSURE_RETRY_DELAY_MS`, then repeats both confirm reads. A popup that slides over the ball, or fades in, can hide the control for a moment. Only a second null ends the run as `NOT_FOUND`.
- A tap the system cancels or rejects (for example a finger on the screen) does not count. A run with no delivered tap ends as `GATE_CLOSED`, so it stays neutral.
- A random jitter pause precedes the tap. The tap position and gesture duration are randomised within bounds, so taps do not repeat the same timing. Tune them only against reliability evidence.

## Reliability proof

**Result: proven on three devices.** Each of three phones, with three screen sizes, read OFF after a scripted disconnect, tapped once and reconnected on the current build. Repeat counts are small, so the rate is not a measurement.

What the proof established:

- The tap fixes a disconnect in nearly every cycle. The one failure was a connect that showed on after the post-tap read window closed. Under the current policy such a connect also ends `FAILED`, and the next check reads on and resets the budget.
- With the companion already on, checks make zero taps.
- With the screen off, the game reconnects by itself when it resumes, so that block does not test the tap.
- A retap while the game still connects does not cancel the connect.
- While the game searches, it draws a ring around the ball. Taps during that search right after a disconnect often did nothing, so the runner waits the ring out (`readSettled`, `SEARCH_MAX_WAIT_MS`) and never taps or counts it. This is safe because a tap during our own ring did not cancel the connect, so the wait only costs time. Past the cap a read counts as unknown.
- After Recents and then Back, the gate can stay closed, because the game sent no new window event, until the game is relaunched. No notice covers this case: the foreground package names another app, which the notice treats as the user being elsewhere (see "Gate").

Older runs predate the re-read logic and the null-read fixes. Their taps-while-on failures do not apply to the current build. Accessory variants other than the one tested are untested.

The scripted disconnect is an adapter off and on. It does not need the accessory in reach or a button press. The Bluetooth stack unpairs the accessory when the adapter returns, not the game, and the game pairs it again by itself when the tap reconnects. The returning adapter raises a system window event that the game never answers, so the gate stays closed. The harness opens and closes the notification shade to make the game raise its own event. The earlier belief that every scripted disconnect strands the accessory unpaired was wrong. Do not use another automation on the same phone during a run: it moves the game away from the map and the reads return unknown.

The earlier failures were a timing fault, not a detection fault. The first tap run read the control too soon after a tap, so a slow connection looked like a failure and was tapped again, toggling the companion away. The fix is the repeated read after a tap.

The reconnect matrix script in `scripts/` runs the proof. Its raw rows are not committed. Each row stores the tap-to-link and tap-to-services seconds, read from the phone's Bluetooth history, because the per-cycle `logcat -c` erases the log.

## Benchmark

`make reconnect-bench` measures the detector's failure rate on a labelled frame corpus. A frame fails when the read could cost the user: an OFF frame that does not read OFF (no reconnect tap), or an ON or no-control frame that reads OFF (a tap that is not a reconnect). A search-ring frame never fails, and an ON frame read as no control is neutral. Every frame also runs on other screen sizes, scaled by the short side as the game scales its HUD. Whole cycles or short burst chunks go to one side of a fixed held-out split, so tuning never sees a near copy of a held-out frame.

The frames stay in the gitignored `scripts/reconnect-matrix/`, so the bench is not part of `make test`. `scripts/reconnect_bench.py capture` adds a burst from a phone with the game in front, keeping only the search window. The file name carries the companion link state, which lags the screen, so every captured frame needs a human read: `sheet` draws the frames and `overrides.csv` holds the corrected truth. The matrix shots and the spinner bursts do not record the full screen size, so `label` reads it from `screens.txt` in the same folder. The script names the format when the file is missing.

Conclusion so far: the detector has no failing frame on the corpus, which spans two screen sizes, day and night maps, the search ring, popups, map objects over the ball and game menus. A tenfold gain cannot be shown on it. The corpus covers one game location and one accessory, so a new failure mode needs new frames before a detector change can be judged.

## Tap budget

The game opens a prompt after too many consecutive failed connects, and the user must not see it. Each tap is a connect attempt, so the app spends at most `MAX_FAILED_TAPS_PER_OUTAGE` failed taps per outage, then stops tapping.

- `ReconnectFailureStreak` is the budget. Each `FAILED` run spends one tap; `exhausted` turns true at the limit.
- Once exhausted, a check still reads the control but returns `PAUSED` instead of tapping when it reads off. Reads are the only way to see on again.
- `RECONNECTED` and `NOT_OFF` reset the budget: the companion is connected. Turning the setting off and on resets it too.
- `NOT_FOUND`, `GATE_CLOSED` and `PAUSED` keep the budget.
- Debug builds ignore the budget, because the reliability matrix needs hundreds of unattended cycles at a steady short interval.
- The check interval is a flat `CHECK_INTERVAL_MS`. The old doubling backoff is gone: so few taps per outage leave nothing for it to protect.
- A late connect (after the post-tap reads end, about 16 s after the tap) ends `FAILED` and counts. The next check reads on and resets the budget.
- Prompt threshold: the game shows its prompt after the fourth failed connect in one outage, so the budget is one tap below it. Three counted outages with the accessory powered off gave the same count each time. An adapter toggle cannot reproduce it, because the game reconnects in seconds; only a physically unreachable accessory fails every tap. Re-measure when the game updates.

## Battery and CPU cost

The check costs a few seconds of CPU per 10 minutes and a fraction of a percent of the battery per hour. Method and walking figures: [tap-to-walk.md](tap-to-walk.md), "Ground map: flow-measured".

- A check runs about every 25 s, not every `CHECK_INTERVAL_MS`: with no control found, the first read is repeated after `UNSURE_RETRY_DELAY_MS`.
- A found control adds a second read, and an outage adds taps. On the test phones a read takes about 0.2 s of wall time, mostly the screenshot and its software copy.

Verdict: neither feature hurts battery or performance enough to act. Any optimization needs its own backlog entry.

## Failure notification

The check runs in the background, so the user cannot see it fail. `ReconnectFailureStreak` counts consecutive `FAILED` runs and tells the service to post one notification per streak. `FAILURE_NOTIFY_THRESHOLD` equals the tap budget, so the notice appears when reconnect stops tapping. `NOT_OFF` means the control read on, so it re-arms the streak like `RECONNECTED`: a user who reconnects by hand must not carry old failures into the next outage. `NOT_FOUND`, `GATE_CLOSED` and `PAUSED` stay neutral for the failure streak. `ReconnectGateClosedStreak` covers a closed gate: after `GATE_CLOSED_NOTIFY_MS` of consecutive `GATE_CLOSED` results with the screen on and the game as the foreground package, the service posts one notice on the same channel. In practice that is Tap to Walk left on over the game. Another app, or an empty package, never counts (see "Gate"). A closed result with the screen off, with another foreground package, or any other result, ends the streak; any result other than `GATE_CLOSED` clears the notice, but a screen-off closed result leaves it up. All streaks reset when the loop turns off. The service cancels the failed notice on `RECONNECTED` or `NOT_OFF`, and the not-found notice whenever the control is found again. Turning the loop off or unbinding cancels all three, so no stale notice outlives its cause. The streak is in memory only; a process restart at worst delays one notification. `ReconnectNotFoundStreak` covers the case NOT_OFF hides: the game is in front (the gate) yet the first read finds no control for `NOT_FOUND_NOTIFY_MS` in a row, which means the HUD moved or the colours changed and reconnect has silently stopped. It posts one notification per streak on the same channel; any other result, including a closed gate, re-arms it. Also in memory only. The notification has its own channel because the foreground-service channels are silent or hidden.

## Status line

The widget's Debug stats block shows the last check's result because the loop is invisible otherwise. It appears only while Debug stats and Reconnect accessory are both on. It travels through `ScreenCaptureSource` (the existing service-to-core bridge), in memory only: a persisted "last check" would mislead after a reboot, so it clears when the loop stops or the service unbinds. `GATE_CLOSED` is its own result so "game not in front" is not read as "connected"; both streaks treat it as neutral. The result also reaches the Control API as `reconnect` (result name and age, not an epoch, because phone clocks differ): the leader reads its own on `/state`, and a follower sends its on the poll so the leader lists it in `followerStates`. There is no reopen command, since the gate reopens itself. Each check has a timeout (`CHECK_TIMEOUT_MS`): a screenshot or gesture callback the system never fires would otherwise hang the loop with no log line. A timed-out check logs a warning and the next interval retries. A check timed out after a delivered tap still records `FAILED`, so the tap spends the budget like any other. The loop also logs each change between active and gated off, so a gated-off loop reads differently from a dead one.

## Blind-spot crops

A scripted disconnect shows the OFF control only for the seconds before the game reconnects, so frames cannot be gathered on demand. A debug build instead saves the search crop (`NoControlCropArchive`) whenever the gate is open and a read finds no control, and normal play then shows the next blind spot. Debug builds only: a release build keeps nothing from the screen, so Play policy and the disclosure stay unchanged. Pull the PNGs from the app's external files folder with `adb pull`. The folder is capped and a near-identical crop is skipped, so a long session cannot fill the disk.

## Open work

- Run the proof on an accessory variant other than the one tested.

## Open risks

- Play review of the gesture capability (see above).
- A popup that is already open and static, with the control still visible, reads OFF on both confirm reads and can be tapped. The detector reads a dimmed control as OFF by design, and no popup detector is planned.
- Heads-up notification over the ball: the ball sits where heads-up banners slide in, and the service listens only to window-state events, which a banner may not raise. A tap between the last read and the gesture could open the banner. Not measured yet: `scripts/reconnect_matrix.py headsup` (debug build, `HeadsUpProbeReceiver`) posts a banner at 0 to 2 s after the first OFF read and records hits. Run it before deciding on a fix.
- Target app changes: a HUD move or colour change needs the region re-measured. Unknown prevents false taps, but reconnect stops until fixed; the not-found notification (see "Failure notification") tells the user.

Both features share one screenshot budget ([tap-to-walk.md](tap-to-walk.md)): every screenshot is serialized and spaced, because the platform rejects shots taken too close together. Reconnect reads only the detector's search region, off the main thread.

## Setting over adb

An adb broadcast can switch the setting on or off (see "Local control over adb" in [group-sync.md](group-sync.md)). It cannot accept the disclosure or grant the accessibility service, so reconnect stays gated until the user does both.

## Guided path

On the path that hides it, the Reconnect accessory section is hidden. The stored setting is untouched. See [guided-paths.md](guided-paths.md).
