# Faded Depths agent instructions

Read this file before changing the repository. Then read:

1. [docs/AGENT_HANDOFF.md](docs/AGENT_HANDOFF.md) — **current operational truth**
2. [README.md](README.md)
3. [docs/ARCHITECTURE.md](docs/ARCHITECTURE.md)
4. [docs/COMPATIBILITY.md](docs/COMPATIBILITY.md)
5. [CHANGELOG.md](CHANGELOG.md)
6. [docs/TROUBLESHOOTING.md](docs/TROUBLESHOOTING.md) when diagnosing a load/runtime failure

## Identity

- Display name: Faded Depths
- Mod ID / folder / zip root: `FadedDepths`
- FJL plugin ID: `faded.fadeddepths`
- Java package: `com.fadedmods.fadeddepths`
- Target: Project Zomboid **42.20.4**
- Requires: Faded Java Loader Bridge (`FadedJavaLoaderBridge`), FJL **0.3.4+**
- Git: `https://github.com/FadedMods/FadedDepths.git`
- Local playable copy: `C:\Users\Luis\Zomboid\mods\FadedDepths`

## Non-negotiable rules

- Java/FJL owns planning, validation, persistence, chunk commit, multiplayer authority, and budgets.
- Lua is a thin layer for overlay, translations, sandbox options, context menus, and command glue.
- The server is authoritative. Clients never generate geometry, loot, encounters, or floor state.
- Namespace everything under `FadedDepths` / `faded.fadeddepths`.
- **No `media/maps` folder. Never add this mod to server `Map=`.** Knox Reborn, RVs Reborn, and Into The River keep their documented `Map=` lines. Faded Depths is `Mods=` only.
- Instance cells start at **200,200**. Do not move them back to 96,96 (that overlaps Knox Reborn 0–121 and RVs interiors).
- Never reshuffle a floor already stored in `faded_depths.bin`.
- Do not copy Ungodly Random Map Generator square-writing wholesale. Reuse seeding, BSP, registries, validation, and tick budgets; commit through RoomDef/BuildingDef, IsoChunk, and Basements lifecycle hooks (mixins at TAIL).
- World mutations stay on the main thread. Planning may run off-thread on pure data.
- Existing saves default to `SAFE_INSTANCE`. `NATIVE_IN_PLACE` is fail-closed and opt-in.
- Do not use `robocopy /MIR` against the local playable copy. Use `.\tools\sync-local.ps1`.
- Do not publish to the Faded installer catalog until live mid-save, restart, and dedicated-server tests pass. See `docs/RELEASE.md`.
- Preserve unrelated work under `E:\Mod Projects`.

## Build

Java 25. From `java-src/`:

```powershell
.\gradlew.bat build installPlugin
```

That runs `depthsSelfTest`, `undergroundSelfTest`, `pzTargetAudit`, and `verifyNoBundledGameClasses`, then copies `FadedDepths-1.1.0.jar` into `42/java/`.

## First live debug

Enable `FadedJavaLoaderBridge` + `FadedDepths`. Do not add FadedDepths to `Map=`. Restart once after adding to an existing save. Entrance default: Louisville Train Station **12811, 2472**. Logs: `Zomboid/console.txt`, `Zomboid/server-console.txt`, `Zomboid/FadedJavaLoader/logs/fjl-latest.log`.
