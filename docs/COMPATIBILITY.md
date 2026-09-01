# Compatibility

- Project Zomboid **42.20.4** only (`supportedPZBuilds` and `versionMin`).
- Faded Java Loader **0.3.4+**.
- Faded Java Loader Bridge mod ID `FadedJavaLoaderBridge` (`require=` in `mod.info`).
- Transforming plugin; Mixin config `fadeddepths.mixins.json`, `@env(PREINIT)`, `JAVA_25`.
- Plugin does not bundle `zombie.*`, Kahlua, Mixin, or FJL classes.
- WorldDictionary: no script items are added. No generic script-path collisions; Lua lives under `FadedDepths/`.
- Translations: Build 42 unsuffixed JSON in `Translate/EN/`.
- Tiledefs: none shipped. Vanilla sprites only, proven conceptually from documented wall families.

Incompatible with other mods that also rewrite Louisville Train Station chunks when `NATIVE_IN_PLACE` is selected. `SAFE_INSTANCE` avoids that conflict.
