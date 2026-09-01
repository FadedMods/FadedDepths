# Troubleshooting

| Symptom | Cause | Fix |
| --- | --- | --- |
| "Java bridge unavailable" | FJL not installed or plugin JAR missing | Install Faded Java Loader Bridge 0.3.4+ and `42/java/FadedDepths-1.0.0.jar` |
| "restart-required" | First boot after adding the mod | Restart the game or dedicated server once |
| Travel denied / digest error | Client and server plugin or module set differ | Match mod files exactly; disable Lua checksum bypasses |
| NATIVE_IN_PLACE rejected | Explored, loaded, occupied, or claimed destination | Leave the mode at SAFE_INSTANCE |
| Empty instance cells after restart | Chunks never streamed after commit | Re-enter the floor; `IsoChunk.loadInMainThread` reapplies only if FadedDepths objects are missing |
| Tick hitch while generating | `OpsPerTick` too high | Lower sandbox ops budget |
| Players stuck underground after uninstall | Expected; chunks are not auto-deleted | See `REMOVAL.md` |

Logs: `Zomboid/console.txt`, `Zomboid/server-console.txt`, `Zomboid/FadedJavaLoader/logs/fjl-latest.log`.

Admin inspect prints queue depth, packet counters, active floors, and last error.
