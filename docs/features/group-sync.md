# Group Sync

Sync spoofed location across multiple devices on the same Wi-Fi network. No account required.

Key files: the group feature module (screen, view model), the group repository, and the NSD and follower code in `:core:location`.

## Roles

- **Leader:** hosts the group. Runs a local server on the Wi-Fi network and broadcasts its position when sharing is on.
- **Follower:** joins with a QR code or a group code. Mirrors the leader's spoofed location when follow mode is on.
- **None:** not in a group. The default.

## Group code

The group code is a short uppercase code that avoids easily confused characters. It is used for three things: the token the sync server checks, the name the leader advertises on the network, and the code shown on the leader screen. A code is not a secret; the Control API has its own key (see below).

## Joining

- **By QR:** the leader's QR carries the host, port and code, so no discovery is needed. Join works even where discovery fails. The QR encodes a browsable `locationjoystick://group` link, and any app or page can open it. The link joins with no confirm step, by design: scripts such as .shortcuts/pogo join followers this way. The nearby-leader rule below covers discovery only.
- **By code:** the follower looks up the leader by its advertised name on the network, then joins with the resolved address.
- **Nearby leader hint:** while the idle screen is visible and started, the app looks for a leader on the network every ~30 s and shows a one-tap Join. It never joins on its own, because a shared Wi-Fi can hold a stranger's group. It polls only on screen (battery), lists every leader found in one probe window sorted by code (so the list does not reshuffle under the finger), and uses the same discovery as join by code, so hotspots that block multicast show nothing (see below). It skips the QR export advertisement, which shares the service type and carries a TXT role mark (see [qr-transfer.md](qr-transfer.md)). Probed services resolve one at a time, because Android 9 to 13 allow one active resolve. Adverts register per code, so a QR export never withdraws the leader's advert.

Following starts on join. The follow switch is saved, but only for new joins: a join never overwrites a stored choice. Leaving resets the one-shot checks so a rejoin on the same screen starts following again.

## Why discovery is secondary

Network discovery depends on multicast. Many phone hotspots do not forward multicast between clients, so code-based join cannot find the leader there. QR join uses a unicast address and is the workaround. If the hotspot also isolates clients, no app change can fix it.

The leader's advertised address prefers the Wi-Fi or hotspot interface. A cellular address behind carrier NAT is unreachable from another phone, so it must never be put in the QR. With no LAN address the leader shows an error instead of a QR.

The sync server closes any connection from a peer that is not on the local network (private, link-local, loopback, IPv6 ULA). Carriers that allow inbound IPv6 could otherwise expose the server to the internet.

## State

Group state is one sealed value. A role carries only the data valid in it, so a partial record decodes as no group. Transitions go through the group repository. A leader that joins another group leaves its own group first.

All changes reach the spoofing service as intents. The service owns the server and the discovery; the UI does not start them directly.

## Follower catch-up

A follower walks toward the leader at the leader's reported speed. It does not snap to the leader's position, because a snap looks like a teleport to the game and to anyone watching.

Rules that must hold:

- The follower walks, never snaps, unless the leader teleported (below), the user asked for "teleport to leader now", or the follower is starting from nothing.
- Once the follower arrives, its heading is the leader's heading, not whatever direction its own walk last pointed. Two followers arriving from different paths would otherwise show different headings while nothing moves.
- Because the walk matches the leader's speed, the gap stays constant while the leader moves. A far-away follower takes a long time to catch up. This is intentional. There is no distance-based auto-teleport.
- If the follower was not already spoofing when it joined, the first position starts spoofing at the leader's coordinates. Nothing was being reported yet, so there is no anti-cheat risk. If it was already spoofing, the first position is walked to like any other.
- Followers apply their own jitter to the received position, so two followers never show identical coordinates.

"Teleport to leader now" is the only manual snap. It is a real teleport, so it shares the same cooldown clock as every other teleport in the app. If the leader's position is not yet known, the button says so instead of doing nothing.

