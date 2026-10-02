package com.fadedmods.fadeddepths.sandbox;

import com.fadedmods.fadeddepths.FadedDepths;
import com.fadedmods.fadeddepths.place.PlacementMode;

public final class SandboxSnapshot {
    public boolean undergroundHazards = true;
    public boolean enabled = true;
    public PlacementMode placementMode = PlacementMode.SAFE_INSTANCE;
    public boolean dungeonEnabled = true;
    public boolean stationEnabled = true;
    public SeedPolicy seedPolicy = SeedPolicy.AUTO;
    public long fixedSeed;
    public int difficulty = 1;
    public int floorScaling = 1;
    public int maxActiveFloors = FadedDepths.DEFAULT_ACTIVE_FLOORS;
    public int zombieBudget = FadedDepths.DEFAULT_ZOMBIE_BUDGET;
    public int lootBudget = FadedDepths.DEFAULT_LOOT_BUDGET;
    public int packetBudget = FadedDepths.DEFAULT_PACKET_BUDGET;
    public int opsPerTick = FadedDepths.DEFAULT_OPS_PER_TICK;
    public int transitionTimeoutSec = FadedDepths.DEFAULT_TRANSITION_TIMEOUT_SEC;
    public boolean allowRegenerate;
    public boolean debug;
    public int entranceX = FadedDepths.LOUISVILLE_STATION_X;
    public int entranceY = FadedDepths.LOUISVILLE_STATION_Y;
    public int entranceZ;
    public int maxDepth = FadedDepths.DEFAULT_MAX_DEPTH;
    public boolean hiddenEntrances = true;
    public boolean dungeonDeathSave = true;
    public boolean ecologyEnabled = true;
    public int animalBudget = FadedDepths.DEFAULT_ANIMAL_BUDGET;
    public boolean repeatableExpeditions = true;

    public enum SeedPolicy {
        AUTO,
        WORLD,
        FIXED;

        public static SeedPolicy from(String raw) {
            if (raw == null) {
                return AUTO;
            }
            return switch (raw.trim().toUpperCase()) {
                case "WORLD", "2" -> WORLD;
                case "FIXED", "3" -> FIXED;
                default -> AUTO;
            };
        }
    }

    public static int clamp(int value, int lo, int hi) {
        return Math.max(lo, Math.min(hi, value));
    }
}
