# Troubleshooting

| Symptom | Cause | Fix |
| --- | --- | --- |
| "Java bridge unavailable" | FJL not installed or plugin JAR missing | Install Faded Java Loader Bridge 0.3.4+ and `42/java/FadedDepths-1.1.0.jar` |
| "restart-required" | First boot after adding the mod | Restart the game or dedicated server once |
| Travel denied / digest error | Client and server plugin or module set differ | Match mod files exactly; disable Lua checksum bypasses |
| NATIVE_IN_PLACE rejected | Explored, loaded, occupied, or claimed destination | Leave the mode at SAFE_INSTANCE |
| Empty instance cells after restart | Chunks never streamed after commit | Re-enter the floor; chunk callbacks schedule replay; saved operation stamps skip existing writes |
| Tick hitch while generating | `OpsPerTick` too high | Lower sandbox ops budget (default is now 32) |
| Died and stayed dead in the dungeon | Danger floor, or death-save disabled | Danger floors are lethal on purpose. Normal floors should teleport to the start |
| No hatch option in Rosewood / West Point | Not inside the catalog radius, or hidden entrances disabled | Stand within ~12 tiles of the documented hatch; official station is still 12811, 2472 |
| Animals missing on a floor | Breed/definition missing, or budget 0 | Plants still stamp. Animal spawn is fail-soft and capped |
| Players stuck underground after uninstall | Expected; chunks are not auto-deleted | See `REMOVAL.md` |

Logs: `Zomboid/console.txt`, `Zomboid/server-console.txt`, `Zomboid/FadedJavaLoader/logs/fjl-latest.log`.

Admin inspect prints queue depth, packet counters, active floors, and last error.

Underground survey/work reasons are localized. `restore-power-first` means switchboard restoration precedes ventilation/pumping. `pickaxe-required` needs a usable vanilla pickaxe in the primary hand; `too-far` checks actual square/Z. Shared completed deposits stay depleted on new expeditions. Foul air uses vanilla mask/filter protection; ventilation or the sandbox hazard toggle resolves exposure.

`commit failed` is terminal for that transition and contains the native failure. Keep the logs and saved registry; do not delete WorldDictionary or reshuffle the plan. A destination outside native world bounds is refused rather than written. The dedicated smoke runner owns only runtime/dedicated-smoke-* caches and does not touch normal player saves.
