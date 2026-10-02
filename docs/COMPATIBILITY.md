# Compatibility

- Project Zomboid **42.20.4** and **42.21.0** (`supportedPZBuilds`; versionMin remains 42.20.4). The installed JAR and live isolated tests are 42.21.0.
- Faded Java Loader **0.3.4+**.
- Faded Java Loader Bridge mod ID `FadedJavaLoaderBridge` (`require=` in `mod.info`).
- Transforming plugin; Mixin config `fadeddepths.mixins.json`, `@env(PREINIT)`, `JAVA_25`.
- Plugin does not bundle `zombie.*`, Kahlua, Mixin, or FJL classes.
- WorldDictionary: no script items are added. No generic script-path collisions; Lua lives under `FadedDepths/`.
- Translations: Build 42 unsuffixed JSON in `Translate/EN/`.
- Tiledefs: none shipped. Vanilla sprites only, proven conceptually from documented wall families.

Incompatible with other mods that also rewrite Louisville Train Station chunks when `NATIVE_IN_PLACE` is selected. `SAFE_INSTANCE` avoids that conflict.

## Knox Reborn, RVs Reborn, Into The River

Faded Depths **does not ship a map folder** and **must not be added to `Map=`**.

Those three mods do ship additive map cells. Measured from the E:\Mod Projects packages:

| Pack | Cells owned | `Map=` |
| --- | --- | --- |
| Knox Reborn | 0-121, 0-121 | Required 38-layer stack, `Muldraugh, KY` last |
| RVs Reborn | 87-121, 46-118 interiors plus native `.pzby` basement_access | All five `RVsReborn_*` folders before the base world |
| Into The River | 150-153, 11-12 (`IntoTheRiver_OffworldVessel`) | `IntoTheRiver_OffworldVessel` before the base world |

Dungeon/station instance cells start at **200,200**, east and south of all three. The allocator refuses authored/loaded cells and cells outside native world bounds. Empty in-bounds meta-grid slots are usable. Already committed floors are never moved.

Knox Reborn mixins `LuaManager.init`; Faded Depths mixins `LuaManager.RunLuaInternal` and Basements/IsoChunk at **TAIL**, so RV/vanilla basement spawn still runs first.

`SAFE_INSTANCE` does not rewrite Louisville, so Knox Reborn's Louisville layer stays intact.

## Donor and interface compatibility

The integrated donor code is adapted into Java authority rather than loading their original Lua runtime. No SEW/W globals, donor map folders, tile definitions or item/recipe scripts are shipped. Imported sound definitions live in scripts/FadedDepths and sound/FadedDepths. See UNDERGROUND_INTEGRATION.md and DONOR_IMPORT.json.

ClearViewUI is optional. The custom survey/overlay uses its theme when available and the same carbon/amethyst palette standalone. Existing saved floors receive no new nodes or air penalties. Vanilla pickaxes, ore/items and toxic-protection APIs are used; no new WorldDictionary item IDs are introduced.
