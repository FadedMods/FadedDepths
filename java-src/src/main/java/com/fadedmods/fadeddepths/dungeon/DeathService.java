package com.fadedmods.fadeddepths.dungeon;

import com.fadedmods.fadeddepths.DepthsRuntime;
import com.fadedmods.fadeddepths.FadedDepthsPlugin;
import com.fadedmods.fadeddepths.persist.FloorRecord;
import com.fadedmods.fadeddepths.persist.PlayerProgress;
import com.fadedmods.fadeddepths.plan.TransitionMark;
import com.fadedmods.fadeddepths.world.InstanceAllocator;
import com.fadedmods.fadeddepths.world.NativeCommitter;
import com.fadedmods.fadeddepths.world.PlayerLookup;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Dungeon death policy: a non-danger floor sends the player to the dungeon
 * start instead of killing them. Danger floors stay lethal. Teleport is the
 * supported transition (see agent rules: risky teleports are permitted).
 */
public final class DeathService {
    private DeathService() {}

    public static boolean shouldSave(FloorRecord floor, boolean deathSaveEnabled) {
        if (!deathSaveEnabled || floor == null) {
            return false;
        }
        if (floor.depth <= 0) {
            return true;
        }
        return !FloorCatalog.isDanger(floor.depth);
    }

    public static boolean trySaveLivingPlayer(Object character) {
        if (!isHumanPlayer(character)) {
            return false;
        }
        FadedDepthsPlugin plugin = FadedDepthsPlugin.instance();
        if (plugin == null || plugin.runtime() == null) {
            return false;
        }
        DepthsRuntime runtime = plugin.runtime();
        if (!runtime.authority || !runtime.sandbox.enabled || !runtime.sandbox.dungeonDeathSave) {
            return false;
        }
        try {
            Class<?> client = Class.forName("zombie.network.GameClient");
            if (client.getField("client").getBoolean(null)) {
                return false;
            }
        } catch (ReflectiveOperationException ignored) {
            // SP / missing field: treat as authority
        }
        try {
            float x = ((Number) character.getClass().getMethod("getX").invoke(character)).floatValue();
            float y = ((Number) character.getClass().getMethod("getY").invoke(character)).floatValue();
            String username = String.valueOf(character.getClass().getMethod("getUsername").invoke(character));
            FloorRecord floor = runtime.floorAtWorld((int) x, (int) y);
            if (floor == null) {
                return false;
            }
            if (!shouldSave(floor, runtime.sandbox.dungeonDeathSave)) {
                PlayerProgress progress = runtime.progressFor(username);
                progress.deaths++;
                runtime.persist();
                return false;
            }
            Map<String, Object> dest = runtime.dungeonStartFor(username);
            revive(character);
            PlayerProgress progress = runtime.progressFor(username);
            progress.deathSaves++;
            runtime.leaveFloor(username, floor.floorId);
            NativeCommitter.teleportTyped(character,
                    ((Number) dest.get("x")).floatValue(),
                    ((Number) dest.get("y")).floatValue(),
                    ((Number) dest.get("z")).floatValue());
            runtime.persist();
            return true;
        } catch (ReflectiveOperationException failure) {
            runtime.diagnostics.lastError = "death-save failed: " + failure.getMessage();
            return false;
        }
    }

    public static Map<String, Object> handleFromLua(DepthsRuntime runtime, String username, int x, int y, int z) {
        Map<String, Object> result = new LinkedHashMap<>();
        FloorRecord floor = runtime.floorAtWorld(x, y);
        if (floor == null) {
            result.put("ok", false);
            result.put("reason", "not-in-dungeon");
            return result;
        }
        if (!shouldSave(floor, runtime.sandbox.dungeonDeathSave)) {
            runtime.progressFor(username).deaths++;
            runtime.persist();
            result.put("ok", false);
            result.put("reason", "danger-floor");
            result.put("floorId", floor.floorId);
            result.put("lethal", true);
            return result;
        }
        Object player = PlayerLookup.byUsername(username);
        if (player != null) {
            revive(player);
        }
        Map<String, Object> dest = runtime.dungeonStartFor(username);
        runtime.progressFor(username).deathSaves++;
        runtime.leaveFloor(username, floor.floorId);
        if (player != null) {
            NativeCommitter.teleportTyped(player,
                    ((Number) dest.get("x")).floatValue(),
                    ((Number) dest.get("y")).floatValue(),
                    ((Number) dest.get("z")).floatValue());
        }
        runtime.persist();
        result.put("ok", true);
        result.put("saved", true);
        result.putAll(dest);
        return result;
    }

    public static Map<String, Object> startSquare(FloorRecord start) {
        Map<String, Object> dest = new LinkedHashMap<>();
        dest.put("ok", true);
        if (start != null && start.plan != null) {
            TransitionMark spawn = start.plan.entrance();
            if (spawn != null) {
                dest.put("x", spawn.x);
                dest.put("y", spawn.y);
                dest.put("z", spawn.z);
                dest.put("floorId", start.floorId);
                return dest;
            }
        }
        dest.put("x", 0);
        dest.put("y", 0);
        dest.put("z", 0);
        dest.put("floorId", start == null ? "" : start.floorId);
        return dest;
    }

    public static boolean inInstanceCell(int tileX, int tileY) {
        int cellX = Math.floorDiv(tileX, com.fadedmods.fadeddepths.FadedDepths.CELL_SIZE_TILES);
        int cellY = Math.floorDiv(tileY, com.fadedmods.fadeddepths.FadedDepths.CELL_SIZE_TILES);
        return InstanceAllocator.isInstanceCell(cellX, cellY);
    }

    private static void revive(Object player) {
        try {
            player.getClass().getMethod("setHealth", float.class).invoke(player, 0.55f);
            try {
                player.getClass().getMethod("setOnDeathDone", boolean.class).invoke(player, false);
                player.getClass().getMethod("setOnKillDone", boolean.class).invoke(player, false);
            } catch (NoSuchMethodException ignored) {
                // older/newer surface
            }
            Object body = player.getClass().getMethod("getBodyDamage").invoke(player);
            if (body != null) {
                try {
                    body.getClass().getMethod("setOverallBodyHealth", float.class).invoke(body, 55f);
                } catch (NoSuchMethodException ignored) {
                    // keep health from setHealth
                }
            }
        } catch (ReflectiveOperationException ignored) {
            // best-effort revive; teleport still happens
        }
    }

    private static boolean isHumanPlayer(Object character) {
        if (character == null) {
            return false;
        }
        String name = character.getClass().getName();
        return "zombie.characters.IsoPlayer".equals(name);
    }
}
