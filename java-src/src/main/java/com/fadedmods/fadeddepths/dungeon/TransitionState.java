package com.fadedmods.fadeddepths.dungeon;

public enum TransitionState {
    IDLE,
    RESERVING,
    GENERATING,
    COMMITTING,
    AWAITING_CLIENTS,
    TRANSFERRING,
    ACTIVATING,
    ACTIVE,
    FAILED;

    public static TransitionState from(String raw) {
        if (raw == null) {
            return IDLE;
        }
        try {
            return TransitionState.valueOf(raw.trim().toUpperCase());
        } catch (IllegalArgumentException failure) {
            return IDLE;
        }
    }
}
