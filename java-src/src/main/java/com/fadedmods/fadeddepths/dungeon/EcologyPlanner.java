package com.fadedmods.fadeddepths.dungeon;

import com.fadedmods.fadeddepths.plan.FloorKind;
import com.fadedmods.fadeddepths.plan.FloorPlan;
import com.fadedmods.fadeddepths.plan.RoomNode;
import com.fadedmods.fadeddepths.plan.TileKind;
import com.fadedmods.fadeddepths.plan.TileOp;
import com.fadedmods.fadeddepths.plan.TransitionMark;
import com.fadedmods.fadeddepths.plan.ZoneMark;
import com.fadedmods.fadeddepths.rng.DepthsRng;

import java.util.List;

/**
 * Stamps plant objects and animal zones onto an already-baked floor.
 * Sparse on purpose: animals extend IsoPlayer in B42, so a floor never
 * requests more than a handful.
 */
public final class EcologyPlanner {
    private static final List<String> PLANTS = List.of(
            "vegetation_foliage_01_4",
            "vegetation_foliage_01_16",
            "vegetation_foliage_01_32",
            "vegetation_foliage_01_48",
            "vegetation_ornamental_01_16",
            "vegetation_ornamental_01_17",
            "vegetation_foliage_01_8",
            "vegetation_foliage_01_24"
    );
    private static final List<String> POTTED = List.of(
            "location_shop_greenes_01_24",
            "location_shop_greenes_01_25",
            "furniture_01_56",
            "furniture_01_57"
    );

    private EcologyPlanner() {}

    public static void stamp(FloorPlan plan, DepthsRng rng, FloorTheme theme, boolean enabled) {
        if (plan == null || rng == null || theme == null || !enabled) {
            return;
        }
        boolean station = plan.kind == FloorKind.STATION;
        int plantBudget = station ? 6 : Math.min(28, 4 + theme.plantWeight * 3 + Math.max(0, plan.depth));
        int animalBudget = station ? 0 : Math.min(4, Math.max(0, theme.animalWeight));
        if (FloorCatalog.isRest(plan.depth)) {
            plantBudget += 6;
            animalBudget = Math.max(animalBudget, 2);
        }
        if (FloorCatalog.isDanger(plan.depth)) {
            plantBudget = Math.max(2, plantBudget / 3);
            animalBudget = Math.min(1, animalBudget);
        }

        int plants = 0;
        for (RoomNode room : plan.rooms) {
            if (plants >= plantBudget) {
                break;
            }
            boolean ecologyRoom = isEcologyRoom(room, theme);
            int want = ecologyRoom ? Math.max(1, room.area() / 14) : Math.max(0, room.area() / 36);
            if (station) {
                want = Math.min(2, want);
            }
            List<String> sprites = station || "office".equals(room.role) || "foyer".equals(room.role)
                    ? POTTED : PLANTS;
            for (int i = 0; i < want && plants < plantBudget; i++) {
                int x = rng.nextInt(room.x0, room.x1);
                int y = rng.nextInt(room.y0, room.y1);
                if (blocked(plan, x, y)) {
                    continue;
                }
                String sprite = rng.pick(sprites);
                plan.tiles.add(new TileOp(x, y, plan.originZ, TileKind.VEGETATION, sprite)
                        .role("plant").name("FadedDepthsPlant"));
                plants++;
            }
            if (ecologyRoom) {
                plan.lootZones.add(new ZoneMark("plant-" + room.id, "plant",
                        room.x0, room.y0, room.x1, room.y1, room.id, want));
            }
        }

        if (animalBudget > 0 && !theme.animals.isEmpty()) {
            int remaining = animalBudget;
            for (RoomNode room : plan.rooms) {
                if (remaining <= 0) {
                    break;
                }
                if ("corridor".equals(room.role) || "foyer".equals(room.role) || room.locked) {
                    continue;
                }
                if (!isEcologyRoom(room, theme) && rng.percent(55)) {
                    continue;
                }
                int count = Math.min(remaining, 1 + (room.area() >= 16 ? 1 : 0));
                String species = rng.pick(theme.animals);
                plan.encounterZones.add(new ZoneMark("animal-" + room.id + "-" + species, "animal",
                        room.x0, room.y0, room.x1, room.y1, room.id, count));
                remaining -= count;
            }
        }
    }

    private static boolean isEcologyRoom(RoomNode room, FloorTheme theme) {
        if (room == null) {
            return false;
        }
        String role = room.role == null ? "" : room.role;
        return role.equals(theme.primaryRole)
                || role.equals(theme.secondaryRole)
                || "garden".equals(role)
                || "grove".equals(role)
                || "greenhouse".equals(role)
                || "nest".equals(role)
                || "shrine".equals(role);
    }

    private static boolean blocked(FloorPlan plan, int x, int y) {
        for (TransitionMark mark : plan.transitions) {
            if (mark.x == x && mark.y == y) {
                return true;
            }
        }
        for (TileOp tile : plan.tiles) {
            if (tile.x != x || tile.y != y) {
                continue;
            }
            if (tile.kind == TileKind.STAIR || tile.kind == TileKind.DOOR_W || tile.kind == TileKind.DOOR_N
                    || tile.kind == TileKind.CONTAINER || tile.kind == TileKind.VEGETATION) {
                return true;
            }
        }
        return false;
    }
}
