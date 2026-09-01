package com.fadedmods.fadeddepths.place;

public enum PlacementMode {
    SAFE_INSTANCE,
    NATIVE_IN_PLACE,
    NEW_WORLD_NATIVE;

    public static PlacementMode from(String raw) {
        if (raw == null || raw.isBlank()) {
            return SAFE_INSTANCE;
        }
        return switch (raw.trim().toUpperCase()) {
            case "NATIVE_IN_PLACE", "NATIVE", "2" -> NATIVE_IN_PLACE;
            case "NEW_WORLD_NATIVE", "NEW_WORLD", "3" -> NEW_WORLD_NATIVE;
            default -> SAFE_INSTANCE;
        };
    }

    public boolean rewritesLouisville() {
        return this == NATIVE_IN_PLACE || this == NEW_WORLD_NATIVE;
    }
}
