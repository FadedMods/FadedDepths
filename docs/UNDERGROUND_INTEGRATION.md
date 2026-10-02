# Underground integration: 1.1.0

The three Workshop donors are adapted into one Faded Depths system. Luis granted full code and asset rights. The reproducible importer is `tools/import-underground-donors.py`; `DONOR_IMPORT.json` records source and imported-asset SHA-256 hashes.

| Donor | Concrete contribution | Integration |
| --- | --- | --- |
| Sewars (3810188405) | 1,380 surveyed manholes; ladder, lid and drip audio; contaminated sewer sectors | Catalog entrances feed town sewer branches; wet sectors affect air pressure; namespaced audio assets |
| True Sewers (3810990637) | 19 outfalls from its network files; canal/catwalk pattern; switchboard, ventilation and pump mechanics; ambience and tunnel drip | New saved plans receive traversable canals and workstations; Java persists restoration; native electricity follows the shared operation budget |
| HydeCo UnderGround (3811471690) | Eight dry-well sites; distance-based air bands, vanilla respiratory protection and finite mining | Wells lead to town cavern branches; Java evaluates air and validates timed pickaxe work; mineral and fungus claims are shared and persistent |

The 1,407 imported entrances supplement the original hidden-hatch catalog. Manholes/outfalls share a sewer branch by town; wells share a separate cavern branch by town. Each branch continues through the existing biome crawl. Its first entrance returns to the player's recorded surface entrance. Hidden exits retain the existing risky cross-town travel policy.

## Player loop

Descend, survey explored rooms, restore the switchboard, then restore ventilation or the pump. Explore shelters, maintenance rooms and caverns. Mine an ore node with a usable vanilla pickaxe in the primary hand, gather fungus, or salvage a cache. Shared nodes are finite across players and expeditions. Utility restoration is persistent. A new expedition refreshes existing floor-clear rewards and encounters without resetting mineral deposits or geometry.

Air is fresh, stale or foul according to distance from the entrance, depth, wet-sector pressure and working ventilation. The entry area and rest floors provide fresh air. Stale air adds a small fatigue dose per game minute; foul air adds a bounded vanilla poison dose unless vanilla mask/filter protection succeeds. `FadedDepths.UndergroundHazards` disables these environmental doses. Flood pressure is an environmental abstraction; canals retain walkable floors and pumping does not physically drain liquid tiles.

## Custom interface

`Theme.lua`, `UndergroundPanel.lua` and `LoadingOverlay.lua` use ClearViewUI's carbon, gunmetal and amethyst palette, with custom map, air meter, utility indicators and nearby-work controls. ClearViewUI is optional: its live theme is used when installed, and the same palette is provided independently. The map reveals only rooms the server has recorded for that player. See `UNDERGROUND_UI_PREVIEW.svg`, rendered from the actual Lua drawing calls.

## Authority and saved state

Lua draws and sends commands. Java checks actual player location, Z, life state, tool condition, node identity, cooldowns, elapsed work and session membership. Server-issued work tickets are scoped to one player and floor and expire. Claims are persisted before inventory delivery, preventing replay duplication; a crash between claim and delivery can lose a reward rather than duplicate it.

Schema 3 appends per-player exploration to schema 2. Node identities live in baked tile roles; depletion and utility state use existing per-floor flags. Generator 3 applies only to newly generated plans. Existing plans, origins and transition coordinates remain fixed; old 300-based footprints are protected alongside current 256-tile cell reservations.

Native commits wait asynchronously for PZ chunks, include BSP edge walls, attach squares through native chunk storage, and stamp each operation for idempotent replay. Room/building metadata is reused on repair. Pending destinations and occupied floors remain relevant on the dedicated server. Chunk-load callbacks schedule work on the bounded main-thread queue.

## Scope and acceptance

No donor runtime globals, map folders, tile definitions, item scripts or recipes are installed. Imported sounds and generated data use FadedDepths paths and IDs. Vanilla item IDs and sprites avoid donor registry collisions. Donor coordinates are vanilla-world surveys; a map replacement may move the visible surface asset.

Automated planner, persistence, adversarial-command and Lua-interface checks are distinct from live acceptance. The isolated dedicated runner performs baseline, existing-save addition, restart/native commit and saved replay boots. Human descent, SP streaming, lighting/pathfinding, death-save and two-client gameplay still require observation. Published builds retain the WIP designation until those checks pass.
