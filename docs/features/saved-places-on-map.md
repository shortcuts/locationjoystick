# Saved Places on the Map

Draws every saved favorite and route on the map screen and the floating map, so the user sees where their places are without opening a list.

Key files: `SavedPlacesLayers.kt` and the saved-places builders in `GeoJsonUtils.kt` (`:core:map`), the map screen and its sheets (`:feature:map:impl`), and the floating map (`:feature:widget:impl`).

## Behaviour

- One setting, on by default, under Settings → Favorites & routes. It controls both maps together. It is saved with the settings and round-trips through export; a backup without the key keeps it on.
- Favorites are small dots. A route is a dashed line with a dot at its start. There are no labels on the map: labels collide once a user has many places, and the name shows on tap.
- A tap on the map screen opens the item's existing sheet. A favorite opens the favorite detail (teleport, walk, walk via roads). A route opens the same start options as the routes sheet, so a route started from the map behaves like one started from the list.
- The floating map draws the places but takes no taps on them. It is a small window over another app, and its taps already walk or teleport.

## Constraints

- The saved layers sit under every live overlay, right above the base tiles. The live route, the walk line, the jitter circle and the position dot must always draw on top, so a saved place never hides what is moving.
- Saved places use their own colours, never the live route orange. A saved route that looks active would tell the user something is moving when it is not.
- The route line has a white casing so it stays readable on satellite tiles.
- The layers rebuild only when the favorites, routes, setting or map source change, never on a position tick. Rebuilding on each tick would cost battery for no visible change.
- Coordinates pass through the map projection like every other drawn point, so places line up on the AMap source ([map.md](map.md), "GCJ-02 boundary").
- Ids in the map data are escaped. An imported backup can carry any id, and a broken id must not break the layer.
- A tapped id that is no longer saved is ignored. The layer can lag a delete by one frame.
