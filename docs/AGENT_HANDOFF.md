# Current operational truth - 2026-10-02

Version **1.1.0 WIP**, schema **3**, generator **3**, plugin `faded.fadeddepths`, JAR `42/java/FadedDepths-1.1.0.jar`. The previous public Main/Faded Realms release was 1.0.3; the old unpublished-1.0.0 statements below are historical.

All three fully authorized donors contribute. Sewars supplies 1,380 manholes and three sounds; True Sewers supplies 19 outfalls, canal/catwalk and utility concepts plus two sounds; HydeCo supplies eight wells, air and finite mining concepts. New plans add utility and resource nodes. Town sewer/cavern branches, shared depletion, saved exploration, timed server-issued work tickets and custom ClearViewUI-style UI are implemented. See UNDERGROUND_INTEGRATION.md and DONOR_IMPORT.json.

Java owns authority and native mutation. Clients require FJL/Bridge and matching files and display the survey/loading UI. No media/maps, Map= entry, tiledefs or new item registry IDs. Saved geometry never reshuffles. Instance reservations start at 200,200 with native 256-tile cell math; legacy 300-based origins stay fixed and their actual footprints stay reserved.

Native commits now wait for chunk loading, attach squares through native storage, load inclusive edge walls, stamp operations, register encoded RoomID/BuildingID and reuse metadata. Room registration precedes bounded per-chunk room/navigation/lighting finalization. Pending destinations and occupied dedicated floors remain relevant. SP travel pins its streaming window until handoff, resets window bounds through native APIs and refuses an undersized window. SP streaming still needs human acceptance.

Validation: 24 core + 16 underground Java checks pass, including 192 connected plans, schema 2 migration, concurrent/replayed work, explored-room filtering, legacy footprints and chunk preparation budgets. Installed PZ API/class/resource audit passes on **42.21.0** (42.20.4 remains a supported target); all shipped Lua parses and the mocked client smoke passes. UI preview is generated from actual Lua drawing calls.

Live acceptance: all four isolated dedicated boots pass at runtime/dedicated-smoke-20261002-132922. They prove existing-save addition/restart and exercise every donor entrance type, native floor/room attachment, missing-actor rejection and saved digest/object-count replay. The final replay was repeated with the exact release JAR (SHA-256 38807011c15a414b2dcce54bb9c964ac30d4db45a9f99cc80acaa0c434f58783). See VALIDATION_1.1.0.json. Human descent, SP streaming, pathfinding/lighting, death-save and two real MP clients are **not** proven. Retain WIP in catalog/release text.

Local playable destination: C:\Users\Luis\Zomboid\mods\FadedDepths via tools/sync-local.ps1 (/E, never /MIR; only stale FadedDepths JARs are removed). Canonical installer packager is in E:\Mod Projects\Faded Local Mod Installer\github-app-repo. Update only the existing FadedDepths objects in Main and Faded Realms after the live gate passes. Installer owner excludes routine OVH/Outback updates and restarts.

Source work already present at task start included the schema-2 crawl, death/reward/ecology policies and unpublished documentation. It was preserved and incorporated, not reset. Implementation commit **6f14423** is pushed to FadedMods/FadedDepths master.

Published WIP prerelease: https://github.com/FadedMods/faded-mod-installer-cloud/releases/tag/mod-assets-2026-10-02-fadeddepths-1-1-0. Asset FadedDepths-v1.1.0.zip is 7,792,809 bytes, SHA-256 c636867d749f3a6b5b5a959d33e0bee96e1ea27ad92b204fe72c78a717d1a25e. Only the existing FadedDepths entries were changed in Main (124 mods) and Faded Realms (67 mods), cloud commit **da4f394**. All other entries and loader blocks are preserved. Manifest safety validation and GitHub CI pass: https://github.com/FadedMods/faded-mod-installer-cloud/actions/runs/37043787251.

Both public raw catalogs report 1.1.0 and the same asset hash. The actual installer downloaded and prepared the public ZIP successfully. Its JAR hash matches the final native-tested JAR and the local playable copy. Existing catalog URLs remain unchanged; users click Refresh Mod List. No remote server files were uploaded and no remote servers were restarted.

---

# Historical handoff (superseded by the current record above)

# Faded Depths agent handoff

**Closed 2026-09-01.** This is the operational truth. `DESIGN.md` does not exist; do not invent one.

Read in this order: `AGENTS.md` → this file → `docs/ARCHITECTURE.md` → `docs/COMPATIBILITY.md` → `docs/RELEASE.md`.

