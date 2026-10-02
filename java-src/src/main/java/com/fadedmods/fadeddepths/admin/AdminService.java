package com.fadedmods.fadeddepths.admin;

import com.fadedmods.fadeddepths.DepthsRuntime;
import com.fadedmods.fadeddepths.dungeon.TransitionSession;
import com.fadedmods.fadeddepths.persist.FloorRecord;
import com.fadedmods.fadeddepths.place.WorldProbe;
import com.fadedmods.fadeddepths.station.LouisvilleStationService;

import java.util.Map;

public final class AdminService {
    private AdminService() {}

    public static String dispatch(DepthsRuntime runtime, WorldProbe probe, String command, String username, String arg) {
        if (command == null) {
            return "ERR|unknown command";
        }
        return switch (command.trim().toLowerCase()) {
            case "preflight" -> preflight(runtime, probe);
            case "generate" -> generate(runtime, probe, arg);
            case "inspect" -> inspect(runtime, arg);
            case "evacuate" -> evacuate(runtime);
            case "recover" -> recover(runtime, username);
            case "status" -> "OK|" + runtime.diagnostics.snapshot();
            case "enable" -> {
                runtime.sandbox.enabled = true;
                runtime.registry.entrancesDisabled = false;
                runtime.persist();
                yield "OK|enabled";
            }
            case "disable" -> {
                runtime.sandbox.enabled = false;
                runtime.registry.entrancesDisabled = true;
                runtime.persist();
                yield "OK|disabled";
            }
            default -> "ERR|unknown command " + command;
        };
    }

    private static String preflight(DepthsRuntime runtime, WorldProbe probe) {
        var plan = com.fadedmods.fadeddepths.place.MigrationPlanner.build(
                runtime.registry, probe, runtime.registry.firstBootComplete);
        return (plan.ok ? "OK|" : "ERR|") + plan.summary.replace('\n', ' ');
    }

    private static String generate(DepthsRuntime runtime, WorldProbe probe, String arg) {
        if (!runtime.sandbox.allowRegenerate && arg != null && arg.contains("force")) {
            return "ERR|regeneration is not permitted";
        }
        try {
            if ("station".equalsIgnoreCase(arg)) {
                FloorRecord station = LouisvilleStationService.ensureStation(runtime, probe);
                com.fadedmods.fadeddepths.lua.LuaBridge.enqueueCommit(runtime, station.floorId);
                return "OK|station=" + station.floorId + "|digest=" + station.planDigest;
            }
            TransitionSession session = runtime.beginTransition(arg == null ? "admin" : arg, "station", 1);
            com.fadedmods.fadeddepths.lua.LuaBridge.enqueueCommit(runtime, session.toFloorId);
            return "OK|floor=" + session.toFloorId + "|digest=" + session.digest;
        } catch (RuntimeException failure) {
            return "ERR|" + failure.getMessage();
        }
    }

    private static String inspect(DepthsRuntime runtime, String floorId) {
        if (floorId == null || floorId.isBlank()) {
            return "OK|floors=" + runtime.registry.floors.size()
                    + "|active=" + runtime.encounters.activeCount()
                    + "|queue=" + runtime.queue.depth()
                    + "|maxDepth=" + runtime.registry.maxDepth
                    + "|entrances=" + com.fadedmods.fadeddepths.entrance.HiddenEntranceCatalog.all().size()
                    + "|packets=" + runtime.packets.snapshot()
                    + "|" + runtime.diagnostics.snapshot();
        }
        FloorRecord record = runtime.registry.floor(floorId);
        if (record == null) {
            return "ERR|unknown floor";
        }
        return "OK|id=" + record.floorId
                + "|state=" + record.state
                + "|cell=" + record.cellX + "," + record.cellY
                + "|origin=" + record.originX + "," + record.originY + "," + record.originZ
                + "|digest=" + record.planDigest
                + "|occupancy=" + record.occupancy
                + "|rooms=" + (record.plan == null ? 0 : record.plan.rooms.size());
    }

    private static String evacuate(DepthsRuntime runtime) {
        var moved = runtime.evacuateAll();
        return "OK|evacuated=" + moved.size();
    }

    private static String recover(DepthsRuntime runtime, String username) {
        Map<String, Object> where = runtime.recoverPlayer(username);
        return "OK|x=" + where.get("x") + "|y=" + where.get("y") + "|z=" + where.get("z")
                + "|floor=" + where.get("floorId");
    }
}