A distance and cooldown hint sits next to the button. It is advisory: it shows how far away the leader is and how long to wait.

## Following leader teleports

A follower mirrors the leader's teleports, so a jump on the leader is not left as a long walk on the follower.

- The leader counts explicit teleports and replay hops that jump farther than a walking step. Walk arrivals do not count, so followers still walk to those. The follower never guesses a teleport from distance.
- A follower compares the counter with a change check, not an order check, because a leader restart resets it. The first value seen is a baseline, so joining or reconnecting never triggers a snap.
- A leader stopping, moving and starting again counts as a teleport. With the switch off, the follower restarts at its own position and walks.
- Hide-teleport features disable the switch, and the follower always walks.
- An old leader that does not send the counter is read as "no teleports". An old follower ignores the extra field.

## Boot and restore

There is no receiver for device boot. After a reboot, nothing runs until the user opens the app:

1. App launch: if the saved role is leader, or follower with follow on, the app starts the spoofing service with a plain launch.
2. Service restart after a process kill: the system restarts the service with no intent, and the same path runs.
3. The follower rediscovers the leader in the background, with retries and backoff. Both devices may restart together, so the leader might not yet be advertising.
4. If all retries fail, the follower stays idle. Opening the app triggers discovery again.

Retries use exponential backoff with jitter, so many followers do not all probe at once.

## Control API

The leader's sync server also serves a versioned control API under `/api/v1/`. It is the public contract for integrators. Its reference lives in the wiki (`docs/wiki/control-api.html`). **Any endpoint change must update that reference.**

Rules:

- Off by default. It turns on only while the server runs, and turns off when the server stops.
- A separate persistent API key is used, not the group code. It survives leaving a group and is never exported.
- Every command calls the same controller method as the UI. A follower then sees the same signals whether a human or the API drove the leader, so followers need no API-specific handling.
- Teleport and route start from the API bypass the hide-teleport setting for teleport-between-waypoints only. Plain teleport and walk never read that setting.
- `GET /search` calls the same geocoding provider chain as the map search bar. An integrator gets the app's results and the app's rate limits and cooldown.
- A client reads the cooldown before it jumps: `GET /state` carries the standing cooldown of the last teleport (stop time, last teleport time, end time), also while spoofing is off, and `GET /teleport/cooldown` checks one target without moving. The stop time is persisted at Stop because a restart after a stop is the jump an anti-cheat sees. Both reads are advisory, like the warning.
- A joystick request is a timed hold, not one step. HTTP cannot keep a finger down, so the server holds a stick position for the requested time, with the same release rules as the on-screen joystick.
- A teleport inside the suggested cooldown still runs. The response carries a warning instead of refusing. The cooldown is advisory because an integrator may know better.
- Each follower sends its own spoofing flag, follow flag, odometer, last reconnect check result and position as query parameters on its poll, so `/api/v1/status` can list followers. The leader turns the position into a distance to its own latest position and stores only that distance; the API never serves coordinates. The odometer is a plain distance with no position. The reconnect result is a name plus an age, and the leader adds the time since the poll to the age so it reads "since the check". `/api/v1/state` carries the leader's own result. This is a privacy change: a follower's position now reaches the leader, inside the user's own local group, over plain HTTP. Old peers work both ways: an old follower shows `null` fields, and an old leader ignores the parameters.
- `GET /position` while spoofing is off returns the saved last position (when "remember last location" is on), then the real last known fix, and labels each with `source`. An integrator can then read where the phone is before spoofing starts. The in-memory position is not served then, because it can be the map's default centre.
- Every request gets a response. The server read timeout is longer than the follower poll timeout, because a phone in Wi-Fi power save can deliver a request late, and a closed socket with no reply left a stop command unrun. A read that still times out answers 408. `POST /spoofing/stop` answers 200 only once the state is idle, so a client can trust the reply.
- `POST /spoofing/start` is the one command that differs from the UI button. It never starts from the in-memory position, because that can be the map's default centre and the phone would jump there. With no coordinates it takes the saved position first: resuming where spoofing stopped is not a jump, a Home favorite can be. An idle `POST /teleport` still sets the start, because clients already used that pair to choose one. That teleport answers only once the position has moved, so a start sent right after it finds the target.
- A start with coordinates is refused while spoofing runs or is paused, so a retried setup cannot move the group. A start without them stays a no-op with `200` there, because clients already rely on it.
- `GET /events` is a long poll, not a stream: the server answers one request with one response, so a held request needs no new transport. The seq never resets, not even when the server stops, so a client that was behind cannot wait on a seq it already passed. `truncated` means the client missed events (buffer overrun or a leader restart), so it re-reads `/state` instead of trusting a gap. Each wait holds one pooled connection thread, so the wait is capped.
- `route` in `GET /state` reads the same stop count as the map chip, so a client and the phone never disagree. A replay without a saved route is reported too, with a null `routeId`, because the chip counts its stops as well. The route ends with the app's own completion signal, so a return walk belongs to the replay.
- A roam start takes an optional shape (`roamArea`, a list of points). The saved area is a map default only: a request without the field roams as before, so an integrator never inherits an area it did not send. See [roaming.md](roaming.md), "Roam area".
- Transport is plain HTTP on the local network only. There is no TLS and no internet exposure.
- The app targets API 37, which blocks local network traffic, discovery and the sync server included, until the user allows `ACCESS_LOCAL_NETWORK` (Nearby devices). `MainActivity` asks on a fresh launch. The system NSD picker is not an option because the leader also accepts inbound connections.

