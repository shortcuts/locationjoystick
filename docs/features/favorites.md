# Favorite Locations

Save named locations and teleport or walk to them.

Tapping a favorite does the following. A tap always opens a sheet that offers teleport, walk, and walk via roads, whether spoofing runs or not. The teleport choice is hidden when hide-teleport is on. A tap never teleports at once: a tap-down that turns into a tap while the user flicks a long list would otherwise start spoofing at a random favorite, with a large jump and a cooldown penalty. Any teleport first stops a running walk, roam or route, so two sessions never write the position together. Rename and delete are supported.

Key files: the favorites feature module, its view model, and the favorites table in `:core:database`.

## Search

Search matches the name or the group name, case-insensitively, and updates as the user types. It is hidden when there are no favorites at all. The query is not saved, so leaving the screen starts from the full list.

Every favorites picker uses the same filter: the map sheet, the route creator's jump list, and the widget panel. The widget panel is a separate window, so it needs a focusable window for the keyboard to work, and it clears the query each time it closes.

## Sort

The sort menu is shared by the Favorites screen, the widget panel and the floating map's panel. The chosen order is kept and shared. Dragging a favorite or a group sets a manual order, and choosing a sort mode replaces it.

## Groups

A favorite's group is a plain name. No group is stored as a separate table: a group exists only while it has members.

- Create or move a favorite into a group from its menu. A field there creates a new group.
- Select mode moves many favorites in one step through the same dialog. It turns off drag reorder, so a tap selects instead of dragging. Hot favorites cannot be selected.
- Renaming a group renames it on every member. Deleting a group keeps its members and makes them ungrouped.
- Collapsed groups are saved on the device, one set for favorites lists and one for routes lists, shared by the screens and pickers. They stay out of export: the keys are group names, so a restore on another phone would fold the wrong sections. An active search expands every group, so matches stay visible.
- Order: user groups first, then ungrouped favorites, then hot-list groups. Local places stay above the curated list. A user group may share a name with a hot-list country, and the two stay as separate sections.
- Long-press a row or a group header, then drag, to set your own order. Picking a sort mode replaces it. There is no always-on handle: a thumb on the row edge scrolls or taps, and a handle there reordered by accident. Move up and move down accessibility actions stay.

Hot-list favorites are read-only and cannot be moved. Their group is their country.

## Add

There are four ways to add a favorite:

1. **From the map:** pick a point on the map or from a search result, then name it.
2. **From coordinates:** type a name and a latitude and longitude. Save is disabled until the pair is valid.
3. **Paste coordinates:** a name plus a paste box. The same lenient parser as route paste is used, and the first valid pair is saved.
4. **Current location:** fills the coordinates from the current spoofed position.

The map's paste sheet can also save its first point as a favorite.

## Share

Copy and send use the same decimal `lat, lon` text as paste. They do not make a link. A saved place has a name in the app, so a link would add nothing for the user.

The Favorites screen and the widget picker both have a share-current-location action, which shares the current position, not the list. With no current position, the user is told and the picker stays open. In the widget, the overlay closes before the system share sheet opens, so the sheet is not hidden behind it.

## Home

One favorite can be marked as Home. The app then starts there, instead of at the last remembered location.

- Only one Home. Marking another moves the mark. Tapping the active Home clears it.
- Home is stored as a single setting, not a column on the favorite. If the Home favorite is deleted, the setting resolves to nothing, and the app falls back to the last location.
- It is a local startup preference. It is not part of the Control API, but it does round-trip through export and import.

## Storage

Favorites are a flat table with no relations. Sorting by time is the default, and the other sorts are applied above the repository.

## Last known position

Real GPS is unreadable while the mock provider runs, so the app cannot offer a return to the real place later. `RealPositionSnapshotter` saves the real last known position instead, and the favorites list pins it as a card that is not a Room row.

