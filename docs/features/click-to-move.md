# Click-to-Move / Teleport

Tapping the map while spoofing is on opens a sheet with "Walk here" or "Teleport here". With spoofing off, a tap teleports at once. Long-pressing the map walks straight to the point with no sheet. The sheet's title row has a share action for the tapped point ([location-links.md](location-links.md)).

A map search result and opening a deep link also pin a point and show this same sheet. The paste sheet does not pin. Its walk and teleport buttons act directly on the first valid point. Extra points do not change that. A future "open in Maps" intent should pin a point the same way as a deep link.

With two or more valid points, the sheet can also save a route, or start a named route replay from the reserved temporary route. Start is real route replay, not the ephemeral "add next point" mode. See [routes.md](routes.md). Teleport is hidden when hide-teleport is on. Start still walks to the first stop.

Key files: the map view model, the ephemeral replay controller, and the walk coordinator.

## Walk here

The walk heads straight for the target at the current walking speed, and snaps to it once inside the arrival threshold.

## Teleport

A teleport sets the position and pushes one fix at once, without waiting for the one-second loop. It needs no network.

Rules that must hold:

- A user-initiated teleport stops any walk, roam or route first. Otherwise the engine would overwrite the new position on its next tick.
- The stop covers a route that is still planning its road path. The mode has not yet changed to route replay while the routing service is answering, so the stop must not depend on the mode. The pending start is cancelled before the teleport applies.
- Every teleport button shows the cooldown preview first: the map and widget tap sheets, favorites, the route start sheet, and the paste form (single point). One shared badge, `TeleportCooldownBadge`, collects `TeleportUseCase.cooldownFor`. Callers pass it as a `Pair` flow because `:core:designsystem` does not depend on `:core:data`. The route start target follows Reverse. Hide teleport hides the badge with the button. The "Hide cooldown hints" setting hides every badge and the standing countdown without touching teleports. It travels as `LocalHideCooldownHints`, set once by each `LjTheme` root (app, widget panels, tap to walk overlay), so a new badge needs no extra wiring.
- Teleports from favorites, the map, pasted coordinates and captured links all share this path.
- Starting a route in teleport-between-waypoints mode teleports to the first stop without stopping the replay that follows. Otherwise Start would cancel itself.
- The status banner on every main screen also shows one wait line, so it still answers "how long now" after Stop (`TeleportUseCase.standingWaitEndMs`). While spoofing it covers the last jump. While stopped it also covers the jump that Start would make to the marker, so the line is right whether a map tap, a favorite or a search moved the marker. `SettingsRepository.recordTeleport` persists the end beside the teleport clock, so every clock writer goes through it and the two never disagree. The end is fixed at teleport time from the previous position; Stop does not restart it. Still advisory: Start always works. Hide teleport hides it.
- The game only sees positions while spoofing runs. A map tap, favorite or link while idle moves the marker but records no teleport and saves no position, so tapping away and back leaves no cooldown. The jump is recorded at Start (`MockLocationService.recordStartJump`), from the position saved at Stop, counted from the Stop time.
- The cooldown clock is the later of the last teleport and the last Stop (`SettingsRepository.getCooldownClock`). Without the Stop time, a long session that ends with no recent teleport would show no cooldown.
- Walking is the game seeing the old spot, so the clock also counts the last step and the last Start. `LocationRepository.lastMovedAtMs` holds it; only the movement writers (`moveTo`: walk, joystick, replay, roam, Control API move), the follower catch-up and Start (`markSeen`) stamp it. Teleports and idle taps do not. The service persists it on the 5 s last-location save and at Start, so a killed service keeps it. `SettingsRepository.getCooldownClock` includes the persisted value; `TeleportUseCase.cooldownFor` adds the fresher in-memory one. The origin is the live position while spoofing and the saved position while idle.
- A Start counts from the Stop time for its own wait (`recordStartJump`), but the Start also stamps the clock. A later jump from the new spot counts from the Start, because the game has seen you there since.
- Route-replay hops (teleport routes, next and previous stop, teleport between waypoints, resume hop) also restart the cooldown clock. The replay tick treats any step longer than one tick of walking plus the snap threshold as a teleport, because these hops bypass the shared teleport path.
- Cancelling a walk is race-free across threads. Each walk carries a generation token, and every start and cancel bumps it. A tick that was already running when a teleport landed is dropped, and so is a routing answer that arrives after a teleport from any screen. Without this, the position would walk back toward the old target.
- A parked widget (paused from the widget, mock location idle) resumes on a teleport unless Settings, Menus, "Resume spoofing on teleport" is off. It is on by default because the external teleport already resumed a parked widget. The teleport becomes a Start at the target, which records the jump. Hide teleport features, route-start preludes and a full stop never resume. The widget feature buttons stay faded until spoofing runs.

## Walk via roads

The walk fetches a road route from the current position to the target, then walks it. If routing fails, the walk falls back to a straight line and says so. The routing fallback ladder is in [roaming.md](roaming.md), "Routing reliability".

## Add next point (ephemeral replay)

While a walk is active, the user can add the next point, either straight or via roads, without saving a route. Each tap chooses its own road setting for its own leg. The setting is not inherited from the walk or from earlier points, because inheriting it mixed up road and straight legs across taps.

The ephemeral replay controller owns this transition. The map and the widget both use it, so the logic lives once.

- The first tap cancels the walk and starts an ephemeral replay from the current position, through the rest of the walk, to the new point. The rest of a road walk keeps its road shape and is not fetched again. Only the new leg is routed, and only if that tap asked for roads.
- The first tap freezes the walk before it reads the position. The road lookups take seconds, and a walker that keeps moving leaves the replay's start behind it, so the position jumps back.
- The rest of a road walk searches forward from the walk's progress. Out-and-back streets overlap, and a search over the whole shape can restart from an earlier pass.
- Taps run one at a time. A second tap must read the list the first one wrote, or its leg starts from the wrong point.
- Later taps append to the live route, each with its own road choice.
- With no active walk, the tap does nothing.

If a road leg falls back to a straight line, the user is told.

## Edge cases

- A new walk cancels the previous one.
- Moving the joystick pauses a walk and keeps its target, including during a road lookup. Releasing the stick does not resume it. Resume continues from the moved position. A new destination replaces a paused walk.
- A cancelled walk must not clear the target of a newer walk, even when both have the same coordinates. The check and the clear happen under one lock.
- A walk that replaces a walk sets its map walk state only after the walk coordinator starts it. The cancel flips the mode to teleport, and the map controller's mode observer can read that edge late. An observer that clears the walk state on every such edge draws no walk line for the new walk. The observer clears only while the mode is still teleport.
- Walking here while a route plays asks the user to stop the route first.
- Add next point while roaming does nothing. It is valid only during a walk or an ephemeral replay.
