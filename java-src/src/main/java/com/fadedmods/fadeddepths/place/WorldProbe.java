package com.fadedmods.fadeddepths.place;

import java.util.ArrayList;
import java.util.List;

/** Read-only world inspection used by dry-run native placement. */
public interface WorldProbe {
    boolean chunkExplored(int chunkX, int chunkY);

    boolean chunkLoaded(int chunkX, int chunkY);

    boolean occupiedByPlayer(int x, int y, int z, int w, int h);

    boolean occupiedByVehicle(int x, int y, int z, int w, int h);

    boolean hasConstruction(int x, int y, int z, int w, int h);

    boolean claimed(int x, int y, int z, int w, int h);

    boolean mapConflict(int cellX, int cellY);

    boolean unsafeWorldState(int x, int y, int z, int w, int h);

    /** True when the meta-grid or a map pack already owns this cell. */
    default boolean cellHasMapData(int cellX, int cellY) {
        return false;
    }

    default Report auditRect(int x, int y, int z, int w, int h) {
        Report report = new Report();
        int x1 = x + w - 1;
        int y1 = y + h - 1;
        int cx0 = Math.floorDiv(x, 8);
        int cy0 = Math.floorDiv(y, 8);
        int cx1 = Math.floorDiv(x1, 8);
        int cy1 = Math.floorDiv(y1, 8);
        for (int cx = cx0; cx <= cx1; cx++) {
            for (int cy = cy0; cy <= cy1; cy++) {
                if (chunkExplored(cx, cy)) {
                    report.reject("chunk " + cx + ":" + cy + " is explored");
                }
                if (chunkLoaded(cx, cy)) {
                    report.reject("chunk " + cx + ":" + cy + " is loaded");
                }
            }
        }
        if (occupiedByPlayer(x, y, z, w, h)) {
            report.reject("players occupy the destination");
        }
        if (occupiedByVehicle(x, y, z, w, h)) {
            report.reject("vehicles occupy the destination");
        }
        if (hasConstruction(x, y, z, w, h)) {
            report.reject("player construction occupies the destination");
        }
        if (claimed(x, y, z, w, h)) {
            report.reject("destination is claimed");
        }
        if (mapConflict(Math.floorDiv(x, com.fadedmods.fadeddepths.FadedDepths.CELL_SIZE_TILES), Math.floorDiv(y, com.fadedmods.fadeddepths.FadedDepths.CELL_SIZE_TILES))) {
            report.reject("destination conflicts with another map");
        }
        if (unsafeWorldState(x, y, z, w, h)) {
            report.reject("unsafe world state at destination");
        }
        return report;
    }

    final class Report {
        public final List<String> reasons = new ArrayList<>();

        public void reject(String reason) {
            reasons.add(reason);
        }

        public boolean safe() {
            return reasons.isEmpty();
        }

        public String summary() {
            return safe() ? "safe" : String.join("; ", reasons);
        }
    }
}
