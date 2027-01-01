# Mock Location Engine

Injects fake GPS into Android. Every app on the device receives the spoofed position as if it were real GPS.

Key files: the location service and the location repository in `:core:location` and `:core:data`.

## Global start and stop

Every screen shows one start/stop control, in the status banner or in the top bar, so spoofing can be driven from anywhere in the app, not only from the map. The control's label shows the place name when spoofing is off, so the user can see where a start would put them.

The control uses an immediate tap. It must not use a long press. A long press waits out the press timeout before it fires, so a firm first tap would show a toast instead of starting. The place name is already on the button, so a long-press toast would be redundant.

The control reads the spoofing state from one controller method. Feature view models do not depend on the controller for this, so a screen does not need the whole map dependency just to show the button.

## Core mechanics

- The position is pushed once per second, matching the cadence of real GPS.
- A teleport pushes one fix at once, so the map and other apps do not wait up to a second for the new position. Walking and joystick ticks stay on the one-second loop.
- Apps read the network and fused providers directly, so a GPS-only mock leaks the real position around it. The service registers test providers for all three and feeds each the same fix. Network and fused are best-effort: Android may refuse them, and that must not stop spoofing. Fused needs API 31.
- With Google Location Accuracy on, Play services' fused provider still mixes in its own Wi-Fi position and reports it unmarked, so apps that read it jump back to the real place. Our test providers cannot reach that path. With Location Accuracy off, Play services uses only GPS and sensors, and the fused output stays on the mock. `scripts/flp-leak-probe.sh` checks this on a device.

## Play services fused mock mode

An off-by-default switch also feeds each fix to Play services' fused provider in mock mode. Mock mode makes that provider report only our fixes, which closes the Wi-Fi leak above.

- **Off by default.** Hide-mock setups were not tested with it, and a game that reacts badly must be one switch away from the old behaviour.
- **Device-wide.** Mock mode affects every Play services client, so leaving a session must leave mock mode. A refused call turns the feature off until the next session instead of retrying each tick.
- **Outlives the process.** A force-stop leaves Play services in mock mode, frozen on the fake position. Every spoofing start with the switch off therefore clears it; Play services ignores the call when it is not in mock mode. A crash followed by no new start stays stuck until a start or a reboot.
- **No new flag.** Play services already marks its fused output as mock while our gps test provider feeds it, so the switch adds no mock-flagged fixes, only removes the unflagged real ones.
- **Optional dependency at runtime.** Without Play services the calls fail and spoofing goes on through the test providers alone.
- On stop, every test provider the service registered must be removed. Leaving it behind is a ghost provider that breaks real GPS until the next reboot.
- Another app may hold the mock slot. The start must catch that and show a clear error rather than crash. The same failure mid-session (the user changes the mock app) must also surface as the error state and stop the loop, because swallowing it leaks the real GPS to other apps.
- The elapsed-time stamp must increase on every fix. A fixed value makes apps discard the fixes.
- Accuracy must stay within a range. A value below the minimum is a known anti-cheat signal.

## Internal architecture

Each tick takes an immutable snapshot of the state. Building the fix from the snapshot, not from live fields, prevents a tick from mixing values written by two threads. The clock is read once per tick, and that same time is used for every value in the fix.

Building the fix is a pure function: it takes the snapshot and a random source, and returns a fix. It has no platform imports, so the logic runs in host unit tests with a fixed seed. Converting the fix to the platform type and pushing it is a separate step.

The steps that shape one fix run in this order. The order matters, because later steps depend on earlier ones:

1. Suspended-phase check (forces a stationary, unjittered fix for the tick).
2. Altitude walk.
3. Bearing hold.
4. Position jitter.
5. Warm-up accuracy envelope.
6. Accuracy perturbation.
7. Bearing accuracy.
8. Satellite extras.

The suspended-phase transitions are a pure function, so they can be tested without the service.

## Realism

Realism is a set of independent switches. Each one makes the fake fix look more like a real GPS fix, so apps that check for a perfectly static or perfectly exact position do not flag it. Defaults are in the settings model. Tuning values are in `AppConstants.RealismConstants`.

