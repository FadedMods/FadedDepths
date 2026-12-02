# Changelog

## 1.1.3 - 2026-12-02 (WIP)

- Support B42.23.0 RC1 in the Java plugin and Lua bridge while retaining the earlier Build 42 targets.
- Finalize native chunks on both game builds. Builds with the legacy building callback still call it.
- Extend the dedicated smoke runner to select the exact game and FJL artifacts, test only on loopback, and record the artifact used for saved replay.

## 1.1.0 - 2026-10-02 (WIP underground expansion)

- Adapted all three authorized donors: 1,380 Sewars manholes/audio, 19 True Sewers outfalls/infrastructure/ambience, and eight HydeCo wells/air/mining concepts.
- Separate town sewer and cavern branches, power/ventilation/pump restoration, finite resource claims and persistent explored-room surveys.
- Custom ClearViewUI-style survey window and loading overlay, timed workstation actions and namespaced donor audio.
- Server-issued work tickets with elapsed-time, actor, distance, tool, depletion and replay checks; removed client-triggered death command.
- Schema 3 / generator 3; preserve all existing baked floor geometry and legacy coordinates.
- Fixed B42 256-tile allocation, grid-relative meta-cell lookups, case-sensitive packaged resources, proper native chunk-attached squares and inclusive BSP edge-wall loading.
- Bounded chunk repair, persistent operation stamps, reused metadata and population guards; keep dedicated destinations relevant through handoff.
- Added 16 underground integration checks, Lua interface smoke/preview and a real isolated dedicated-server runner. Live acceptance status is in AGENT_HANDOFF.md.


## 1.0.0 — 2026-09-01 (production)

- Hidden Knox Country entrances (hatches, cellars, caves, manholes) without rewriting city chunks. Risky hidden exits may teleport the party to a different town.
- 64 logical floors generated on demand, each with a named biome, buildings, sparse plants, and a tiny animal budget.
- Floor-clear rewards (vanilla items) once per player per floor per expedition. New descents refresh claims without reshuffling geometry.
- Dying on a normal dungeon floor returns you to the dungeon start. Danger floors (every 10th, plus collapse/arena biomes) remain lethal.
- Server impact: lower default budgets, batched lighting recalc, optional vegetation fail-soft, occupancy suspend, next-floor plan prefetch without commit.
- Save schema 2 / generator 2. Existing `faded_depths.bin` files migrate forward; committed tiles never regenerate.
- Staged as a **WIP tester drop** at `E:\Faded Mod Staging\FadedDepths`. Not on the Faded installer catalog. Live PZ sessions still outstanding.

## 1.0.0 — 2026-08-31

- Initial Build 42.20.4 Java-first dungeon + Louisville station (SAFE_INSTANCE default).
- Faded-branded poster/preview titled FADED DEPTHS; hooded-skull icon.
- Instance cells moved from 96,96 to **200,200** so Knox Reborn (0–121), RVs Reborn interiors, and Into The River (150–153) are not overwritten.
- **Not** a map pack: do not add `FadedDepths` to server `Map=`.
- Not yet published to the Faded installer catalog; live dedicated-server / in-game chunk tests are still outstanding.
- Docs: `docs/AGENT_HANDOFF.md` is the next-agent source of truth.
