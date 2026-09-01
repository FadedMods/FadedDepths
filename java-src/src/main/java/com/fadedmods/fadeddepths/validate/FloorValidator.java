package com.fadedmods.fadeddepths.validate;

import com.fadedmods.fadeddepths.FadedDepths;
import com.fadedmods.fadeddepths.plan.Cut;
import com.fadedmods.fadeddepths.plan.FloorPlan;
import com.fadedmods.fadeddepths.plan.RoomNode;
import com.fadedmods.fadeddepths.plan.TileKind;
import com.fadedmods.fadeddepths.plan.TileOp;
import com.fadedmods.fadeddepths.plan.TransitionMark;

import java.util.ArrayDeque;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;

public final class FloorValidator {
    private FloorValidator() {}

    public static ValidationReport validate(FloorPlan plan) {
        ValidationReport report = new ValidationReport();
        if (plan == null) {
            report.error("plan is null");
            return report;
        }
        if (plan.floorId == null || plan.floorId.isBlank()) {
            report.error("missing floor id");
        }
        if (plan.width < 8 || plan.height < 8 || plan.width > FadedDepths.MAX_FLOOR_SPAN
                || plan.height > FadedDepths.MAX_FLOOR_SPAN) {
            report.error("illegal dimensions " + plan.width + "x" + plan.height);
        }
        if (plan.rooms.isEmpty()) {
            report.error("no rooms");
            return report;
        }
        for (RoomNode room : plan.rooms) {
            if (!room.legal()) {
                report.error("illegal room " + room.id);
            }
            if (room.width() > plan.width + 2 || room.height() > plan.height + 2) {
                report.error("room " + room.id + " exceeds floor");
            }
        }
        if (plan.transitions.isEmpty()) {
            report.error("no exits");
        }
        boolean hasEntrance = false;
        boolean hasDeeper = false;
        for (TransitionMark mark : plan.transitions) {
            RoomNode host = plan.roomAt(mark.x, mark.y);
            if (host == null) {
                report.error("transition " + mark.id + " is outside rooms");
            }
            if (mark.targetDepthDelta < 0 || "entrance".equals(mark.kind)) {
                hasEntrance = true;
            }
            if (mark.targetDepthDelta > 0) {
                hasDeeper = true;
            }
        }
        if (!hasEntrance) {
            report.error("missing entrance");
        }
        if (!hasDeeper) {
            report.warn("no deeper transition");
        }
        if (!reachable(plan, report)) {
            report.error("not all mandatory rooms are reachable from the entrance");
        }
        if (!spawnSafe(plan)) {
            report.error("entrance spawn is not interior walkable");
        }
        int floors = 0;
        for (TileOp tile : plan.tiles) {
            if (tile.kind == TileKind.FLOOR) {
                floors++;
            }
            if (tile.sprite == null || tile.sprite.isBlank()) {
                report.error("tile missing sprite at " + tile.x + "," + tile.y);
                break;
            }
        }
        if (floors < plan.width * plan.height) {
            report.error("incomplete floor coverage");
        }
        return report;
    }

    private static boolean spawnSafe(FloorPlan plan) {
        TransitionMark entrance = plan.entrance();
        if (entrance == null) {
            return false;
        }
        RoomNode room = plan.roomAt(entrance.x, entrance.y);
        return room != null && !room.locked && room.contains(entrance.x, entrance.y);
    }

    private static boolean reachable(FloorPlan plan, ValidationReport report) {
        Map<Integer, Set<Integer>> graph = adjacency(plan);
        RoomNode start = plan.roomById(plan.entranceRoomId);
        if (start == null) {
            start = plan.rooms.get(0);
        }
        Set<Integer> seen = new HashSet<>();
        ArrayDeque<Integer> queue = new ArrayDeque<>();
        queue.add(start.id);
        seen.add(start.id);
        while (!queue.isEmpty()) {
            int id = queue.removeFirst();
            for (Integer next : graph.getOrDefault(id, Set.of())) {
                if (seen.add(next)) {
                    queue.add(next);
                }
            }
        }
        for (RoomNode room : plan.rooms) {
            if ((room.mandatory || room.objective) && !seen.contains(room.id)) {
                report.error("mandatory room " + room.id + " (" + room.role + ") is disconnected");
                return false;
            }
        }
        return seen.size() == plan.rooms.size() || disconnectedOnlyOptional(plan, seen, report);
    }

    private static boolean disconnectedOnlyOptional(FloorPlan plan, Set<Integer> seen, ValidationReport report) {
        for (RoomNode room : plan.rooms) {
            if (!seen.contains(room.id)) {
                if (room.mandatory || room.objective) {
                    return false;
                }
                report.warn("optional room " + room.id + " disconnected");
            }
        }
        return true;
    }

    static Map<Integer, Set<Integer>> adjacency(FloorPlan plan) {
        Map<Integer, Set<Integer>> graph = new HashMap<>();
        for (RoomNode room : plan.rooms) {
            graph.put(room.id, new HashSet<>());
        }
        for (Cut cut : plan.cuts) {
            RoomNode a;
            RoomNode b;
            if (cut.westAxis()) {
                a = plan.roomAt(cut.at - 1, cut.doorAt);
                b = plan.roomAt(cut.at, cut.doorAt);
            } else {
                a = plan.roomAt(cut.doorAt, cut.at - 1);
                b = plan.roomAt(cut.doorAt, cut.at);
            }
            if (a != null && b != null && a.id != b.id) {
                graph.get(a.id).add(b.id);
                graph.get(b.id).add(a.id);
            }
        }
        return graph;
    }
}
