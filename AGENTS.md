# Faded Depths agent instructions

Read this file before changing the repository. Then read `README.md`, `docs/ARCHITECTURE.md`, `CHANGELOG.md`, and `docs/TROUBLESHOOTING.md`.

## Identity

- Display name: Faded Depths
- Mod ID: `FadedDepths`
- Java / FJL plugin ID: `faded.fadeddepths`
- Package: `com.fadedmods.fadeddepths`
- Target: Project Zomboid Build 42.20.4
- Requires: Faded Java Loader Bridge (`FadedJavaLoaderBridge`), FJL 0.3.4+

## Layout

- Playable tree: `42/` (and `common/`)
- Java: `java-src/`
- Installed plugin JAR: `42/java/FadedDepths-1.0.0.jar`
- Local playable copy: `C:\Users\Luis\Zomboid\mods\FadedDepths`

## Rules

- Java/FJL owns planning, validation, persistence, chunk commit, multiplayer authority, and budgets.
- Lua is a thin layer for overlay, translations, sandbox options, context menus, and command glue.
- The server is authoritative. Clients never generate geometry, loot, encounters, or floor state.
- Namespace everything under `FadedDepths` / `faded.fadeddepths`.
- Do not copy Ungodly Random Map Generator square-writing wholesale. Reuse seeding, BSP, registries, validation, and tick budgets; commit through RoomDef/BuildingDef, IsoChunk, and Basements lifecycle hooks.
- World mutations stay on the main thread. Planning may run off-thread on pure data.
- Never regenerate a floor whose geometry is already committed.
- Existing saves default to `SAFE_INSTANCE`. `NATIVE_IN_PLACE` is fail-closed and opt-in.
- Do not use `robocopy /MIR` against the local playable copy.

## Build

```powershell
cd java-src
.\gradlew.bat build installPlugin
```

`build` runs `depthsSelfTest`, `pzTargetAudit`, and `verifyNoBundledGameClasses`.

## Release

Follow `docs/RELEASE.md`. Portable ZIP paths must use forward slashes. Do not publish if mid-save, restart, or dedicated-server tests fail.
