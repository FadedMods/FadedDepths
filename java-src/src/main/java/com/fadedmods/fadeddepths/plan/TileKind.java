package com.fadedmods.fadeddepths.plan;

public enum TileKind {
    FLOOR,
    WALL_W,
    WALL_N,
    CORNER,
    DOOR_W,
    DOOR_N,
    WINDOW_W,
    WINDOW_N,
    OBJECT,
    CONTAINER,
    STAIR,
    TRACK,
    LIGHT,
    UTILITY,
    UNDERGROUND_FILL,
    VEGETATION,
    DECOR;

    public boolean optional() {
        return this == VEGETATION || this == DECOR || this == OBJECT || this == LIGHT;
    }

    public boolean isWestWallFamily() {
        return this == WALL_W || this == DOOR_W || this == WINDOW_W;
    }

    public boolean isNorthWallFamily() {
        return this == WALL_N || this == DOOR_N || this == WINDOW_N;
    }
}
