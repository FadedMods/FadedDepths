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

Add `FadedDepths` and `FadedJavaLoaderBridge` to `Mods=` and `WorkshopItems=` as appropriate. Clients must run the same plugin hash; FJL already verifies plugin manifests.

See `tools/dedicated-server-smoke.ps1`.
