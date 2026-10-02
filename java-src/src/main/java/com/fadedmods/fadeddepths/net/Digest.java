package com.fadedmods.fadeddepths.net;

import com.fadedmods.fadeddepths.FadedDepths;
import com.fadedmods.fadeddepths.persist.FloorRecord;

public final class Digest {
    private Digest() {}

    public static String floor(FloorRecord record) {
        if (record == null) {
            return "";
        }
        String plan = record.planDigest == null ? "" : record.planDigest;
        int generator = record.generatorVersion == 0 ? FadedDepths.GENERATOR_VERSION : record.generatorVersion;
        return FadedDepths.sha256Hex(FadedDepths.PLUGIN_ID + "|" + generator
                + "|" + record.floorId + "|" + record.seed + "|" + record.moduleSetDigest + "|" + plan);
    }

    public static boolean matches(String expected, String actual) {
        return expected != null && expected.equals(actual);
    }
}