Errors use one shape everywhere, so an integrator parses one format.

### Local control over adb

The Control API exists only once a phone leads a group, so a setup script cannot create the group through it. `AdbControlReceiver` takes `am broadcast` commands instead (group create, join and leave, role read, onboarding finish, Reconnect accessory on or off) and answers with the state as broadcast result data.

- The sender guard is the manifest permission `DUMP`. The shell holds it and no ordinary app can be granted it. A service cannot do this: `start-foreground-service` carries no permission check, and a service cannot return a result.
- The receiver has no intent filter, so only an explicit component reaches it. A Privacy Mode clone keeps the class name; only the package in the command changes.
- Create is idempotent: a leader gets its current state back, so a retried setup does not make a second group. A follower is refused, not silently moved: the caller leaves first.
- Create waits for the service to publish the leader state, because host and port are written asynchronously. The wait stays inside the `goAsync` limit.
- The leader role is stored and the server is not, so after a process kill a phone can be a leader with no server. Create then starts the server again with the saved code, so followers keep their group. It waits for the port of the running server, because the saved port belongs to the dead one. It never answers `ok` for an API it could not turn on.
- Join takes the address from the caller and uses no discovery, so it works on networks that drop multicast. It accepts only a private or link-local IPv4 literal, so a script cannot point a phone at an internet host.
- Join asks the leader first. A router that isolates its clients then gives `leader_unreachable`, not a follower that never syncs. The new group is stored only once the service polls the new leader, so a failed join keeps the group the phone had. When the service does not poll in time, the join sends it back to the stored role, because a late follow would leave the phone with a leader it has no record of. A leader's server then runs again for the same code on a new port, and its followers rediscover it.
- A leader that joins sends no separate exit. An idle leader's exit stops the service, and that would kill the follow that comes right after it. Entering follower mode stops the leader server itself.
- Join starts no spoofing. The leader's first position does, as for every join.
- Onboarding finish checks the same grants as the onboarding screen and stores the same flag. It never records the accessibility disclosure. With no path it keeps the stored one, so a repeat does not undo the user's choice.
- Restart reconnect loop cancels and relaunches the loop inside the accessibility service, so a caller can recover a loop that hung without toggling the secure setting. It is refused with `service_unbound` when no service is bound. `/api/v1/state` and the adb state both carry `reconnectCheckedAt` and `reconnectLoopActive`, so a tool reads the app's own view, not logcat.
- Reconnect sets the stored setting only. The screen capture disclosure is a user act and stays gated. The accessibility service grant stays the caller's.
- The result carries the Control API key, readable by the shell only. Both flavors ship the receiver, but a Play-installed app cannot hold `DUMP`, so it cannot send it.