- The capture runs once per fresh start, just before the test provider registers. A pause and resume, or a restart while the provider is still registered, never retakes it.
- A start with no real fix keeps the previous snapshot. An old guess beats none, and the card shows its age.
- The snapshot lives in DataStore, because Android can kill the process while spoofing continues. It is per-device and not exported.
- Turning the setting off hides the card and stops captures. The stored snapshot stays and shows again, with its age, when the setting is back on.
- The time is the capture time, not the fix time. The cached fix can be older, and the position is wrong if the user moved while spoofing.
- Tapping the card goes through the same teleport, walk and cooldown path as a favorite, so hide-teleport still applies.

## Spoof history

`TeleportUseCase.execute` records every user-initiated jump, so a long-press, a link and a favorite all leave a trail without each caller doing it. A jump with `resetMovement=false` is the prelude to a route start, not a user choice, so it is skipped. A failed service start records nothing.

- The list is a capped, newest-first JSON string in DataStore, like recent searches. It is per-device and not exported, so no schema or backup change.
- Entries match when their coordinates agree to about 1 m. Pasted links carry different trailing digits for the same spot, so exact equality would miss repeats. The newer entry replaces the older one.
- It opens from a toolbar sheet, not a list section. A section would collide with the group reorder and the empty-favorites state, and the entry point stays visible with zero favorites.
- A row stores coordinates and time only. Resolving a place name needs the network, and the app stays offline-first.
- Clear asks for confirmation. History is the only record of places that were never saved, so a stray tap must not wipe it. A confirm dialog replaced Undo because the list lives in DataStore, and a held copy would be lost if the app dies before the Undo times out.

## Hot locations

Settings has a toggle to show a curated list of popular places. When on, the list is inserted into the favorites table. When off, only the inserted entries are removed.

- Inserted entries get an id prefix, so they can be told apart from the user's own favorites. A user's favorite with the same name keeps its own id and is never removed by turning the list off.
- Identity is the name plus city. Keep both stable upstream, or users lose their selections.
- The upsert also removes hot entries that were dropped from the list upstream, so the list can change without an app update.
- Export and import carry the toggle. A backup with it on re-applies the upsert.
- The category field round-trips, and an older export without it imports cleanly.

A new upstream entry is not in `selectedHotLocationIds`, so without help it stays off until the user opens the picker. The auto-add setting (`autoAddHotEntries`, default on, one switch for both lists) selects it at refresh. `known*HotIds` is the baseline of ids seen at the last refresh, so an entry the user unchecked is not new and stays unchecked. An empty baseline, such as right after an upgrade, only records ids and selects nothing, because it cannot tell new from unchecked. The setting is not part of the export.

The list is the wiki's `hot/locations.json`. It is fetched and cached like the hot routes list ([routes.md](routes.md)). It is refreshed once a day when the app opens, and a failed check keeps the last good copy. A body is rejected whole if its schema version is wrong or any entry is malformed. A new incompatible format must get a new schema number, so old apps keep their last good copy instead of breaking.

`scripts/refresh_hot.py` adds entries to both lists from public sites, on a daily workflow. An entry within a short distance of an existing one, or with the same name nearby, is not added (`duplicate` in the script). LeekDuck gives no coordinates for stamp rallies, so the script looks each stop up by name and skips a stop whose result does not carry that name. It only adds, with one exception: an event entry carries `until` and leaves the list after that date. `group` replaces the country as the list and picker group, so a user can check or uncheck one event. The app finds a hot entry's city from its id (`hotIdMatches`), so search needs no new column. A removal or rename drops the user's selection, and a broken source must not do that. To remove a bad entry, delete it and add it to `IGNORE` in the script, or the next run restores it.

The workflow opens a pull request from the fixed branch `hot-refresh`, and each run force-pushes that branch from fresh `main`, so one PR stays open and current. A person reviews and merges it. The built-in token starts no CI on the PR, so the required `build` check never reports and an admin merges with bypass. A direct push would need a personal token, because `main` requires review.

New entries from a refresh are not switched on. The user chooses them in settings.

## Control API

Favorites can be listed, created, updated and deleted over the leader Control API. See [group-sync.md](group-sync.md), "Content API".
