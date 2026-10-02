package com.fadedmods.fadeddepths.dungeon;

import com.fadedmods.fadeddepths.FadedDepths;
import com.fadedmods.fadeddepths.plan.FloorKind;

/**
 * Deterministic floor table. Depth maps to a named biome, danger/rest flags,
 * and a size. Geometry is still generated per world seed; this table never
 * reshuffles a floor already stored in faded_depths.bin.
 */
public final class FloorCatalog {
    public static final int DEFAULT_MAX_DEPTH = 64;
    public static final int MIN_MAX_DEPTH = 8;
    public static final int HARD_MAX_DEPTH = 128;
    private static final FloorTheme[] CYCLE = FloorTheme.values();

    private FloorCatalog() {}

    public static FloorTheme themeFor(int depth, FloorKind kind) {
        if (kind == FloorKind.STATION) {
            return FloorTheme.PLATFORM;
        }
        if (depth <= 0) {
            return FloorTheme.SEWER;
        }
        return CYCLE[(depth - 1) % CYCLE.length];
    }

    public static boolean isDanger(int depth) {
        if (depth <= 0) {
            return false;
        }
        FloorTheme theme = themeFor(depth, FloorKind.DUNGEON);
        return depth % 10 == 0 || theme.alwaysDanger;
    }

    public static boolean isRest(int depth) {
        if (depth <= 0 || isDanger(depth)) {
            return false;
        }
        FloorTheme theme = themeFor(depth, FloorKind.DUNGEON);
        return theme.alwaysRest || depth % 7 == 0;
    }

    public static String title(int depth, FloorKind kind) {
        if (kind == FloorKind.STATION || depth <= 0) {
            return "Louisville Underground Station";
        }
        FloorTheme theme = themeFor(depth, kind);
        String flag = isDanger(depth) ? " [DANGER]" : isRest(depth) ? " [SANCTUARY]" : "";
        return "Floor " + depth + " — " + theme.title + flag;
    }

    public static int widthFor(int depth, FloorKind kind) {
        if (kind == FloorKind.STATION) {
            return FadedDepths.STATION_WIDTH;
        }
        if (isRest(depth)) {
            return 36;
        }
        return FadedDepths.DEFAULT_FLOOR_WIDTH;
    }

    public static int heightFor(int depth, FloorKind kind) {
        if (kind == FloorKind.STATION) {
            return FadedDepths.STATION_HEIGHT;
        }
        if (isRest(depth)) {
            return 36;
        }
        return FadedDepths.DEFAULT_FLOOR_HEIGHT;
    }

    public static int clampMaxDepth(int value) {
        if (value < MIN_MAX_DEPTH) {
            return MIN_MAX_DEPTH;
        }
        return Math.min(HARD_MAX_DEPTH, value);
    }

    public static boolean allowsHiddenExit(int depth) {
        if (depth <= 1 || isDanger(depth)) {
            return false;
        }
        return depth % 3 == 0 || isRest(depth);
    }
}
