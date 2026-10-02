# Release procedure

Do not publish if live mid-save, restart or dedicated-server tests fail. WIP status must remain visible until human SP streaming, descent, lighting/pathfinding, death-save and two-client gameplay pass.

1. Bump both mod.info versions, FadedDepths.VERSION, Gradle version, plugin JSON and release documentation. The JAR name follows the Gradle version.
2. Run `tools/validate.ps1`: 24 core checks, 16 underground checks, installed PZ API audit, packaged-resource/class audit, Lua parse/interface smoke and EN JSON validation.
3. Run `tools/dedicated-server-smoke.ps1`. The runner owns a new runtime/dedicated-smoke-* cache: baseline world, add the mod mid-save, restart and commit all donor entrance types, then restart again and verify saved digest/object counts. Synthetic test members prove native geometry/metadata/replay; they do not prove human client movement or multiplayer interaction.
4. Sync with `tools/sync-local.ps1`. It uses robocopy /E and removes only stale FadedDepths plugin JARs after path checks. Never use /MIR against the playable copy.
5. Stage only the playable FadedDepths folder from C:\Users\Luis\Zomboid\mods (42/, common/, root mod.info and art) into an empty mods-root.
6. Use the canonical installer packager in `E:\Mod Projects\Faded Local Mod Installer\github-app-repo\scripts\package_local_mods.py`, with that app's .venv Python, --mods-root, --output-dir and a new release tag. Do not use Compress-Archive. Validate ZIP paths, root, one current JAR, loader metadata, hashes/sizes and prepare_mod_zip.
7. Commit and push the requested source changes to FadedMods/FadedDepths.
8. Upload the ZIP to a new GitHub release in FadedMods/faded-mod-installer-cloud.
9. Surgically update only the FadedDepths object in Main manifest.json and manifests/faded-realms.json (already present in both). Preserve WIP, dependencies, other mod entries and catalog loader blocks. Set pluginVersion, ZIP URL/name, SHA-256, size, uncompressed size and required free bytes from the actual package.
10. Commit/push those two catalog files. Verify public raw catalogs and run an actual download/prepare check with the installer. The manifest URLs stay the same; players use Refresh Mod List.

The installer owner instructions exclude routine updates/restarts of OVH and Outback. Catalog publication does not authorize changing those hosts.

Hybrid metadata: requiresJavaLoader=true; minimumJavaLoaderVersion=0.3.4; javaEnvironment=BOTH; javaPluginId=faded.fadeddepths; javaPluginVersion=1.1.0; javaPluginMode=HYBRID.
