# Removal and rollback

Faded Depths never deletes generated chunks automatically.

## Safe removal

1. Admin **Evacuate** (context menu or `Admin/evacuate`) to move players to the surface recovery point.
2. Entrances disable (`entrancesDisabled=true`).
3. Save and shut down the server.
4. Remove the mod from `Mods=` / client mods.
5. Restart. Generated instance cells remain in the save as ordinary map data.

## Rollback

- Keep a zip of the save from before the first Faded Depths boot.
- `faded_depths.bin` may be deleted only after evacuate; leftover instance cells stay but become unreachable without the mod.
- Do not restore an older `faded_depths.bin` onto a save whose chunks were written by a newer generator if floor IDs would disagree. Prefer the paired save+registry backup.

## Stranded players

If the mod is removed while someone is underground, load a backup or teleport with vanilla admin tools to `recoveryX/Y/Z` (default Louisville Train Station `12811, 2472, 0`).
