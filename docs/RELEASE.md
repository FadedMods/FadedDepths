# Release procedure

Do not publish if mid-save, restart, or dedicated-server tests fail.

1. Bump `modversion` in both `mod.info` files, `FadedDepths.VERSION`, plugin JSON, jar name, and `CHANGELOG.md` / `RELEASE_NOTES.md`.
2. `cd java-src; .\gradlew.bat build installPlugin`
3. `.\tools\validate.ps1`
4. Commit and push the source repository.
5. Stage only the playable folder (`42/`, `common/`, root `mod.info`/art). Package with the installer tool, which writes `/` in both ZIP headers:

```powershell
$installer = "E:\Mod Projects\Faded Local Mod Installer"
.\.venv\Scripts\python.exe "$installer\scripts\package_local_mods.py" --mods-root <stage> --output-dir <out> --release-tag mod-assets-YYYY-MM-DD-faded-depths
```

Do not use `Compress-Archive`. `tools\package-release.ps1` is a fallback; the installer packager is canonical.
6. Upload the ZIP to a GitHub release on `FadedMods/faded-mod-installer-cloud`.
7. Add or update **only** the `FadedDepths` object in `manifest.json`. Do not rewrite other mods.
8. Verify the public URL, SHA-256, size, uncompressed size, and installer prepare path.
9. Robocopy `/E` (never `/MIR`) to `C:\Users\Luis\Zomboid\mods\FadedDepths`.

Manifest fields for this hybrid:

```json
"requiresJavaLoader": true,
"minimumJavaLoaderVersion": "0.3.4",
"javaEnvironment": "BOTH",
"javaPluginId": "faded.fadeddepths",
"javaPluginVersion": "1.0.0",
"javaPluginMode": "HYBRID"
```
