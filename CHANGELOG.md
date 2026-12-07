# Changelog

<!-- FORMAT

Replace {} With your value
Reference: https://keepachangelog.com/en/1.1.0/

## [{VERSION}] - {YYYY-MM-DD} (Format ISO 8601)

### {FIXED/ADDED/CHANGED/REMOVED/DEPRECATED/SECURITY/etc}

 -->

## [1.0.4] - 2026-12-03

Versions 1.0.2 to 1.0.4 (NeoForge 26.1.2) were developed by [Coaxgames](https://github.com/Coaxgames).

### FIXED
- Removed the 500-item grid limit that could hide valid registry items.
- Restored radius-based server block scanning while retaining the JEI-style UI.
- Added Netherite and generic suffix coverage to item search tests.

## [1.0.3] - 2026-12-03

### ADDED
- JEI-style scrollable item grid with suffix-based item filtering.
- Server and cache suffix searches for all item IDs matching the typed ending.

### CHANGED
- Replaced the old fixed item-grid layout with a screen-height-aware scrollable layout.
- Search entries now support finding item types by suffix instead of requiring one exact item ID.

## [1.0.2] - 2026-12-03

### FIXED
- Server-side searches now enumerate loaded chunk block entities instead of scanning every block position in the radius.
- Live server searches are detected reliably and exact item searches no longer fall back to stale cache results.
- Modded NeoForge item-handler containers are included in exact and contains searches.
- NeoForge runtime metadata accepts NeoForge 26.1.2.126 and newer builds.


## [1.0.1] - 2026-10-13

### FIXED
- Container names in search results now appear as translated names
  ("Chest", "Ender Chest", "Chest Boat") instead of internal class names
  (`class_2595`, "Chestblockentity").
- The HUD, GUI, and chat now use the same container names.
- The cache now stores block/entity IDs, ensuring names remain correct after a version change.
- Singular/plural corrections ("1 container", "1 item").
- Replacing hardcoded Indonesian text.
- New translation key
- Cleaning unused code


## [1.0.0] - 2026-05-04

### ADDED
- Search by keyword or exact item
- Highlighted containers in the world
- Particle trail guides you to results
- HUD shows container names and distance
- Works in multiplayer (with cache fallback)
