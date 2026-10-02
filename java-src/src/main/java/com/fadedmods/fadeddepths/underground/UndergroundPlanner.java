package com.fadedmods.fadeddepths.underground;

import com.fadedmods.fadeddepths.plan.*;
import com.fadedmods.fadeddepths.rng.DepthsRng;
import java.util.List;

/** Pure-data donor adaptation. Only new plans receive these stamps. */
public final class UndergroundPlanner {
    public enum Type { POWER, VENT, PUMP, CACHE, ORE, FUNGUS }
    public record Node(String id, Type type, int x, int y, int z, int roomId) {}
    private UndergroundPlanner() {}

    public static boolean cave(FloorPlan plan) {
        return List.of("fungal", "collapse", "catacomb", "crypt", "grove").contains(plan.themeId);
    }

    public static void assignRooms(FloorPlan plan) {
        if (plan.generatorVersion < 3) return;
        String[] roles = cave(plan)
                ? new String[]{"ventilation", "mine_workshop", "mineral_gallery", "fungal_nursery", "refuge"}
                : new String[]{"switchboard", "pump_room", "maintenance", "survivor_shelter", "cistern", "clinic"};
        for (int i = 1; i < plan.rooms.size() - 1; i++) {
            RoomNode room = plan.rooms.get(i);
            if (room.objective || "platform".equals(room.role)) continue;
            room.role = roles[(i - 1) % roles.length];
            room.roomDefName = switch (room.role) {
                case "clinic" -> "medical";
                case "survivor_shelter", "refuge" -> "bedroom";
                case "mine_workshop", "maintenance" -> "workshop";
                default -> "storage";
            };
        }
    }

    public static void stamp(FloorPlan plan) {
        if (plan.generatorVersion < 3 || plan.rooms.size() < 2) return;
        boolean cave = cave(plan);
        // True Sewers: shallow canal with regular catwalks, never a water barrier.
        // Every original walkable floor and BSP doorway is retained.
        if (!cave && plan.kind != FloorKind.STATION) {
            for (TileOp tile : plan.tiles) {
                RoomNode room = plan.roomAt(tile.x, tile.y);
                if (tile.kind == TileKind.FLOOR && room != null && room.area() >= 36
                        && tile.y == room.centerY() && tile.x > room.x0 + 1 && tile.x < room.x1 - 1
                        && plan.transitions.stream().noneMatch(t -> Math.abs(t.x - tile.x) + Math.abs(t.y - tile.y) < 3)) {
                    tile.role = (tile.x - room.x0) % 5 == 0 ? "catwalk" : "canal";
                    tile.sprite = "catwalk".equals(tile.role) ? "industry_01_38" : "floors_interior_tilesandwood_01_16";
                }
            }
        }
        DepthsRng rng = DepthsRng.stream(plan.seed, "underground-nodes");
        for (int i = 0; i < plan.rooms.size(); i++) {
            RoomNode room = plan.rooms.get(i);
            Type type = switch (i) {
                case 0 -> Type.POWER;
                case 1 -> Type.VENT;
                case 2 -> Type.PUMP;
                default -> cave ? (i % 3 == 0 ? Type.FUNGUS : Type.ORE) : Type.CACHE;
            };
            int x = Math.min(room.x1 - 1, room.x0 + 1);
            int y = Math.min(room.y1 - 1, room.y0 + 1);
            if (nearTransition(plan, x, y)) {
                x = Math.max(room.x0 + 1, room.x1 - 1);
                y = Math.max(room.y0 + 1, room.y1 - 1);
            }
            String sprite = switch (type) {
                case ORE -> "boulders_" + rng.nextInt(8, 15);
                case FUNGUS -> "vegetation_foliage_01_" + rng.nextInt(0, 3);
                default -> SpriteSet.byId(plan.wallSetId).container;
            };
            plan.tiles.add(new TileOp(x, y, plan.originZ, TileKind.DECOR, sprite)
                    .role("underground:" + type.name() + ":" + room.id)
                    .name("FadedDepths " + type.name()));
        }
    }

    private static boolean nearTransition(FloorPlan plan, int x, int y) {
        return plan.transitions.stream().anyMatch(t -> Math.abs(t.x - x) + Math.abs(t.y - y) < 2);
    }

    /** Nodes are derived from the saved tile list, never from a newer generator. */
    public static List<Node> nodes(FloorPlan plan) {
        if (plan == null) return List.of();
        return plan.tiles.stream().filter(t -> t.role.startsWith("underground:"))
                .map(t -> {
                    String[] parts = t.role.split(":");
                    return new Node(t.role, Type.valueOf(parts[1]), t.x, t.y, t.z, Integer.parseInt(parts[2]));
                }).toList();
    }
}
