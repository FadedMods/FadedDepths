package com.fadedmods.fadeddepths.station;

import com.fadedmods.fadeddepths.DepthsRuntime;
import com.fadedmods.fadeddepths.FadedDepths;
import com.fadedmods.fadeddepths.persist.FloorRecord;
import com.fadedmods.fadeddepths.place.NativeInPlaceAuditor;
import com.fadedmods.fadeddepths.place.PlacementMode;
import com.fadedmods.fadeddepths.place.WorldProbe;
import com.fadedmods.fadeddepths.plan.FloorKind;

public final class LouisvilleStationService {
    private LouisvilleStationService() {}

    public static FloorRecord ensureStation(DepthsRuntime runtime, WorldProbe probe) {
        if (!runtime.sandbox.stationEnabled || !runtime.registry.stationEnabled) {
            throw new IllegalStateException("Louisville station is disabled");
        }
        FloorRecord existing = runtime.registry.floor("station");
        if (existing != null) {
            return existing;
        }
        PlacementMode mode = runtime.registry.placementMode;
        if (mode == PlacementMode.NATIVE_IN_PLACE) {
            WorldProbe.Report audit = NativeInPlaceAuditor.auditDefaultStation(probe);
            if (!audit.safe()) {
                throw new IllegalStateException("NATIVE_IN_PLACE rejected: " + audit.summary());
            }
            FloorRecord record = new FloorRecord();
            record.floorId = "station";
            record.kind = FloorKind.STATION;
            record.originX = FadedDepths.LOUISVILLE_STATION_X - FadedDepths.STATION_WIDTH / 2;
            record.originY = FadedDepths.LOUISVILLE_STATION_Y - FadedDepths.STATION_HEIGHT / 2;
            record.originZ = FadedDepths.UNDERGROUND_Z;
            record.width = FadedDepths.STATION_WIDTH;
            record.height = FadedDepths.STATION_HEIGHT;
            record.cellX = Math.floorDiv(record.originX, FadedDepths.CELL_SIZE_TILES);
            record.cellY = Math.floorDiv(record.originY, FadedDepths.CELL_SIZE_TILES);
            runtime.registry.putFloor(record);
            runtime.registry.nativeStationPlaced = true;
            return runtime.generateNow(record);
        }
        FloorRecord record = runtime.reserveOrGet("station", FloorKind.STATION, 0, "");
        return runtime.generateNow(record);
    }
}
