package com.fadedmods.fadeddepths.world;

import com.fadedmods.fadeddepths.DepthsRuntime;
import com.fadedmods.fadeddepths.persist.FloorRecord;
import com.fadedmods.fadeddepths.underground.UndergroundService;
import com.fadedmods.fadeddepths.underground.UndergroundPlanner;
import zombie.characters.CharacterStat;
import zombie.characters.IsoPlayer;
import zombie.iso.IsoWorld;

/** Main-thread engine adapter; network clients never invoke mutations. */
public final class NativeUnderground {
    private static final java.util.Map<String, java.util.Iterator<com.fadedmods.fadeddepths.plan.TileOp>> POWER_JOBS =
            new java.util.LinkedHashMap<>();
    private NativeUnderground() {}

    public static UndergroundService.Actor actor(String username) {
        if (!NativeCommitter.isAuthority()) return null;
        Object found = PlayerLookup.byUsername(username);
        if (!(found instanceof IsoPlayer player)) return null;
        var tool = player.getPrimaryHandItem();
        boolean pickaxe = tool != null && tool.getCondition() > 0
                && ("Base.PickAxe".equals(tool.getFullType()) || "Base.PickAxeForged".equals(tool.getFullType()));
        return new UndergroundService.Actor(username, (int)Math.floor(player.getX()), (int)Math.floor(player.getY()),
                (int)Math.floor(player.getZ()), !player.isDead(), pickaxe);
    }

    public static void schedulePower(FloorRecord floor) {
        if (floor != null && floor.plan != null)
            POWER_JOBS.put(floor.floorId, floor.plan.tiles.stream()
                    .filter(t -> t.kind == com.fadedmods.fadeddepths.plan.TileKind.FLOOR).iterator());
    }

    public static void drainPower(DepthsRuntime runtime, int budget) {
        if (!NativeCommitter.isAuthority() || IsoWorld.instance == null || IsoWorld.instance.getCell() == null) return;
        var jobs = POWER_JOBS.entrySet().iterator();
        while (jobs.hasNext() && budget > 0) {
            var job = jobs.next();
            var floor = runtime.registry.floor(job.getKey());
            if (floor == null) { jobs.remove(); continue; }
            boolean powered = UndergroundService.utility(floor, UndergroundPlanner.Type.POWER);
            while (job.getValue().hasNext() && budget > 0) {
                var tile = job.getValue().next(); budget--;
                var square = IsoWorld.instance.getCell().getGridSquare(tile.x, tile.y, tile.z);
                if (square != null) square.setHaveElectricity(powered);
            }
            if (!job.getValue().hasNext()) jobs.remove();
        }
    }

    public static void clear() { POWER_JOBS.clear(); }

    public static void applyChunkPower(FloorRecord floor, int x0, int y0) {
        if (!NativeCommitter.isAuthority() || floor == null || floor.plan == null
                || IsoWorld.instance == null || IsoWorld.instance.getCell() == null) return;
        boolean powered = UndergroundService.utility(floor, UndergroundPlanner.Type.POWER);
        for (int x = x0; x < x0 + 8; x++) for (int y = y0; y < y0 + 8; y++) {
            if (x >= floor.originX && y >= floor.originY && x < floor.originX + floor.width && y < floor.originY + floor.height) {
                var square = IsoWorld.instance.getCell().getGridSquare(x, y, floor.originZ);
                if (square != null) square.setHaveElectricity(powered);
            }
        }
    }

    /** One game-minute event, with bounded doses and vanilla mask/filter handling. */
    public static void minute(DepthsRuntime runtime) {
        if (!NativeCommitter.isAuthority() || !runtime.sandbox.enabled || !runtime.sandbox.undergroundHazards) return;
        runtime.underground.prune();
        for (String username : runtime.registry.playerCheckpoints.keySet()) {
            Object found = PlayerLookup.byUsername(username);
            if (!(found instanceof IsoPlayer player) || player.isDead()) continue;
            FloorRecord floor = runtime.registry.floorAtWorld((int)player.getX(), (int)player.getY());
            if (floor == null || !floor.geometryFrozen() || (int)player.getZ() != floor.originZ) continue;
            var air = UndergroundService.air(floor, (int)player.getX(), (int)player.getY());
            var stats = player.getStats();
            if (air.level() < 75) {
                float fatigue = stats.get(CharacterStat.FATIGUE);
                stats.set(CharacterStat.FATIGUE, Math.min(1f, fatigue + 0.0015f));
            }
            if (air.level() < 40 && !player.isProtectedFromToxic(true)) {
                float poison = stats.get(CharacterStat.POISON);
                stats.set(CharacterStat.POISON, Math.max(poison, Math.min(10f, poison + 0.15f)));
            }
        }
    }
}
