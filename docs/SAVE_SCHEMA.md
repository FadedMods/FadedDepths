# Save schema (`faded_depths.bin`)

Magic `FDEP` (`0x46444550`). Schema version `3`. Generator version `3`.

Schema 1 files load and migrate forward. Committed baked tiles are never regenerated.

Written atomically: `faded_depths.bin.tmp` then rename.

## Header

- magic int32
- schemaVersion int32
- generatorVersion int32
- moduleSetDigest UTF
- worldSeed int64
- worldId UTF
- placementMode UTF
- restartRequired bool
- firstBootComplete bool
- dungeonEnabled bool
- stationEnabled bool
- nativeStationPlaced bool
- entrancesDisabled bool
- surfaceEntrance X/Y/Z int32
- recovery X/Y/Z int32
- nextInstanceIndex int32
- failClosedReason UTF

## Floors

Each floor record stores identity, assigned cell, baked `FloorPlan` (rooms, cuts, connectors, tiles, zones, transitions), door/lock/objective/loot/encounter flags, occupancy, and fail reason.

## Parties / reconnect

Party members, checkpoint square, surface recovery square, transition state, digest.

## Schema 2 extras (after migrations)

- maxDepth int32
- expeditionCounter int32
- player progress: username, runId, deepest floor, floors completed, death-saves, deaths, last entrance, last surface X/Y/Z, claimed reward keys (`runId:floorId`)

## Migrations

Timestamped fromSchema/toSchema/reason/applied. Schema 1 files migrate forward into schema 2 with empty progress. Unknown newer schemas fail closed.

Committed floors are never regenerated because the generator version changed. New floors use generator 3 (biomes, underground workstations, canals and air systems). Existing committed floors keep their baked tiles.

## Schema 3 extension

After the unchanged schema 2 data, write exploration-player count, then each username, room-key count and UTF `floorId:roomId` keys. New counts are bounded on read. Schema 1/2 load with empty exploration and migrate forward. Unknown newer schemas reject before parsing floor data.

Utilities use existing `objectivesDone` keys; shared finite nodes use `lootSpawned` keys. Node IDs derive from saved `underground:TYPE:roomId` tile roles. They never regenerate for old plans. Native population/ecology guard keys also survive reloads; only encounter guard flags reset on an authorized new expedition.

Generator 3 digests include complete tile operations and exit Z/deltas. Generator 1/2 use their original digest algorithm. Legacy 300-tile origins remain fixed; reservations protect their actual 256-tile footprints. Native per-operation stamps are stored in square modData in normal PZ chunk files; the registry remains the authoritative baked plan for repair.
