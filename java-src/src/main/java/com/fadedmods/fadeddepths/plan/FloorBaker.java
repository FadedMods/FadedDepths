package com.fadedmods.fadeddepths.plan;

import com.fadedmods.fadeddepths.rng.DepthsRng;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;

/** Turns rooms/cuts into a baked tile list. Committed geometry is this list, not a later regenerate. */
public final class FloorBaker {
    private FloorBaker() {}

    public static void bake(FloorPlan plan, DepthsRng rng) {
        plan.tiles.clear();
        SpriteSet set = SpriteSet.byId(plan.wallSetId);
        int z = plan.originZ;
        int x0 = plan.originX;
        int y0 = plan.originY;
        int x1 = plan.originX + plan.width - 1;
        int y1 = plan.originY + plan.height - 1;

        Map<Integer, Set<Integer>> doorsW = new HashMap<>();
        Map<Integer, Set<Integer>> doorsN = new HashMap<>();
        for (Cut cut : plan.cuts) {
            if (cut.westAxis()) {
                doorsW.computeIfAbsent(cut.at, key -> new HashSet<>()).add(cut.doorAt);
            } else {
                doorsN.computeIfAbsent(cut.at, key -> new HashSet<>()).add(cut.doorAt);
            }
        }

        String floorSprite = set.floors.get(rng.nextInt(set.floors.size()));
        for (int x = x0; x <= x1; x++) {
            for (int y = y0; y <= y1; y++) {
                plan.tiles.add(new TileOp(x, y, z, TileKind.UNDERGROUND_FILL, set.underground));
                plan.tiles.add(new TileOp(x, y, z, TileKind.FLOOR, floorSprite));
            }
        }

        enclose(plan, set, x0, y0, x1, y1, z, doorsW.getOrDefault(x0, Set.of()),
                doorsW.getOrDefault(x1 + 1, Set.of()),
                doorsN.getOrDefault(y0, Set.of()),
                doorsN.getOrDefault(y1 + 1, Set.of()), true);

        for (Cut cut : plan.cuts) {
            if (cut.westAxis()) {
                for (int y = cut.from; y <= cut.to; y++) {
                    boolean door = y == cut.doorAt;
                    plan.tiles.add(new TileOp(cut.at, y, z,
                            door ? TileKind.DOOR_W : TileKind.WALL_W,
                            door ? set.doorW : set.wallW).name("Partition"));
                }
            } else {
                for (int x = cut.from; x <= cut.to; x++) {
                    boolean door = x == cut.doorAt;
                    plan.tiles.add(new TileOp(x, cut.at, z,
                            door ? TileKind.DOOR_N : TileKind.WALL_N,
                            door ? set.doorN : set.wallN).name("Partition"));
                }
            }
        }

        for (RoomNode room : plan.rooms) {
            if (room.locked) {
                for (TileOp tile : plan.tiles) {
                    if ((tile.kind == TileKind.DOOR_W || tile.kind == TileKind.DOOR_N)
                            && (room.contains(tile.x, tile.y) || adjacentDoor(room, tile))) {
                        tile.role = "locked";
                    }
                }
            }
            if ("platform".equals(room.role) || "abandoned_train".equals(room.role)) {
                int trackY = room.centerY();
                for (int x = room.x0; x <= room.x1; x++) {
                    plan.tiles.add(new TileOp(x, trackY, z, TileKind.TRACK, set.track).role(room.role));
                }
            }
            if (room.area() >= 9) {
                plan.tiles.add(new TileOp(room.x0, room.y0, z, TileKind.LIGHT, set.light).role(room.role));
            }
            if (!"corridor".equals(room.role) && !"foyer".equals(room.role) && !"concourse".equals(room.role)
                    && !"platform".equals(room.role)) {
                int cx = Math.min(room.x1, room.x0 + 1);
                int cy = Math.min(room.y1, room.y0 + 1);
                plan.tiles.add(new TileOp(cx, cy, z, TileKind.CONTAINER, set.container)
                        .role(room.loot).name(room.role));
            }
        }

        for (TransitionMark mark : plan.transitions) {
            plan.tiles.add(new TileOp(mark.x, mark.y, mark.z, TileKind.STAIR, set.stair)
                    .role(mark.kind).name(mark.id));
        }
    }

    private static boolean adjacentDoor(RoomNode room, TileOp tile) {
        if (tile.kind == TileKind.DOOR_W) {
            return (tile.x == room.x0 || tile.x == room.x1 + 1) && tile.y >= room.y0 && tile.y <= room.y1;
        }
        if (tile.kind == TileKind.DOOR_N) {
            return (tile.y == room.y0 || tile.y == room.y1 + 1) && tile.x >= room.x0 && tile.x <= room.x1;
        }
        return false;
    }

    private static void enclose(FloorPlan plan, SpriteSet set, int x0, int y0, int x1, int y1, int z,
            Set<Integer> openW, Set<Integer> openE, Set<Integer> openN, Set<Integer> openS, boolean windows) {
        for (int y = y0; y <= y1; y++) {
            boolean door = openW.contains(y);
            plan.tiles.add(new TileOp(x0, y, z, door ? TileKind.DOOR_W : TileKind.WALL_W,
                    door ? set.doorW : set.wallW).name("Shell"));
            boolean doorE = openE.contains(y);
            plan.tiles.add(new TileOp(x1 + 1, y, z, doorE ? TileKind.DOOR_W : TileKind.WALL_W,
                    doorE ? set.doorW : set.wallW).name("Shell"));
        }
        for (int x = x0; x <= x1; x++) {
            boolean door = openN.contains(x);
            plan.tiles.add(new TileOp(x, y0, z, door ? TileKind.DOOR_N : TileKind.WALL_N,
                    door ? set.doorN : set.wallN).name("Shell"));
            boolean doorS = openS.contains(x);
            plan.tiles.add(new TileOp(x, y1 + 1, z, doorS ? TileKind.DOOR_N : TileKind.WALL_N,
                    doorS ? set.doorN : set.wallN).name("Shell"));
        }
        plan.tiles.add(new TileOp(x0, y0, z, TileKind.CORNER, set.corner));
        plan.tiles.add(new TileOp(x1 + 1, y0, z, TileKind.CORNER, set.corner));
        plan.tiles.add(new TileOp(x0, y1 + 1, z, TileKind.CORNER, set.corner));
        plan.tiles.add(new TileOp(x1 + 1, y1 + 1, z, TileKind.CORNER, set.corner));
        if (windows) {
            for (int y = y0 + 2; y <= y1 - 2; y += 4) {
                if (!openW.contains(y)) {
                    plan.tiles.add(new TileOp(x0, y, z, TileKind.WINDOW_W, set.windowW));
                }
            }
        }
    }
}
