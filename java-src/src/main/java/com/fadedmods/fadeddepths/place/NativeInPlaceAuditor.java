package com.fadedmods.fadeddepths.place;

import com.fadedmods.fadeddepths.FadedDepths;

public final class NativeInPlaceAuditor {
    private NativeInPlaceAuditor() {}

    public static WorldProbe.Report auditStation(WorldProbe probe, int x, int y, int z, int w, int h) {
        if (probe == null) {
            WorldProbe.Report report = new WorldProbe.Report();
            report.reject("world probe unavailable");
            return report;
        }
        return probe.auditRect(x, y, z, w, h);
    }

    public static WorldProbe.Report auditDefaultStation(WorldProbe probe) {
        return auditStation(probe,
                FadedDepths.LOUISVILLE_STATION_X - FadedDepths.STATION_WIDTH / 2,
                FadedDepths.LOUISVILLE_STATION_Y - FadedDepths.STATION_HEIGHT / 2,
                FadedDepths.UNDERGROUND_Z,
                FadedDepths.STATION_WIDTH,
                FadedDepths.STATION_HEIGHT);
    }
}