- **Bearing hold:** while stationary, report the last real heading, not zero. Real GPS keeps its last heading when it stops.
- **No bearing before first motion:** real GPS reports no heading until it has a fix with motion. The fix does the same, and keeps reporting heading after the first motion, even when still.
- **Dynamic bearing accuracy:** heading accuracy is poor when stopped (heading is undefined) and tightens as speed rises. A fixed value would look like a fake.
- **Altitude drift:** each tick draws a fresh offset around the base altitude. A running random walk drifted far beyond the configured radius, so the offset is not accumulated between ticks. A clamp keeps it within the radius.
- **Warm-up:** accuracy starts poor and converges over about half a minute. It starts once per session and does not restart on pause.
- **Satellite extras:** the fix carries satellite counts that change slowly.
- **Suspended mocking:** alternates normal movement with a stationary period, to mimic a device that loses and regains a fix. The fix is still pushed every second during the stationary period, so it never goes stale. Turned off in route and walk modes, where the movement is driven by the route. The stationary period repeats the last pushed position, or a teleport target. Dropping the jitter offset there jumped the fix by up to the jitter radius at each phase change.
- **Idle speed wobble:** most idle ticks report exactly zero speed, as real GPS does. A small share report a small wobble. The wobble is tied to its own setting, not to the speed profile, so changing the profile does not change idle noise.
- **Position jitter:** the offset wanders inside a radius, by small steps in a fresh direction each tick. It must not jump to a random point and back. A beeline to one target per leg looked like a bounce off the edge of the radius, so the heading is redrawn every tick. While moving, the disc is stretched along the direction of travel, because real GPS error is larger along the track.

### Why the stale-fix rule applies to every pause

Pausing a route, a walk or the spoofing must keep pushing a fix. Apps that see no fix for a while fall back to the real GPS, which exposes the real position. So every pause keeps the last position alive on the provider.

## Cached fix after Pause or Stop

Android can keep a removed test provider's last fix cached, even with the mock flag set. The phone then reports the spoofed spot until a real fix arrives, which can take minutes indoors.

The service reads the real fix before each start and keeps it in memory only. After removal, `TestProviderController` checks the cache. If our last fix is still there, it pushes the real fix through the test providers and removes them again.

- **No setting.** Pause and Stop must give back the real location.
- **Only when needed.** Where Android clears the cache, nothing extra is pushed.
- **Limits.** The pushed position is the one from before Start, so it is old if the user moved. A start with no real fix has nothing to push.

## A-GPS reset

An off-by-default Settings switch makes each fresh spoofing start send `delete_aiding_data` to the real GPS provider. The aim is less cached real-location data for apps to fall back on.

- **Before the mock provider registers.** Once a test provider holds `gps`, the command reaches the mock provider instead of the real one. `AgpsResetter` runs right after `RealPositionSnapshotter`, which also needs the real provider. The reset comes second because it may clear the last fix the snapshot reads. The service runs both steps, then registers the provider, from one helper; a new start path must call that helper.
- **Once per start.** Pause and resume keep the provider registered, so they skip it.
- **Permission.** `sendExtraCommand` returns `true` with no `SecurityException` for a normal app that holds `ACCESS_LOCATION_EXTRA_COMMANDS`.
- **Limit.** The return value shows the provider accepted the command. It does not prove an effect on other apps, and some phones ignore it.

## Real elevation

Altitude is anchored to the real ground elevation at the spoofed position, from a free elevation service, instead of a flat default. A flat default looks wrong when the user is on a hill.

- The lookup runs on start and after a teleport. Both use an immediate jump, because nothing has been reported at the new position yet, so there is no jump for the user to see.
- Periodic lookups during a session move the altitude gradually, a few tenths of a metre per tick. A sudden change between two reported fixes would be a visible jump to an app that checks altitude.
- Lookups are cached per cell of roughly 100 metres, since ground elevation is static. A failed lookup is never cached.
- The fetched value gets a small sub-metre offset. The service returns whole metres, and a round number would be a tell.
- A manual altitude override wins over the lookup and suspends it until the user resets it.

## Open an app on Start

The user can pick an installed app to open when they tap Start, so the game comes up with the spoofed location ready. The picker is the one that Capture uses. It is on the last onboarding screen and in General settings.

- **Off until chosen.** The guided path's game is not preselected, unlike the after-link launch. Otherwise Start would send existing users out of the app without asking.
- **Its own setting.** A user may want the game after a link but not after Start, or the reverse. The choice is per device and not exported, because the app may not exist on another phone.
- **Waits for the overlay question.** The first Start without the overlay permission opens nothing ([onboarding.md](onboarding.md), "Permissions asked after setup").
- **In-app Start only.** This is the status banner and the "Start here?" sheet. Widget resume, routes, teleports, Group Sync and the Control API start while the user is elsewhere or needs the map, so they open nothing.
- **Waits for the mock provider.** The spoofing state turns to running before Android accepts the provider. The launch waits for the acceptance, because a failed start must leave the user in this app, where the error shows. The wait has a limit, so a late success never pulls the user out of another app.