## Where the mod is tonight

Version **1.0.0 WIP**. Java-first PZ **42.20.4** dungeon. Not a map pack. Not on the Faded installer catalog.

| Copy | Path | State |
| --- | --- | --- |
| Source repo | `E:\Mod Projects\Faded Depths` | `master`, dirty working tree (see Git below) |
| GitHub | `https://github.com/FadedMods/FadedDepths.git` | Last **pushed** commit `33a49fe`. Today's crawl work is **not committed**. |
| Local playable | `C:\Users\Luis\Zomboid\mods\FadedDepths` | Synced 2026-09-01 (`.\tools\sync-local.ps1`, never `/MIR`) |
| Staging | `E:\Faded Mod Staging\FadedDepths` | Playable WIP drop + `STAGING.txt` + `DISCORD-WIP-POST.txt` |
| Installer catalog | `FadedMods/faded-mod-installer-cloud` | **Do not publish** until live mid-save, restart, and dedicated-server tests pass |

Shipped identity is unchanged: folder/`mod.info` `FadedDepths`, FJL plugin `faded.fadeddepths`, JAR `42/java/FadedDepths-1.0.0.jar`, save `faded_depths.bin` (magic `FDEP`). Schema **2**, generator **2**.

### Built and proven in this tree

`cd java-src; .\gradlew.bat build installPlugin` — **passed** 2026-09-01.

- `depthsSelfTest` — **24/24** (planner, registry, hidden catalog, 64-floor table, ecology stamps, rewards, death-save **policy**, schema 2, max-depth surface, occupancy suspend, queue dedup)
- `pzTargetAudit` — PZ 42.20.4 surfaces including `die`/`Kill`, inventory grant, `IsoAnimal`
- `verifyNoBundledGameClasses` — clean JAR
- `luac -p` on shipped Lua; EN JSON parses

### Not proven in Project Zomboid

No live SP or dedicated session has been run. Untested: first descent, chunk write, lighting, pathfinding, RoomDef, animal spawn, death mixin cancelling `die()`, hidden-hatch distance in the world, mid-save restart, two-party dedicated, Knox+RVs+ITR stack with this mod enabled.

**Confidence:** Java authority (plan/validate/persist/catalog/reward/death policy) high. First live descent unproven. Overall in-game **~55%**. Do not call this 90% until a dedicated descent, a death-save, and a hidden hatch are watched in `server-console.txt`.

### What the 1.0.0 WIP crawl actually does (code)

- Default **64** logical floors, lazy plan, commit only on descent. Instance cells start **200,200**, stride 2, `z = -1`. Never infinite Z.
- Hidden hatches across Knox Country (catalog only, no city rewrite). Risky hidden exits may teleport to another town.
- Floor-clear vanilla-item rewards, once per player per floor per expedition. “Begin a new descent” refreshes claims/encounters, **never** geometry.
- Non-danger dungeon death teleports to dungeon start. Danger floors (every 10th + collapse/arena) stay lethal. Mixin is authority-only (`!GameClient.client`).
- Teleport is the supported transition (stairs, hatches, hidden exits, death-saves).
- Server defaults lowered (3 active floors, 32 zeds, 32 ops/tick, 4 animals). Batched lighting recalc. Optional vegetation fail-soft. Occupancy 0 suspends the floor.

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
| Schema / generator | 2 / 2 (schema 1 files migrate forward) |

## What was inspected before implementation

