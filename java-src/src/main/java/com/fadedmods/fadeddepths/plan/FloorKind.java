package com.fadedmods.fadeddepths.plan;

public enum FloorKind {
    DUNGEON,
    STATION,
    SURFACE_BRIDGE;

    public static FloorKind from(String raw) {
        if (raw == null) {
            return DUNGEON;
        }
        return switch (raw.trim().toUpperCase()) {
            case "STATION" -> STATION;
            case "SURFACE_BRIDGE", "BRIDGE" -> SURFACE_BRIDGE;
            default -> DUNGEON;
        };
    }
}
