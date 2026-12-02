package com.fadedmods.fadeddepths;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.HexFormat;
import java.util.List;

/** Canonical identity, versions, and shared constants for Faded Depths. */
public final class FadedDepths {
    public static final String MOD_ID = "FadedDepths";
    public static final String DISPLAY_NAME = "Faded Depths";
    public static final String PLUGIN_ID = "faded.fadeddepths";
    public static final String VERSION = "1.1.3";
    public static final int API_VERSION = 1;
    public static final int GENERATOR_VERSION = 3;
    public static final int SCHEMA_VERSION = 3;
    public static final String CAPABILITIES =
            "plan,validate,registry,commit,transition,station,migrate,admin,"
                    + "entrances,rewards,ecology,deathsave,expedition,survey,utilities,mining,air";
    public static final List<String> SUPPORTED_BUILDS = List.of("42.20.4", "42.21.0", "42.22.0", "42.22.2", "42.23.0");

    public static final String REGISTRY_FILE = "faded_depths.bin";
    public static final int MAGIC = 0x46444550; // FDEP
    public static final String MODDATA_KEY = "FadedDepths";
    public static final String COMMAND_MODULE = "FadedDepths";
    public static final String LUA_NAMESPACE = "FadedDepths";
    public static final String BRIDGE_PATH = "fadeddepths/javabridge.lua";

    public static final int CELL_SIZE_TILES = 256;
    public static final int CHUNK_SIZE_TILES = 8;
    /** East/south of Knox Reborn (0-121), RVs Reborn interiors (87-121), and ITR vessels (150-153). */
    public static final int INSTANCE_CELL_ORIGIN_X = 200;
    public static final int INSTANCE_CELL_ORIGIN_Y = 200;
    public static final int INSTANCE_CELL_STRIDE = 2;
    public static final int DEFAULT_FLOOR_WIDTH = 48;
    public static final int DEFAULT_FLOOR_HEIGHT = 48;
    public static final int MIN_ROOM = 4;
    public static final int MAX_FLOOR_SPAN = 80;
    public static final int STATION_WIDTH = 72;
    public static final int STATION_HEIGHT = 48;
    public static final int LOUISVILLE_STATION_X = 12811;
    public static final int LOUISVILLE_STATION_Y = 2472;
    public static final int UNDERGROUND_Z = -1;

    public static final int DEFAULT_ACTIVE_FLOORS = 3;
    public static final int DEFAULT_ZOMBIE_BUDGET = 32;
    public static final int DEFAULT_LOOT_BUDGET = 24;
    public static final int DEFAULT_PACKET_BUDGET = 16;
    public static final int DEFAULT_OPS_PER_TICK = 32;
    public static final int DEFAULT_TRANSITION_TIMEOUT_SEC = 45;
    public static final int DEFAULT_MAX_DEPTH = 64;
    public static final int DEFAULT_ANIMAL_BUDGET = 4;
    /** Sentinel depth delta: risky teleport to a random hidden surface exit. */
    public static final int HIDDEN_SURFACE_DELTA = -100;

    private FadedDepths() {}

    public static String sha256Hex(byte[] data) {
        try {
            byte[] digest = MessageDigest.getInstance("SHA-256").digest(data);
            return HexFormat.of().formatHex(digest);
        } catch (Exception failure) {
            throw new IllegalStateException("SHA-256 unavailable", failure);
        }
    }

    public static String sha256Hex(String text) {
        return sha256Hex(text.getBytes(StandardCharsets.UTF_8));
    }

    public static long hashCodeSafe(String text) {
        long hash = 1125899906842597L;
        if (text != null) {
            for (int i = 0; i < text.length(); i++) {
                hash = 31L * hash + text.charAt(i);
            }
        }
        return hash == 0L ? 1L : hash;
    }
}
