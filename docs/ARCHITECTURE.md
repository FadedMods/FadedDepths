# Architecture

## Authority

The dedicated server or single-player process is the only authority. Java plans, validates, persists, and commits. Lua sends commands, draws the overlay, and reads sandbox options.

Remote clients:

1. Request a transition.
2. Receive a floor digest and overlay payload.
3. Acknowledge readiness.
4. Are teleported only after the destination is committed and validated.

A digest mismatch fails closed. Clients do not write squares.

## Native integration

Inspected against Build 42.20.4 `projectzomboid.jar`:

- `zombie.basements.Basements` / `BasementsV1` / `BasementDefinition` / `BasementPlacement` / `BasementSpawnLocation`
- `NewMapBinaryFile.loadHeader` / `loadChunk` / `SpawnBasementInChunk` / `setChunkInWorld`
- `LotHeader`, `RoomDef`, `BuildingDef`, `IsoChunk`, `IsoMetaGrid`, `IsoMetaCell`
- Vanilla `.pzby` lots under `media/binmap/` and `media/basement_access/`
- Save file `map_basements.bin`

Faded Depths does not emit `.pzby` files. It uses the same lifecycle (Basements before/after meta-grid, `IsoChunk.loadInMainThread`) and the same metadata types (`RoomDef`, `BuildingDef`, `Zone`) after a baked tile plan is applied on the main thread.

## Endless floors

`IsoCell` Z range is finite. Each logical floor is a reserved instance cell starting at cell `(96,96)`, stride 2, at `z = -1`. Stairs/elevators are transition objects, not infinite downward Z.

Louisville Train Station annotation in vanilla: world tile `12811, 2472`.

## Tick and packets

- No per-tick world scans.
- `SquareBudgetQueue` drains a bounded number of tile ops per tick.
- `PacketBudget` caps transition chatter.
- Encounter directors suspend when a floor has no occupancy.

## Persistence

Atomic `faded_depths.bin` in the current save. Schema and generator versions are stored per registry and per floor. Committed geometry is the baked tile list; a newer generator never rewrites it.

See `docs/SAVE_SCHEMA.md` and `docs/PACKET_PROTOCOL.md`.
