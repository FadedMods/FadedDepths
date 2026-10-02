# Faded Depths 1.1.0 WIP - 2026-10-02

A unified underground expansion for Project Zomboid 42.20.4 and 42.21.0. Requires Faded Java Loader Bridge and FJL 0.3.4+. Existing saves use SAFE_INSTANCE and need one restart after first enabling the mod. Add FadedDepths only to Mods=.

- 1,407 donor manholes, outfalls and wells feeding separate town sewer/cavern branches.
- Saved switchboard, ventilation and pump restoration; finite salvage, minerals and fungus.
- Distance-based air quality, wet-sector pressure and vanilla mask/filter protection, with a sandbox hazard toggle.
- A custom ClearViewUI-style exploration survey and loading interface.
- Server-issued timed-work tickets, actual-location/tool checks, shared depletion and explored-room filtering.
- Schema 3 migration preserving existing floor geometry and coordinates.
- Native 256-tile allocation, proper chunk-attached square writes, inclusive boundary loading, replay-safe repairs and dedicated-server destination retention.

Validation passes: 40 Java checks, PZ 42.21.0 API/resource audits, Lua syntax/interface checks, and four isolated dedicated boots covering existing-save addition, restart, native room/floor commits for every donor and saved replay. Installer ZIP preparation and local playable parity also pass. Human SP streaming, descent, lighting/pathfinding, death-save and two-client gameplay are still pending; this remains a WIP release.

Default original entrance: Louisville Train Station 12811, 2472. Local playable copy: C:\Users\Luis\Zomboid\mods\FadedDepths.
