# Faded Depths agent handoff

Written 2026-08-31 for the next agent. This is the operational truth. `DESIGN.md` does not exist; do not invent one.

Read in this order: `AGENTS.md` → this file → `docs/ARCHITECTURE.md` → `docs/COMPATIBILITY.md` → `docs/RELEASE.md`.

## What this project is

A **Java-first Project Zomboid Build 42.20.4** mod that adds:

1. A procedurally generated zombie dungeon of basement floors.
2. Loading-overlay party transitions between floors.
3. A procedurally assembled underground Louisville train station.
4. Dedicated-server authority.
5. Safe add-to-existing-save (default `SAFE_INSTANCE`).

It is **not** a map pack. It ships **no** `media/maps/` folder and **must not** be added to server `Map=`.

Working tree: `E:\Mod Projects\Faded Depths`  
Git: `https://github.com/FadedMods/FadedDepths.git` (branch `master`)  
Local playable copy: `C:\Users\Luis\Zomboid\mods\FadedDepths`  
(`C:\Users\Luis\Zomboid` is a junction to `E:\PZ User Data\Zomboid`.)

Latest source commit at handoff: `0c15d09` — instance cells moved off Knox/RVs/ITR.

## Identity (do not rename)

| Field | Value |
| --- | --- |
| Display name | Faded Depths |
| Mod folder / zip root | `FadedDepths` |
| `mod.info` id | `FadedDepths` |
| FJL plugin id | `faded.fadeddepths` (FJL requires `author.mod`; do not use bare `fadeddepths`) |
| Java package | `com.fadedmods.fadeddepths` |
| Plugin class | `com.fadedmods.fadeddepths.FadedDepthsPlugin` |
| JAR | `42/java/FadedDepths-1.0.0.jar` |
| Version | `1.0.0` |
| `versionMin` | `42.20.4` |
| `require=` | `FadedJavaLoaderBridge` |
| FJL minimum | `0.3.4` (`minimumLoaderVersion` in `faded-java-mod.json`) |
| Environment | `BOTH`, `transforming: true`, `required: true` |
| Lua command module | `FadedDepths` |
| Save file | `faded_depths.bin` (magic `FDEP`) |

## What was inspected before implementation

- Faded Java Loader at `C:\Users\Luis\OneDrive\Desktop\Faded's Java Loader` (0.3.4). Plugin/mixin docs: `PLUGIN_DEVELOPMENT.md`, `MIXIN_DEVELOPMENT.md`, `HYBRID_MOD_PACKAGING.md`.
- FJL API: `FJLPlugin.onLoad/onEnable/onGameReady`. Lua bind via mixin on `LuaManager.RunLuaInternal(String, boolean)` **RETURN**. Hive/FED/Water Expanded are the contract examples. Knox Reborn mixins `LuaManager.init()` — different method, no clash.
- Local FJL Bridge: `C:\Users\Luis\Zomboid\mods\FadedJavaLoaderBridge` (`modversion=0.3.8`).
- PZ 42.20.4 JAR: `E:\SteamLibrary\steamapps\common\ProjectZomboid\projectzomboid.jar`.
  - `GameClient.client` / `GameServer.server` (not `bClient`/`bServer`).
  - `LuaManager.RunLuaInternal` is **private** static; Mixin still targets it; audits use `getDeclaredMethod`.
  - Basements: `Basements`, `BasementsV1`, `BasementDefinition`, `BasementPlacement`, `BasementSpawnLocation`, `NewMapBinaryFile`, `RoomDef`, `BuildingDef`, `IsoChunk.loadInMainThread`, `IsoMetaGrid.getCellOrCreate`, `VirtualZombieManager.addZombiesToMap`, `GameServer.sendTeleport`.
  - Vanilla Louisville Train Station annotation: world tile **12811, 2472**.
- Donor (concepts only, licensed by Luis): Workshop `108600/3790727872` Ungodly Random Map Generator. Reused: deterministic RNG, BSP with edge walls, tick budgets, sprite proving idea, stable registry. **Do not copy** `URMG_Canvas` wholesale square-writing.

## Architecture as implemented

Java is authority. Lua is thin.

```
java-src/src/main/java/com/fadedmods/fadeddepths/
  FadedDepthsPlugin.java      FJL entry, BOTH, transforming
  FadedDepths.java            constants
  DepthsRuntime.java          server-authoritative engine
  rng/DepthsRng.java          deterministic stream (not ZombRand)
  plan/                       BSP, baker, FloorPlan, FloorGenerator
  modules/                    builtin + JSON override catalog
  validate/                   reachability / dimensions / exits
  persist/                    faded_depths.bin atomic save
  world/
    MapOccupancy.java         Knox/RVs/ITR cell bands + meta-grid
    InstanceAllocator.java    cells start at 200,200 stride 2, z=-1
    NativeCommitter.java      IsoGridSquare writes on main thread
    RoomDefBinder.java        RoomDef/BuildingDef + indoor zeds
    ChunkHook.java            IsoChunk.loadInMainThread / Basements.onNewChunkLoaded
    SquareBudgetQueue.java    ops-per-tick drain
    PzWorldProbe.java         live occupancy / native-in-place audit
  place/                      SAFE_INSTANCE, NATIVE_IN_PLACE, NEW_WORLD_NATIVE
  dungeon/                    transitions, encounter director
  station/                    LouisvilleStationService
  lua/LuaBridge.java          Kahlua JavaFunction bind
  mixin/
    LuaLoadMixin              RunLuaInternal RETURN
    BasementsLifecycleMixin   before/afterLoadMetaGrid TAIL, onNewChunkLoaded TAIL
    IsoChunkMainThreadMixin   loadInMainThread RETURN
```