- Faded Java Loader at `C:\Users\Luis\OneDrive\Desktop\Faded's Java Loader` (0.3.4). Plugin/mixin docs: `PLUGIN_DEVELOPMENT.md`, `MIXIN_DEVELOPMENT.md`, `HYBRID_MOD_PACKAGING.md`.
- FJL API: `FJLPlugin.onLoad/onEnable/onGameReady`. Lua bind via mixin on `LuaManager.RunLuaInternal(String, boolean)` **RETURN**. Hive/FED/Water Expanded are the contract examples. Knox Reborn mixins `LuaManager.init()` — different method, no clash.
- Local FJL Bridge: `C:\Users\Luis\Zomboid\mods\FadedJavaLoaderBridge` (`modversion=0.3.8`).
- PZ 42.20.4 JAR: `E:\SteamLibrary\steamapps\common\ProjectZomboid\projectzomboid.jar`.
  - `GameClient.client` / `GameServer.server` (not `bClient`/`bServer`).
  - `LuaManager.RunLuaInternal` is **private** static; Mixin still targets it; audits use `getDeclaredMethod`.
  - Basements: `Basements`, `BasementsV1`, `BasementDefinition`, `BasementPlacement`, `BasementSpawnLocation`, `NewMapBinaryFile`, `RoomDef`, `BuildingDef`, `IsoChunk.loadInMainThread`, `IsoMetaGrid.getCellOrCreate`, `VirtualZombieManager.addZombiesToMap`, `GameServer.sendTeleport`.
  - Death: `IsoGameCharacter.die()`, `Kill(IsoGameCharacter)`, `setHealth`. Animals: `IsoAnimal` extends `IsoPlayer` — keep the animal budget tiny.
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
  persist/                    faded_depths.bin atomic save (schema 2 + PlayerProgress)
  world/
    MapOccupancy.java         Knox/RVs/ITR cell bands + meta-grid
    InstanceAllocator.java    cells start at 200,200 stride 2, z=-1
    NativeCommitter.java      IsoGridSquare writes; batched recalc; optional tiles fail-soft
    RoomDefBinder.java        RoomDef/BuildingDef + indoor zeds
    ChunkHook.java            IsoChunk.loadInMainThread / Basements.onNewChunkLoaded
    SquareBudgetQueue.java    ops-per-tick drain (dedup per floor)
    EcologyPopulator.java     IsoAnimal spawn, fail-soft, cap 4
    PlayerLookup.java         SP/MP username lookup
    PzWorldProbe.java         live occupancy / native-in-place audit
  place/                      SAFE_INSTANCE, NATIVE_IN_PLACE, NEW_WORLD_NATIVE
  dungeon/                    transitions, encounters, FloorCatalog, rewards, death-save, ecology
  entrance/                   Knox Country hidden hatch catalog
  station/                    LouisvilleStationService
  lua/LuaBridge.java          Kahlua JavaFunction bind
  mixin/
    LuaLoadMixin              RunLuaInternal RETURN
    BasementsLifecycleMixin   before/afterLoadMetaGrid TAIL, onNewChunkLoaded TAIL
    IsoChunkMainThreadMixin   loadInMainThread RETURN
    IsoGameCharacterDeathMixin die/Kill HEAD, cancellable, IsoPlayer only
