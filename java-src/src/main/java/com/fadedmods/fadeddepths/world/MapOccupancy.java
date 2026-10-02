package com.fadedmods.fadeddepths.world;

import com.fadedmods.fadeddepths.place.WorldProbe;

/**
 * Cells owned by the Faded map stack must never be used as dungeon/station
 * instance slots. Measured from the local Knox Reborn / RVs Reborn /
 * Into The River packages on 2026-08-31:
 * <ul>
 *   <li>Knox Reborn lotheaders: cells 0-121, 0-121</li>
 *   <li>RVs Reborn interiors: cells 87-121, 46-118</li>
 *   <li>Into The River offworld vessel: cells 150-153, 11-12</li>
 * </ul>
 * Runtime {@link WorldProbe#cellHasMapData(int, int)} catches anything else
 * already in the meta-grid.
 */
public final class MapOccupancy {
    public record Band(String owner, int minX, int maxX, int minY, int maxY) {
        public boolean contains(int cellX, int cellY) {
            return cellX >= minX && cellX <= maxX && cellY >= minY && cellY <= maxY;
        }
    }

    public static final Band KNOX_REBORN = new Band("KnoxReborn", 0, 130, 0, 130);
    public static final Band RVS_REBORN = new Band("RVsReborn", 80, 130, 40, 125);
    public static final Band INTO_THE_RIVER = new Band("IntoTheRiver", 145, 160, 8, 20);

    public static final Band[] KNOWN_MAP_BANDS = {
            KNOX_REBORN,
            RVS_REBORN,
            INTO_THE_RIVER
    };

    private MapOccupancy() {}

    public static Band reservedBy(int cellX, int cellY) {
        for (Band band : KNOWN_MAP_BANDS) {
            if (band.contains(cellX, cellY)) {
                return band;
            }
        }
        return null;
    }

    public static boolean isReservedByKnownMaps(int cellX, int cellY) {
        return reservedBy(cellX, cellY) != null;
    }

    public static boolean isOccupied(int cellX, int cellY, WorldProbe probe) {
        if (isReservedByKnownMaps(cellX, cellY)) {
            return true;
        }
        return probe != null && probe.cellHasMapData(cellX, cellY);
    }

    /** B42 NOT_LOADED is a null grid slot, not proof of authored map data. */
    public static boolean presenceOwnsCell(String presence) {
        return !"OUT_OF_BOUNDS".equals(presence) && !"NOT_LOADED".equals(presence);
    }

    public static String describe(int cellX, int cellY) {
        Band band = reservedBy(cellX, cellY);
        if (band != null) {
            return band.owner() + " cells " + band.minX + "-" + band.maxX + "," + band.minY + "-" + band.maxY;
        }
        return "unreserved";
    }
}
