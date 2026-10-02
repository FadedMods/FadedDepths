package com.fadedmods.fadeddepths.entrance;

/** A surface square that can open a SAFE_INSTANCE descent. Never rewrites the city chunk. */
public final class HiddenEntrance {
    public final String id;
    public final String town;
    public final String kind;
    public final String label;
    public final int x;
    public final int y;
    public final int z;
    public final int radius;
    public final boolean official;

    public HiddenEntrance(String id, String town, String kind, String label,
            int x, int y, int z, int radius, boolean official) {
        this.id = id;
        this.town = town;
        this.kind = kind;
        this.label = label;
        this.x = x;
        this.y = y;
        this.z = z;
        this.radius = radius;
        this.official = official;
    }

    public int distanceChebyshev(int px, int py) {
        return Math.max(Math.abs(px - x), Math.abs(py - y));
    }

    public boolean contains(int px, int py, int pz) {
        if (Math.abs(pz - z) > 1) {
            return false;
        }
        return distanceChebyshev(px, py) <= radius;
    }
}