Lua under `42/media/lua/{client,server,shared}/FadedDepths/`. Translations: `Translate/EN/*.json` (UI, IGUI, ContextMenu, Sandbox, Tooltip). Sandbox: `42/media/sandbox-options.txt`.

Endless floors are **horizontal instance cells**, not infinite Z. Stairs/elevators are transition objects; the server teleports the party only after destination tiles are committed and the client digest matches.

## Map compatibility (mandatory)

Measured 2026-08-31 from `E:\Mod Projects`:

| Pack | Cells | `Map=` |
| --- | --- | --- |
| Knox Reborn | lotheaders **0–121, 0–121** | Required 38-layer stack, `Muldraugh, KY` last. See `E:\Mod Projects\Knox Reborn\docs\SERVER_SETUP.md` |
| RVs Reborn | interiors **87–121, 46–118** plus `common/media/basement_access/*.pzby` | All five `RVsReborn_*` folders before the base world |
| Into The River | **150–153, 11–12** (`IntoTheRiver_OffworldVessel`) | That folder before the base world |

First implementation used instance origin **96,96** — that sits **inside Knox and RV interiors**. It was moved to **200,200**. `MapOccupancy` refuses those bands plus any cell `IsoMetaGrid.hasCell` already owns. Never reshuffle a floor that is already in `faded_depths.bin`.

Faded Depths **does not go on `Map=`**. Example when all four are enabled:

```ini
Mods=KnoxReborn;RVsReborn;IntoTheRiver;FadedJavaLoaderBridge;FadedDepths
Map=<unchanged Knox 38-layer stack>;RVsReborn_CoreInteriors;RVsReborn_ExpansionA;RVsReborn_ExpansionB;RVsReborn_Marine;RVsReborn_Military;IntoTheRiver_OffworldVessel;Muldraugh, KY
```

Do not alphabetize the Knox stack. Keep `Muldraugh, KY` last.

Basement mixins inject at **TAIL** so vanilla/RV `.pzby` spawn still runs first. ChunkHook only writes if our registry owns that chunk.

## Placement modes

- `SAFE_INSTANCE` — default, including existing saves. Attaches to configured entrance (default Louisville station 12811,2472). Generates station/dungeon in reserved cells. Never rewrites explored Louisville.
- `NATIVE_IN_PLACE` — opt-in. Dry-run audit. Refuse if explored/loaded/occupied/claimed/unsafe. Never partial apply.
- `NEW_WORLD_NATIVE` — new worlds only. Forced down to SAFE_INSTANCE on existing saves.

First boot on an existing save: persist registry, set `restartRequired`, tell the player/server to restart. Do not teleport anyone before that.

## Persistence

Atomic write: `faded_depths.bin.tmp` then rename. Schema 1, generator 1. Committed baked tiles are never regenerated because the generator version changed. See `docs/SAVE_SCHEMA.md`.

## Art

Poster, preview, and icon are Faded-branded (hooded skull, amethyst/graphite) using Hive poster as character reference. **FADED DEPTHS** is composited in code (`tools/title_assets.py`, Impact font) so the name is spelled correctly on poster **and** preview. Icon has no text. Loading overlay uses the preview PNG.

Do not regenerate titles with Imagine and ship garbled letters. Overlay exact strings.

## Tests that have actually been run

`cd java-src; .\gradlew.bat build installPlugin` — **passed**.

- `depthsSelfTest` — 15 cases: RNG, two connected floors, station assemble, validator, atomic registry, no regen after commit, digest mismatch, two parties, unsafe native reject, unique instance cells at 200+, Knox/RVs/ITR occupancy, module JSON, mid-save SAFE_INSTANCE, restart-stable coords, packet budget.
- `pzTargetAudit` — every PZ 42.20.4 surface the plugin compiles against.
- `verifyNoBundledGameClasses` — no `zombie.*` / Mixin / FJL in the JAR.
- `luac -p` on shipped Lua; EN JSON parses.

**Not run in Project Zomboid:**

- New SP world, existing SP save, fresh dedicated world, existing dedicated save.
- Restart after floors exist, reconnect inside a dungeon, two live parties.
- Live chunk write, lighting, pathfinding, RoomDef in the running engine.
- Live Knox+RVs+ITR stack with Faded Depths enabled.

Overall in-game confidence at handoff: **~35%**. Planner/registry: high. First live descent: unproven. Treat live `console.txt` / `server-console.txt` as the next source of truth.

