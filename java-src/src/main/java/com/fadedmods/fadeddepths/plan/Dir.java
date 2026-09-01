package com.fadedmods.fadeddepths.plan;

public enum Dir {
    N(0, -1),
    E(1, 0),
    S(0, 1),
    W(-1, 0);

    public final int dx;
    public final int dy;

    Dir(int dx, int dy) {
        this.dx = dx;
        this.dy = dy;
    }

    public Dir opposite() {
        return switch (this) {
            case N -> S;
            case E -> W;
            case S -> N;
            case W -> E;
        };
    }

    public boolean northSouth() {
        return this == N || this == S;
    }

    public static Dir from(String raw) {
        if (raw == null || raw.isBlank()) {
            return N;
        }
        return switch (raw.trim().toUpperCase()) {
            case "E", "EAST" -> E;
            case "S", "SOUTH" -> S;
            case "W", "WEST" -> W;
            default -> N;
        };
    }
}
