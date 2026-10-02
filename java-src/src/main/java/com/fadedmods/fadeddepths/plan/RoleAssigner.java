package com.fadedmods.fadeddepths.plan;

import com.fadedmods.fadeddepths.rng.DepthsRng;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

public final class RoleAssigner {
    public record Role(String id, String label, String loot, String roomDef, int minArea,
            boolean canLock, boolean canObjective) {}

    public static final List<Role> DUNGEON_ROLES = List.of(
            new Role("foyer", "Foyer", "junk", "foyer", 12, false, false),
            new Role("corridor", "Corridor", "junk", "hallway", 8, false, false),
            new Role("barracks", "Barracks", "clothing", "bedroom", 12, false, false),
            new Role("storage", "Storage", "storage", "warehouse", 6, true, false),
            new Role("workshop", "Workshop", "tools", "garagestorage", 9, false, false),
            new Role("medical", "Infirmary", "medical", "medical", 9, false, true),
            new Role("armory", "Armory", "weapons", "gunstore", 6, true, true),
            new Role("utility", "Utility", "tools", "boilerroom", 6, false, false),
            new Role("office", "Office", "office", "office", 6, false, false),
            new Role("objective", "Objective Vault", "military", "security", 8, true, true),
            new Role("boss", "Containment", "military", "prisoncell", 16, true, true),
            new Role("garden", "Underground Garden", "food", "kitchen", 9, false, false),
            new Role("grove", "Root Grove", "food", "hall", 12, false, false),
            new Role("greenhouse", "Glasshouse", "food", "hall", 10, false, false),
            new Role("nest", "Animal Nest", "junk", "warehouse", 8, false, false),
            new Role("shrine", "Quiet Shrine", "medical", "church", 8, false, true)
    );

    public static final List<Role> STATION_ROLES = List.of(
            new Role("concourse", "Concourse", "junk", "lobby", 20, false, false),
            new Role("platform", "Platform", "junk", "hall", 16, false, false),
            new Role("ticket", "Ticket Hall", "office", "office", 10, false, false),
            new Role("maintenance", "Maintenance", "tools", "garagestorage", 8, true, false),
            new Role("utility", "Utility", "tools", "boilerroom", 6, false, false),
            new Role("abandoned_train", "Abandoned Train", "military", "warehouse", 12, true, true),
            new Role("blocked_branch", "Blocked Branch", "junk", "hallway", 6, true, false),
            new Role("service", "Service Room", "storage", "storageunit", 6, false, false),
            new Role("encounter", "Dark Platform", "junk", "hall", 10, false, true)
    );

    private RoleAssigner() {}

    public static void assign(List<RoomNode> rooms, DepthsRng rng, FloorKind kind, int depth) {
        List<Role> catalog = kind == FloorKind.STATION ? STATION_ROLES : DUNGEON_ROLES;
        List<RoomNode> order = new ArrayList<>(rooms);
        order.sort(Comparator
                .comparingInt(RoomNode::area).reversed()
                .thenComparingInt(room -> room.x0)
                .thenComparingInt(room -> room.y0));
        boolean[] used = new boolean[catalog.size()];
        for (int i = 0; i < order.size(); i++) {
            RoomNode room = order.get(i);
            Role chosen = null;
            for (int j = 0; j < catalog.size(); j++) {
                Role role = catalog.get(j);
                if (!used[j] && room.area() >= role.minArea) {
                    chosen = role;
                    used[j] = true;
                    break;
                }
            }
            if (chosen == null) {
                List<Role> fits = new ArrayList<>();
                for (Role role : catalog) {
                    if (room.area() >= role.minArea) {
                        fits.add(role);
                    }
                }
                chosen = rng.pick(fits);
                if (chosen == null) {
                    chosen = catalog.get(catalog.size() - 1);
                }
            }
            room.role = chosen.id;
            room.loot = chosen.loot;
            room.roomDefName = chosen.roomDef;
            room.locked = chosen.canLock && rng.percent(18 + Math.min(40, depth * 4));
            room.objective = chosen.canObjective && (i == 0 || rng.percent(12 + depth));
            room.mandatory = room.objective || "foyer".equals(room.role) || "concourse".equals(room.role)
                    || "objective".equals(room.role);
        }
        if (!order.isEmpty()) {
            RoomNode largest = order.get(0);
            if (kind == FloorKind.STATION) {
                largest.role = "concourse";
                largest.loot = "junk";
                largest.roomDefName = "lobby";
                largest.locked = false;
                largest.mandatory = true;
            } else {
                largest.role = "foyer";
                largest.loot = "junk";
                largest.roomDefName = "foyer";
                largest.locked = false;
                largest.mandatory = true;
            }
        }
        if (kind == FloorKind.DUNGEON && order.size() >= 2) {
            com.fadedmods.fadeddepths.dungeon.FloorTheme theme =
                    com.fadedmods.fadeddepths.dungeon.FloorCatalog.themeFor(depth, kind);
            RoomNode feature = order.get(1);
            feature.role = theme.primaryRole;
            if ("boss".equals(theme.primaryRole) || com.fadedmods.fadeddepths.dungeon.FloorCatalog.isDanger(depth)) {
                feature.loot = "military";
                feature.roomDefName = "prisoncell";
                feature.objective = true;
                feature.mandatory = true;
                feature.role = "boss";
            } else if ("garden".equals(theme.primaryRole) || "grove".equals(theme.primaryRole)
                    || "greenhouse".equals(theme.primaryRole)) {
                feature.loot = "food";
                feature.roomDefName = "hall";
            }
            if (order.size() >= 3) {
                RoomNode second = order.get(2);
                second.role = theme.secondaryRole;
            }
        }
    }
}