```

Lua under `42/media/lua/{client,server,shared}/FadedDepths/`. Translations: `Translate/EN/*.json`. Sandbox: `42/media/sandbox-options.txt`.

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

- `SAFE_INSTANCE` — default, including existing saves. Attaches to configured entrance (default Louisville station 12811,2472) or a hidden catalog hatch. Generates station/dungeon in reserved cells. Never rewrites explored Louisville.
- `NATIVE_IN_PLACE` — opt-in. Dry-run audit. Refuse if explored/loaded/occupied/claimed/unsafe. Never partial apply.
- `NEW_WORLD_NATIVE` — new worlds only. Forced down to SAFE_INSTANCE on existing saves.

First boot on an existing save: persist registry, set `restartRequired`, tell the player/server to restart. Do not teleport anyone before that.

## Persistence

Atomic write: `faded_depths.bin.tmp` then rename. Schema 2, generator 2. Schema 1 files migrate forward. Committed baked tiles are never regenerated because the generator version changed. See `docs/SAVE_SCHEMA.md`.

## Art

Poster, preview, and icon are Faded-branded (hooded skull, amethyst/graphite) using Hive poster as character reference. **FADED DEPTHS** is composited in code (`tools/title_assets.py`, Impact font) so the name is spelled correctly on poster **and** preview. Icon has no text. Loading overlay uses the preview PNG.

Do not regenerate titles with Imagine and ship garbled letters. Overlay exact strings.

## Release / installer status

**WIP tester drop only.** Staged at `E:\Faded Mod Staging\FadedDepths`. Discord copy: `docs/WIP_ANNOUNCEMENT.md` and `E:\Faded Mod Staging\FadedDepths\DISCORD-WIP-POST.txt`.

**Not published** to `FadedMods/faded-mod-installer-cloud`. Do not upload if mid-save, restart, or dedicated-server tests fail. Those live tests have not been run.

Canonical packager (not `Compress-Archive`):

```powershell
# from E:\Mod Projects\Faded Local Mod Installer
github-app-repo\.venv\Scripts\python.exe scripts\package_local_mods.py `
  --mods-root <stage containing only FadedDepths/> `
  --output-dir <out> `
  --release-tag mod-assets-YYYY-MM-DD-faded-depths
```

`--mods-root` must be a folder that contains **only** `FadedDepths/`. Do not point it at `E:\Faded Mod Staging` (that tree has every other Faded mod).

Then `prepare_mod_zip` from the installer app. Manifest fields if/when publishing a **required** Java mod (CSR/Knox Reborn style):

```json
"requiresJavaLoader": true,
"minimumJavaLoaderVersion": "0.3.4",
"javaEnvironment": "BOTH",
"javaPluginId": "faded.fadeddepths",
"javaPluginVersion": "1.0.0",
"javaPluginMode": "HYBRID"
```

Surgical edit only of `github-mod-host-repo/manifest.json`. Do not disturb other entries. Do not bump `java_loader_*` blocks.

Last official packager ZIP (2026-08-31, before map-origin move): SHA `718847f081f485bb39812dbdc3441e30a926f32a9aedc3451c542a20bfe7be8f`. **Rebuild the ZIP** from the 2026-09-01 staged tree before any upload.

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

## Git (close-out)

Pushed `origin/master` HEAD: **`33a49fe`** — prior handoff docs.

**Uncommitted on 2026-09-01** (must not be discarded): schema 2 crawl (hidden hatches, 64 floors, ecology, rewards, death-save, budgets), rebuilt JAR, Lua/sandbox/translations, this handoff. Untracked Java: `dungeon/{DeathService,EcologyPlanner,FloorCatalog,FloorTheme,RewardService}.java`, `entrance/`, `mixin/IsoGameCharacterDeathMixin.java`, `persist/PlayerProgress.java`, `world/{EcologyPopulator,PlayerLookup}.java`. Do **not** commit `.vscode/`.

If closing the GitHub side tonight, commit that tree, then push `master`. Staging folder is outside the repo.

## What the next session should do first

1. Commit/push the 2026-09-01 WIP if that was not done at close-out.
2. Enable `FadedJavaLoaderBridge` + `FadedDepths` on a throwaway dedicated server that already has Knox Reborn’s exact `Map=` line. Do **not** add FadedDepths to `Map=`.
3. Boot, confirm FJL binds `faded.fadeddepths`, confirm `[FadedDepths] world init` and `Map= is not used`.
4. After the required restart, walk to 12811,2472 (or a hidden hatch), **Enter Faded Depths**.
5. Watch `console.txt` / `server-console.txt` / `FadedJavaLoader/logs/fjl-latest.log` for NativeCommitter / RoomDefBinder failures (missing sprites, ConnectNewSquare, RecalcAllWithNeighbours cost, teleport-before-commit).
6. Confirm instance cells land at **200,200+**, not 96,96, and that Knox/RV/ITR cells are untouched.
7. Die on a non-danger floor: dungeon start, not a corpse. Die on floor 10: real death.
8. Clear a floor (vanilla item grant). Begin a new descent; rewards can be claimed again without the floor moving.
9. Only then consider installer publish per `docs/RELEASE.md`.

## Known sharp edges

- `Events.OnTick` drains the Java work queue every tick. Cheap when empty; lower `FadedDepths.OpsPerTick` if hitching during first commit.
- Wall/floor sprites are vanilla families. They are **not** engine-proven at boot like URMG. Structural sprites still fail the commit; vegetation is fail-soft.
- `NATIVE_IN_PLACE` under Knox Louisville is expected to fail-closed (explored/loaded city). That is correct.
- Do not add `maps=` to `mod.info`. Do not invent a map folder to “fix” Map=.
- Do not regenerate committed floors. Do not `robocopy /MIR` the local copy or staging copy.
- Preserve unrelated E:\Mod Projects work.
- `IsoAnimal` extends `IsoPlayer`. Keep `FadedDepths.AnimalBudget` low on dedicated servers.

## Git history

| Commit | What |
| --- | --- |
| `2ec6a61` | Initial 1.0.0 Java/Lua/docs/JAR |
| `faa540d` | Installer packager ZIP rules; keep `.gitignore` out of playable copy |
| `ac3ae1d` | Faded-branded poster/icon/preview with exact **FADED DEPTHS** titles |
| `0c15d09` | Instance origin 200,200 + MapOccupancy for Knox/RVs/ITR; no Map= |
| `33a49fe` | Document Faded Depths for the next agent (pre-crawl handoff) |
| *(uncommitted 2026-09-01)* | Hidden hatches, 64-floor crawl, ecology, rewards, death-save, schema 2, WIP staging |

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
- `docs/WIP_ANNOUNCEMENT.md` — Discord tester post
