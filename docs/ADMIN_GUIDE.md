# Mid-save administrator guide

## First boot on an existing save

1. Install Faded Depths and Faded Java Loader Bridge on **every** client and the dedicated server.
2. Start once. The Java layer creates `faded_depths.bin`, scans instance cells, and builds a migration plan **without** mutating Louisville.
3. If the plan fails, the mod fail-closes and logs the reason. Fix the conflict; do not force `NATIVE_IN_PLACE`.
4. **Restart** the game or server. Players may then use the configured entrance.

Default entrance: vanilla Louisville Train Station annotation `12811, 2472`. Change `FadedDepths.EntranceX/Y/Z` if you want a manhole or door elsewhere. SAFE_INSTANCE never replaces that building.

## Commands (admin context menu)

- Preflight — dry-run placement and registry health
- Generate station / floor — only if regeneration is allowed, and never for entered floors
- Inspect — cells, digest, occupancy, budgets
- Evacuate — move everyone to the surface recovery point and disable entrances
- Recover — send the local admin to the last checkpoint or surface

## Dedicated server

Add `FadedDepths` and `FadedJavaLoaderBridge` to **`Mods=` only**. Do **not** put Faded Depths on **`Map=`**. There is no `media/maps` folder; adding a fake map name will show as a red missing layer.

Keep Knox Reborn / RVs Reborn / Into The River `Map=` lines exactly as those mods document. Example when all four are enabled:

```ini
Mods=KnoxReborn;RVsReborn;IntoTheRiver;FadedJavaLoaderBridge;FadedDepths
Map=PZF World Expansion;Delta Creek Munitions, KY;McCoy Crossing, KY;Forgotten Farm Bunker, KY;Muldraugh Southern Checkpoint, KY;Crossroads Checkpoint, KY;Stadium Evacuation Zone, KY;Floatopia, KY;Towhead Island FOB, KY;Fort Iron, KY;Fort Spiffo, KY;Ashenwood, KY;Fairhaven, KY;Fort Preston, KY;Fort Jadelake, KY;Buck's Hideaway, KY;Bunker 12, KY;Nettle Township, KY;Ed's Auto Salvage, KY;Iris Eyot, KY;Hazelnut Manor, KY;Fort Benning, KY;Community Center Township, KY;Warehouse District, KY;Grapeseed;LittleTownshipB42;Oakshire42;Sector-7 Breach;Sector-7 Breach Highway;Bunker Zero;Raven Creek;Camden County;bunker;Frede;Tikitown;PIElots;PZFAuthenticZones;RVsReborn_CoreInteriors;RVsReborn_ExpansionA;RVsReborn_ExpansionB;RVsReborn_Marine;RVsReborn_Military;IntoTheRiver_OffworldVessel;Muldraugh, KY
```

Do not alphabetize the Knox stack. Keep `Muldraugh, KY` last. Clients must run the same plugin hash; FJL already verifies plugin manifests.

See `tools/dedicated-server-smoke.ps1`.
