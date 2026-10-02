package com.fadedmods.fadeddepths.world;

import com.fadedmods.fadeddepths.persist.FloorRecord;
import com.fadedmods.fadeddepths.plan.ZoneMark;

/**
 * Spawns a tiny number of B42 IsoAnimals into ecology zones. Fail-soft: a
 * missing breed or definition must never fail the floor commit.
 */
public final class EcologyPopulator {
    private EcologyPopulator() {}

    public static int populate(FloorRecord record, int animalBudget) {
        if (record == null || record.plan == null || animalBudget <= 0) {
            return 0;
        }
        if (Boolean.TRUE.equals(record.encountersCleared.get("animals"))) {
            return 0;
        }
        int remaining = Math.min(4, animalBudget);
        int spawned = 0;
        try {
            Class<?> worldClass = Class.forName("zombie.iso.IsoWorld");
            Object world = worldClass.getField("instance").get(null);
            if (world == null) {
                return 0;
            }
            Object cell = world.getClass().getMethod("getCell").invoke(world);
            if (cell == null) {
                return 0;
            }
            Class<?> animalClass = Class.forName("zombie.characters.animals.IsoAnimal");
            Class<?> defClass = Class.forName("zombie.characters.animals.AnimalDefinitions");
            for (ZoneMark zone : record.plan.encounterZones) {
                if (remaining <= 0) {
                    break;
                }
                if (!"animal".equals(zone.type)) {
                    continue;
                }
                String species = speciesOf(zone.id);
                if (!hasDefinition(defClass, species)) {
                    continue;
                }
                int want = Math.min(remaining, Math.max(1, zone.budget));
                for (int i = 0; i < want; i++) {
                    int x = zone.x0 + (zone.x1 - zone.x0) / 2;
                    int y = zone.y0 + (zone.y1 - zone.y0) / 2 + i;
                    Object animal = animalClass.getConstructor(
                            Class.forName("zombie.iso.IsoCell"),
                            int.class, int.class, int.class, String.class, String.class)
                            .newInstance(cell, x, y, record.originZ, species, "");
                    if (animal != null) {
                        try {
                            animal.getClass().getField("wild").setBoolean(animal, true);
                        } catch (ReflectiveOperationException ignored) {
                            // optional
                        }
                        animal.getClass().getMethod("addToWorld").invoke(animal);
                        spawned++;
                        remaining--;
                    }
                }
            }
            if (spawned > 0) {
                record.encountersCleared.put("animals", true);
            }
        } catch (Throwable failure) {
            return spawned;
        }
        return spawned;
    }

    private static String speciesOf(String zoneId) {
        if (zoneId == null) {
            return "rat";
        }
        int at = zoneId.lastIndexOf('-');
        if (at < 0 || at == zoneId.length() - 1) {
            return "rat";
        }
        return zoneId.substring(at + 1);
    }

    private static boolean hasDefinition(Class<?> defClass, String species) {
        try {
            Object def = defClass.getMethod("getDef", String.class).invoke(null, species);
            return def != null;
        } catch (Throwable failure) {
            return false;
        }
    }
}
