# Module authoring

Modules are named room templates with connector metadata. Built-in templates live in the Java plugin. Optional JSON overrides:

```
42/media/data/FadedDepths/modules/dungeon/*.json
42/media/data/FadedDepths/modules/station/*.json
```

## JSON

```json
{
  "id": "dungeon_custom",
  "kind": "dungeon",
  "role": "armory",
  "loot": "weapons",
  "roomDefName": "gunstore",
  "width": 7,
  "height": 7,
  "minDepth": 0,
  "weight": 5,
  "lockedBranch": false,
  "mandatoryObjective": false,
  "stationTrack": false,
  "connectors": "N,S"
}
```

`connectors` is a comma-separated list of `N/E/S/W`. Compatible connectors must face opposite directions, share type `door`, and share width.

`roomDefName` is a vanilla-style RoomDef name used for lighting, loot, and indoor zombie population.

Same `id` replaces the builtin. The module-set digest is hashed from the loaded catalog. Committed floors keep their baked tiles even if the digest later changes.

## Contract

A floor is only committed when `FloorValidator` accepts:

- legal dimensions
- reachability of mandatory rooms through BSP door cuts
- entrance spawn interior and unlocked
- at least one entrance transition
- complete floor sprite coverage
