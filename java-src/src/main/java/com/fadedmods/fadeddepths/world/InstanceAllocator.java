package com.fadedmods.fadeddepths.world;

import com.fadedmods.fadeddepths.FadedDepths;
import com.fadedmods.fadeddepths.persist.DepthsRegistry;
import com.fadedmods.fadeddepths.persist.FloorRecord;

import java.util.HashSet;
import java.util.Set;

/**
 * Engine Z levels are finite. Additional floors are reserved as horizontal
 * instance cells and presented as deeper levels.
 */
public final class InstanceAllocator {
    public record Slot(int index, int cellX, int cellY, int originX, int originY, int originZ) {}

    private InstanceAllocator() {}

    public static Slot allocate(DepthsRegistry registry, int width, int height) {
        return allocate(registry, width, height, null);
    }

    public static Slot allocate(DepthsRegistry registry, int width, int height,
            com.fadedmods.fadeddepths.place.WorldProbe probe) {
        Set<String> used = occupiedCells(registry);
        int index = Math.max(0, registry.nextInstanceIndex);
        for (int attempt = 0; attempt < 4096; attempt++) {
            int cellX = FadedDepths.INSTANCE_CELL_ORIGIN_X + ((index % 32) * FadedDepths.INSTANCE_CELL_STRIDE);
            int cellY = FadedDepths.INSTANCE_CELL_ORIGIN_Y + ((index / 32) * FadedDepths.INSTANCE_CELL_STRIDE);
            String key = cellX + ":" + cellY;
            if (!used.contains(key) && !MapOccupancy.isOccupied(cellX, cellY, probe)) {
                registry.nextInstanceIndex = index + 1;
                int originX = cellX * FadedDepths.CELL_SIZE_TILES + 16;
                int originY = cellY * FadedDepths.CELL_SIZE_TILES + 16;
                return new Slot(index, cellX, cellY, originX, originY, FadedDepths.UNDERGROUND_Z);
            }
            index++;
        }
        throw new IllegalStateException("no free instance cells remain");
    }

    public static boolean conflictsWithMap(int cellX, int cellY) {
        return MapOccupancy.isOccupied(cellX, cellY, null);
    }

    public static boolean conflictsWithMap(int cellX, int cellY, com.fadedmods.fadeddepths.place.WorldProbe probe) {
        return MapOccupancy.isOccupied(cellX, cellY, probe);
    }

    public static Set<String> occupiedCells(DepthsRegistry registry) {
        Set<String> used = new HashSet<>();
        for (FloorRecord record : registry.floors.values()) {
            used.add(record.cellX + ":" + record.cellY);
            // Older plans used 300-tile cell math. Protect their actual, fixed
            // world footprint as well as their original reservation ID.
            int x0 = Math.floorDiv(record.originX, FadedDepths.CELL_SIZE_TILES);
            int y0 = Math.floorDiv(record.originY, FadedDepths.CELL_SIZE_TILES);
            int x1 = Math.floorDiv(record.originX + record.width, FadedDepths.CELL_SIZE_TILES);
            int y1 = Math.floorDiv(record.originY + record.height, FadedDepths.CELL_SIZE_TILES);
            for (int x = x0; x <= x1; x++) for (int y = y0; y <= y1; y++) used.add(x + ":" + y);
        }
        return used;
    }

    public static boolean isInstanceCell(int cellX, int cellY) {
        return cellX >= FadedDepths.INSTANCE_CELL_ORIGIN_X && cellY >= FadedDepths.INSTANCE_CELL_ORIGIN_Y;
    }
}
