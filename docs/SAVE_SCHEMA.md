# Save schema (`faded_depths.bin`)

Magic `FDEP` (`0x46444550`). Schema version `1`. Generator version `1`.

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

## Migrations

Timestamped fromSchema/toSchema/reason/applied. Schema 1 currently records the identity of a forward migration; unknown newer schemas fail closed.

Committed floors are never regenerated because the generator version changed.
