# Faded Depths

A Java-first Project Zomboid Build 42.20.4 / 42.21.0 mod. It adds a zombie-filled procedural dungeon of basement floors, loading-screen transitions, and a procedurally assembled underground Louisville train station. Dedicated-server multiplayer and safe installation into existing saves are first-class requirements.

**Requires [Faded Java Loader Bridge](https://github.com/fadedmods/faded-java-loader).**

## Underground expansion 1.1.0

All three authorized donors contribute to one system: 1,407 manholes/outfalls/wells, separate town sewer and cavern branches, power/ventilation/pump restoration, finite mining and salvage, air quality and a custom ClearViewUI-style explored-room survey. See [integration details](docs/UNDERGROUND_INTEGRATION.md) and [UI preview](docs/UNDERGROUND_UI_PREVIEW.svg).

## What it does

- Plans floors with a deterministic Java BSP/graph generator and authored module connectors.
- Commits geometry through Build 42 squares, then attaches real `RoomDef` / `BuildingDef` metadata, lighting, pathfinding, and indoor zombie population.
- Presents deeper floors as reserved underground instance cells because the engine does not offer infinite Z. Default crawl is 64 named biome floors with buildings, plants, and a tiny animal budget.
- Hidden hatches across Knox Country (no city rewrite). Dying on a normal floor returns you to the dungeon start; danger floors are lethal.
- Keeps the dedicated server authoritative. Clients show the loading overlay and acknowledge readiness; they never generate the world.
- Defaults existing saves to `SAFE_INSTANCE`: a configured Louisville entrance is used as a bridge, and no explored city chunks are rewritten.

## Placement modes

| Mode | Use |
| --- | --- |
| `SAFE_INSTANCE` | Default for existing saves. Never rewrites explored Louisville. |
| `NATIVE_IN_PLACE` | Opt-in. Dry-run audit; refuse if explored, occupied, claimed, loaded, or otherwise unsafe. Never partially applies. |
| `NEW_WORLD_NATIVE` | New worlds only. Registers during the Basements pre-meta-grid lifecycle. |

## Build

Java 25, FJL 0.3.4+, local `projectzomboid.jar`.

```powershell
cd java-src
.\gradlew.bat build installPlugin
```

## Play

1. Install Faded Java Loader Bridge and this mod.
2. Enable both on the client and, for MP, on the dedicated server.
3. After adding the mod to an existing save, **restart the game or server once**.
4. Use the Louisville Train Station entrance (default `12811, 2472`), the configured sandbox coordinates, or a hidden hatch (Rosewood firehouse, West Point downtown, Echo Creek cave, and others). Stand within the entrance radius and use the context menu; donor manholes use two tiles. Underground, use the survey to find explored exits and nearby workstations.

Faded Depths is compatible with **Knox Reborn**, **RVs Reborn**, and **Into The River**. It does **not** use `Map=`. Keep those mods' map folders in `Map=` and add `FadedDepths` only to `Mods=`. Instance floors generate at cell **200,200+**, outside Knox (0-121), RV interiors, and the ITR vessel.

**Status 2026-10-02:** 1.1.0 WIP expansion. Java and Lua automated checks pass; the live isolated dedicated acceptance record and publication status are maintained in `docs/AGENT_HANDOFF.md`. Human SP streaming, lighting/pathfinding, death-save and two-client gameplay remain pending. Local playable copy: `C:\Users\Luis\Zomboid\mods\FadedDepths`.

See `docs/AGENT_HANDOFF.md` (current operational truth), `docs/ADMIN_GUIDE.md`, `docs/COMPATIBILITY.md`, and `docs/REMOVAL.md`.
