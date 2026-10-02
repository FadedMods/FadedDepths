# Architecture

## Authority

The dedicated server or single-player process is the only authority. Java plans, validates, persists, and commits. Lua sends commands, draws the ClearViewUI-style overlay/survey, plays donor ambience, and reads sandbox options.

Remote clients:

1. Request a transition.
2. Receive a floor digest and overlay payload.
3. Acknowledge readiness.
4. Are teleported only after the destination is committed and validated.

A digest mismatch fails closed. Clients do not write squares.

## Native integration

Targeted to 42.20.4; currently audited against installed Build 42.21.0 `projectzomboid.jar`:

- `zombie.basements.Basements` / `BasementsV1` / `BasementDefinition` / `BasementPlacement` / `BasementSpawnLocation`
- `NewMapBinaryFile.loadHeader` / `loadChunk` / `SpawnBasementInChunk` / `setChunkInWorld`
- `LotHeader`, `RoomDef`, `BuildingDef`, `IsoChunk`, `IsoMetaGrid`, `IsoMetaCell`
- Vanilla `.pzby` lots under `media/binmap/` and `media/basement_access/`
- Save file `map_basements.bin`

Faded Depths does not emit `.pzby` files. It uses the same lifecycle (Basements before/after meta-grid, `IsoChunk.loadInMainThread`) and the same metadata types (`RoomDef`, `BuildingDef`, `Zone`) after a baked tile plan is applied on the main thread.

## Endless floors

`IsoCell` Z range is finite. Each logical floor is a reserved instance cell starting at cell `(200,200)`, stride 2, at `z = -1`. Stairs/elevators are transition objects, not infinite downward Z.

Louisville Train Station annotation in vanilla: world tile `12811, 2472`. Additional hidden hatches exist across Knox Country (see `HiddenEntranceCatalog`). They never rewrite surface chunks.

Risky teleports are an intended part of the crawl: hidden surface exits, dungeon death-saves, and entrance handoffs all use `GameServer.sendTeleport` after the destination is known.

Default crawl length is **64** logical floors, generated on demand. Danger floors (every 10th, plus collapse/arena biomes) are lethal. Other dungeon deaths return the player to the dungeon start.

## Tick and packets

- No per-tick world scans.
- `SquareBudgetQueue` drains a bounded number of tile ops per tick.
- `PacketBudget` caps transition chatter.
- Encounter directors suspend when a floor has no occupancy.
- Tile recalc is batched per floor commit, not per square.
- Vegetation sprites are optional; a missing foliage sprite cannot fail a floor.
- Animal spawns are capped (default 4) because B42 `IsoAnimal` extends `IsoPlayer`.
- Only the current floor is committed. The next floor may be planned off-thread; it is not written until someone descends.

## Persistence

Atomic `faded_depths.bin` in the current save. Schema and generator versions are stored per registry and per floor. Committed geometry is the baked tile list; a newer generator never rewrites it.

See `docs/SAVE_SCHEMA.md` and `docs/PACKET_PROTOCOL.md`.

## Underground domains

`entrance/HiddenEntranceCatalog` loads the exact lowercase packaged CSV resource and uses a spatial index. `underground/UndergroundPlanner` adds saved node roles and traversable canals only to new plans. `UndergroundService` owns exploration, air, shared claims, prerequisites and timed player-scoped work tickets. `world/NativeUnderground` resolves real players/tools, applies vanilla environmental doses and budgets electricity updates alongside geometry.

Native commit preparation waits for ServerMap/IsoChunkMap loading without blocking. `IsoCell.createNewGridSquare` establishes chunk ownership and negative-level storage. The inclusive BSP wall footprint participates in loading and repair. Per-operation square stamps prevent duplicate writes. Encoded native RoomID/BuildingID and cell room maps attach indoor definitions. Bounds calculations use a separate scratch list; per-chunk finalization assigns room IDs before population. RoomDef/BuildingDef metadata is reused; persistent population guards prevent re-entry duplication. TAIL lifecycle callbacks schedule the baked plan on SquareBudgetQueue. Dedicated destinations remain relevant during pending travel and occupancy.

Donor branches use `district-TOWN/dungeon-N` and `cavern-TOWN/dungeon-N` identifiers. Cavern wells enter at fungal depth 4. Upward travel from a branch entry returns to the recorded surface hatch. The original station crawl remains available. Schema 3 appends per-player exploration and retains existing floor fields and geometry; full generator-3 tile digests coexist with legacy digests.
