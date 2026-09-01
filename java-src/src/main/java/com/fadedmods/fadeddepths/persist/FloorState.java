package com.fadedmods.fadeddepths.persist;

public enum FloorState {
    RESERVED,
    PLANNED,
    VALIDATED,
    COMMITTING,
    COMMITTED,
    ACTIVE,
    INACTIVE,
    FAILED;

    public static FloorState from(String raw) {
        if (raw == null) {
            return RESERVED;
        }
        try {
            return FloorState.valueOf(raw.trim().toUpperCase());
        } catch (IllegalArgumentException failure) {
            return RESERVED;
        }
    }

    public boolean geometryFrozen() {
        return this == COMMITTING || this == COMMITTED || this == ACTIVE || this == INACTIVE;
    }
}
