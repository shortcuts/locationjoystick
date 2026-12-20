# Roaming Mode

Automatic wandering, started from the roaming sheet on the map, the floating widget, or settings. Only one roaming session can run at a time. A walk to a tapped point stops roaming first. The walk starts only after the stop finishes, because the stop resets the mode and would otherwise erase the walk.

There are two modes. The roaming sheet shows one mode's settings at a time, with a toggle to switch. Settings shows both modes' defaults at once, because it pre-configures what either mode starts with.

- **Walk around the block:** a random walk inside a radius, for a set distance. It can run in a straight line or follow roads. This was the original roaming mode.
- **Planting:** a spiral out from the current point to an outer radius and back. One loop is one full expand and contract. The user can repeat it a set number of times, run it forever, or expand once and stop. It is straight-line only. It is unrelated to planting circles around route stops ([routes.md](routes.md)). See [planting.md](planting.md).

Defaults for both modes persist and are exported with the rest of the settings. The exact fields and their ranges are in the roaming configuration code. The code is the source of truth for them.

Key files: the routing module's roaming engine and OSRM client, the roaming repository, and the roaming sheet.

## Why the route is planned up front

The whole path is planned before walking starts. The map shows the complete wandering path at once, and the preview is the plan. Walking then follows the plan, so what the user sees is what runs. The widget roaming panel follows the same rule: it embeds a read-only map for the generated path, because a panel with no map would hide the plan, and Start hands that path to the engine.

If no preview exists at start, or the mode changed since the last preview, planning runs at start.

Two details matter:

- Walking starts toward the first point ahead of the start, not the start itself. Targeting the start point would make the first tick a zero-distance snap that wastes the tick's movement.
- Movement is shared with route replay, so dense road geometry gets the same full-tick movement budget.

## Planting spiral

The spiral's ring spacing is a whole number of metres, with a minimum of one. Each arm has at least two revolutions, so the loop closes. "Expand only" builds just the outbound arm and stops at the outer radius. Its loop settings are greyed out but kept.

## Walk-around planning

Straight-line planning generates all points up front, with an optional return to the centre at the end.

Road-following planning picks random points one at a time, asks the routing service for each leg, and adds up road distance until the budget is spent. A call budget caps the number of routing requests. If one leg fails, only that leg falls back to a straight line. Road legs already fetched are kept.

The routing requests always use the foot profile, never the speed profile's transport mode. A walking route is the only one that matches a walking-speed move. The speed profile sets the speed only.

## Roam area

A walk-around roam can be confined to one rectangle, drawn on the main map. It replaces the radius. Planting ignores it, and the Control API refuses an area on a planting start.

- **Shape:** two corners (south-west and north-east) and one optional angle. The box is turned clockwise from north about its centre. The corners alone describe an axis-aligned box, so every client without an angle keeps working.
- **Why not a bounding box:** a thin box turned 45 degrees is mostly empty inside its bounding box. A bounding-box test would accept points the rectangle excludes. All geometry lives in one place (`RoamArea` in `:core:model`), in a local east and north metre frame about the centre. The editor, the planner and the API validation use the same functions.
- **Minimum side:** 20 m. That fits one roam target plus the excursion limit. The maximum side is twice the radius maximum.
- **Targets:** every roam target is strictly inside, pulled in by a small margin from the edge. Clamping a random point to the box would pile targets on the edges, so the planner draws inside the box instead.
- **Straight-line plans:** a chord between two inside points stays inside, because a rectangle is convex. No excursion check is needed.
- **Road-following plans:** a road leg may step at most 100 m outside the box. A leg that goes further is dropped, its routing call still counts against the call budget, and another target is drawn. Roads that cross the edge are common near a park or a block, so a hard ban would often find no leg at all.
- **Start outside the box:** the roam walks in a straight line to the nearest inside point and never teleports. A teleport counts against the cooldown. A road leg for the walk-in would add a call and a failure mode for no gain.
- **Return to start:** the final leg goes to the start when it is inside. Otherwise it goes to the nearest inside point, because returning to an outside start would leave the box.
- **Editing pivot:** the box centre. The stored angle is defined about the centre, so no other pivot needs a translation step. Resizing a corner pins the opposite corner in the world, so the centre moves with it.
- **Editor:** a layer above the map takes the touches, like draw line ([draw-line.md](draw-line.md)). The roaming sheet minimizes while the editor is open. Done saves the area as the roaming default and Cancel keeps the old one. The layer blocks map pan and zoom, so frame the map first. The widget shows the saved area read-only and can clear it. It has no editor.
- **Persistence:** the area is part of the roaming defaults and of the settings export. A missing, partial or invalid stored area reads as no area.
- **Control API:** a start request takes the area and a request without it never uses the saved one. The state reports the area of a running roam. See [group-sync.md](group-sync.md) and the Control API page.

## Routing reliability

Public routing servers have no service promise. They throttle, fail and time out, often in busy areas. The routing client is built to degrade rather than fail:

- Two backends, each with its own foot, bike and car routes. The primary has separate graphs for each profile. The secondary has one graph for all, so it cannot tell profiles apart.
- A ladder of attempts across backends and profiles, with short backoffs. A route found by a later rung may be shaped for a different profile. That was accepted over a straight line.
- A waypoint with no nearby road is snapped to the nearest road and retried once.
- Failures are classified by type, not by parsing messages. A rate-limit answer uses the server's own retry time when present.
- A hard time budget bounds the whole ladder, and each attempt has its own timeout. A slow server counts as down.
- A long leg that still fails is split at its midpoint and each half is resolved on its own, in parallel, up to a depth and time limit.
- Successful results are cached in memory for a short period. Degraded results are never cached.
- A backend that rate-limits or errors is cooled down for a while, and the cooldown survives an app restart. This stops the app from hammering a server that asked it to stop.

The user is told when routing fails. A walk falls back to a straight line and says so. A planned route reports one summary of how many legs used straight lines, rather than failing silently.

Roaming legs are short enough that they never need the split. They use their own per-leg straight-line fallback.

## State

- `LocationRepository.movement` holds the running and paused state. The roaming repository only starts, pauses and stops the engine.
- The roaming engine owns the session. Starting a new session waits for the old one to stop, so two sessions never move the position at once.
- A natural finish resets the mode and clears the route. A stop by the user does not show a completion badge ([widget.md](widget.md)).
- `LocationRepository.roamStatus` holds the progress and the last end reason. Only `RoamingRepository` records an end, so a stop that races a natural finish records nothing twice. Metres done come from the odometer, which counts walked distance only.
- The travel direction is reported as the bearing between consecutive ticks, the same as route replay. Speed is reported too, so mock fixes carry real motion.

## Speed

Walk-around starts at the walk profile. Planting starts at the bike profile. The two are independent, and each has its own row in settings and the roaming sheet.

Starting a roam sets the global speed to the mode's profile, so the widget icon matches. After that, changes made by the user during the session win. They are not written back into the roaming defaults.

## Movement priority

Only one movement engine writes the position at a time.

- Route replay blocks roam start. A paused route is stopped first, so both engines never tick together.
- Starting a saved route stops roaming.
- Moving the joystick pauses roaming and keeps the session. Releasing the stick leaves it paused until the user resumes. See [joystick.md](joystick.md).
- While roaming is paused, a retained stick direction steers. It does not restart the roam by itself.

The priority rules are in the shared movement-priority code. Read them there.

## Guided path

On the path that hides planting, planting is hidden. Roaming then always starts a walk-around. Stored planting values and a running planting session are untouched. See [guided-paths.md](guided-paths.md).