### Content API

The content routes give JSON create, read, update and delete for favorites, routes and speed profiles. Field names match the export format, so the backup format is the single reference. Built-in speed profiles can be read and have their speed changed, but not created or deleted.

Route replacement keeps the route's id and creation time, and is refused while that route is playing.

`POST /routes/gpx` takes GPX text, so a client needs no GPX parser and the app's parser and limits stay the only ones. A file where every route is too large is not an error, because the answer must still name the skipped routes. The larger body limit applies only to this route, and only after the key check, so a peer without the key cannot make the phone buffer a large body.

The short route list is opt-in, so existing clients keep the full answer.

## Leader activity

A follower's map, floating map and floating widget show what the leader is doing, as if the follower did it: a route with its progress, roaming or a walk, each playing or paused. The leader adds optional fields to its sync update, not the Control API, because that API is off by default.

Rules that must hold:

- The mirror is look only. A follower's pause, resume or stop on a mirrored activity does nothing. Forwarding it to the leader was rejected: the leader's state belongs to the leader.
- The surfaces carry no "Leader's" label. They read one published state, so they stay identical to a solo device.
- The mirror shows only in follow mode. Leaving follow mode (a tap, a favorite, a route, the Group Sync switch) drops it without each exit path clearing it. Starting the follower's own activity leaves follow mode the same way.
- The walk target is on the wire because every walk control keys on a target. The leader already shares its position, so the target adds little exposure.
- The route trace and the roam path are not shared. Waypoints grow the payload.
- An inactive leader sends no activity, and the follower clears it. A leader without the fields reads as "no activity". An old follower ignores them.
- The follower's controller logic keeps reading its own state. Only the published state carries the mirror, so a mirrored roam never looks real to an engine.
- Map taps that act on spoofing read the follower's own state. A paused mirrored route would otherwise make a tap teleport at once.

## Leader screen

The Control API switch sits under Sharing and is enabled only once the server's address is known. It shows the address, port and key with copy buttons, a key regeneration action (the old key stops working at once), and a warning that the link is plain and local. The switch resets when the group is left or the app restarts. The key persists.

## Edge cases

- The leader pauses a route, roam or walk: sharing continues with the frozen position, refreshed each tick, so followers do not go stale. The follower shows the activity as paused.
- The two device clocks differ: manual time can put them minutes apart. The leader therefore sends the age of its update, measured on its own clock, and the follower judges staleness by that age. An old leader that sends none falls back to comparing timestamps across the two clocks.
- The leader stops spoofing (not pause): each update carries an active flag. A follower that sees inactive parks itself without stopping its service, so the notification and polling stay alive. When the leader is active again, the follower bootstraps as on first connect. A leader's stop keeps its server alive, so the group survives.
- The user leaves the group while spoofing is stopped: the service ends, since nothing keeps it alive any more. Leaving while spoofing keeps spoofing.
- The follower moves its own stick: follow turns off and the stick steers from the current position. The device stays in the group. Follow turns back on by itself after a short idle period, and the follower walks back to the leader. The same applies to any manual departure from follow mode, such as a favorite teleport or a route. A stop of spoofing or leaving the group cancels the return.
- The group no longer exists: a rejected token, or a long run of failed polls, triggers rediscovery first, because the leader may have restarted on a new address. Only after the retries fail does the follower leave the group automatically.
- The user leaves, or joins another group, during a rediscovery: the rediscovery stops. It never re-enters the old group or wipes the new one, and no group-lost message shows.
- Discovery timeout: an error appears, and the user can retry.
- Registration failure: logged. The QR code still works.