## Release / installer status

**Not published** to `FadedMods/faded-mod-installer-cloud`. Luis’s original gate: do not upload if mid-save, restart, or dedicated-server tests fail. Those live tests have not been run.

Canonical packager (not `Compress-Archive`):

```powershell
# from E:\Mod Projects\Faded Local Mod Installer
github-app-repo\.venv\Scripts\python.exe scripts\package_local_mods.py `
  --mods-root <stage containing only FadedDepths/> `
  --output-dir <out> `
  --release-tag mod-assets-YYYY-MM-DD-faded-depths
```

Then `prepare_mod_zip` from the installer app. Manifest fields if/when publishing a **required** Java mod (CSR/Knox Reborn style):

```json
"requiresJavaLoader": true,
"minimumJavaLoaderVersion": "0.3.4",
"javaEnvironment": "BOTH",
"javaPluginId": "faded.fadeddepths",
"javaPluginVersion": "1.0.0",
"javaPluginMode": "HYBRID"
```

Surgical edit only of `github-mod-host-repo/manifest.json`. Do not disturb other entries. Do not bump `java_loader_*` blocks. Hive/FED/Water Expanded omit Java fields because they are optional; **this mod requires FJL**, so declare the full HYBRID block if published.

Last official packager ZIP (2026-08-31, before map-origin move): SHA `718847f081f485bb39812dbdc3441e30a926f32a9aedc3451c542a20bfe7be8f`. **Rebuild the ZIP after 0c15d09** before any upload — instance origin and occupancy code changed.

Playable sync (never `/MIR`):

```powershell
.\tools\sync-local.ps1
```

## Build / toolchain

- JDK 25 (`C:\Program Files\Eclipse Adoptium\jdk-25.0.3.9-hotspot`)
- Gradle wrapper 9.6.1 in `java-src/`
- `FJL_API_JAR` default: `C:/Users/Luis/OneDrive/Desktop/Faded's Java Loader/loader-api/build/libs/loader-api-0.3.4.jar`
- `FJL_AGENT_JAR` default: `.../release/FadedJavaLoader-Agent-0.3.4.jar`
- `PZ_GAME_JAR` default: `E:/SteamLibrary/steamapps/common/ProjectZomboid/projectzomboid.jar`
- Mixin compileOnly: `net.fabricmc:sponge-mixin:0.17.3+mixin.0.8.7`

## What the next agent should do first

1. Enable `FadedJavaLoaderBridge` + `FadedDepths` on a throwaway dedicated server that already has Knox Reborn’s exact `Map=` line. Do **not** add FadedDepths to `Map=`.
2. Boot, confirm FJL binds `faded.fadeddepths`, confirm `[FadedDepths] world init` and `Map= is not used`.
3. After the required restart, walk to 12811,2472 (or sandbox entrance), **Enter Faded Depths**.
4. Watch `console.txt` / `server-console.txt` for NativeCommitter / RoomDefBinder failures (missing sprites, ConnectNewSquare, RecalcAllWithNeighbours cost, teleport-before-commit).
5. Confirm instance cells land at **200,200+**, not 96,96, and that Knox/RV/ITR cells are untouched.
6. Only then consider installer publish per `docs/RELEASE.md`.

## Known sharp edges

- `Events.OnTick` drains the Java work queue every tick. Cheap when empty; lower `FadedDepths.OpsPerTick` if hitching during first commit.
- Sprite names are vanilla families (grey interior / commercial). They are **not** engine-proven at boot like URMG. Bad sprites will fail at commit time.
- `NATIVE_IN_PLACE` under Knox Louisville is expected to fail-closed (explored/loaded city). That is correct.
- Do not add `maps=` to `mod.info`. Do not invent a map folder to “fix” Map=.
- Do not regenerate committed floors. Do not `robocopy /MIR` the local copy.
- Preserve unrelated E:\Mod Projects work.

## Git history (this session)

| Commit | What |
| --- | --- |
| `2ec6a61` | Initial 1.0.0 Java/Lua/docs/JAR |
| `faa540d` | Installer packager ZIP rules; keep `.gitignore` out of playable copy |
| `ac3ae1d` | Faded-branded poster/icon/preview with exact **FADED DEPTHS** titles |
| `0c15d09` | Instance origin 200,200 + MapOccupancy for Knox/RVs/ITR; no Map= |

## Contacts in the tree

- `docs/ARCHITECTURE.md` — authority, native APIs, endless floors
- `docs/SAVE_SCHEMA.md` — `faded_depths.bin`
- `docs/PACKET_PROTOCOL.md` — `FadedDepths` commands
- `docs/ADMIN_GUIDE.md` — mid-save + server INI
- `docs/COMPATIBILITY.md` — FJL + map stack
- `docs/REMOVAL.md` — evacuate, do not delete chunks
- `docs/MODULE_AUTHORING.md` — JSON modules
- `docs/RELEASE.md` — packager and catalog
- `docs/TROUBLESHOOTING.md` — fail-closed messages
