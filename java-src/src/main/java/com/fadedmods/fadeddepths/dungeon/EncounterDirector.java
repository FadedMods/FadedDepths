package com.fadedmods.fadeddepths.dungeon;

import com.fadedmods.fadeddepths.persist.FloorRecord;
import com.fadedmods.fadeddepths.persist.FloorState;
import com.fadedmods.fadeddepths.plan.ZoneMark;

import java.util.HashMap;
import java.util.Map;

/** Per-floor encounter director. Inactive floors are suspended; no global zombie scans. */
public final class EncounterDirector {
    public static final class FloorRuntime {
        public final String floorId;
        public boolean active;
        public int spawned;
        public int budget;
        public long activatedAt;

        FloorRuntime(String floorId, int budget) {
            this.floorId = floorId;
            this.budget = budget;
        }
    }

    private final Map<String, FloorRuntime> runtimes = new HashMap<>();
    private int zombieBudget;

    public EncounterDirector(int zombieBudget) {
        this.zombieBudget = Math.max(0, zombieBudget);
    }

    public void setZombieBudget(int zombieBudget) {
        this.zombieBudget = Math.max(0, zombieBudget);
    }

    public FloorRuntime activate(FloorRecord record) {
        FloorRuntime runtime = runtimes.computeIfAbsent(record.floorId,
                id -> new FloorRuntime(id, zombieBudget));
        runtime.active = true;
        runtime.activatedAt = System.currentTimeMillis();
        runtime.budget = scaledBudget(record);
        record.state = FloorState.ACTIVE;
        return runtime;
    }

    public void suspend(FloorRecord record) {
        FloorRuntime runtime = runtimes.get(record.floorId);
        if (runtime != null) {
            runtime.active = false;
        }
        if (record.occupancy <= 0) {
            record.state = FloorState.INACTIVE;
        }
    }

    public int plannedSpawns(FloorRecord record) {
        if (record.plan == null) {
            return 0;
        }
        int total = 0;
        for (ZoneMark zone : record.plan.encounterZones) {
            total += Math.max(0, zone.budget);
        }
        return Math.min(total, scaledBudget(record));
    }

    public int scaledBudget(FloorRecord record) {
        int scale = 1 + Math.max(0, record.depth);
        int base = Math.min(zombieBudget, Math.max(4, zombieBudget / 2 + scale * 3));
        if (record.plan != null && record.plan.rest) {
            return Math.max(0, base / 4);
        }
        if (record.plan != null && record.plan.danger) {
            return Math.min(zombieBudget, base + 8);
        }
        return base;
    }

    public int animalBudget(FloorRecord record, int cap) {
        if (record == null || record.plan == null) {
            return 0;
        }
        int total = 0;
        for (ZoneMark zone : record.plan.encounterZones) {
            if ("animal".equals(zone.type)) {
                total += Math.max(0, zone.budget);
            }
        }
        return Math.min(Math.max(0, cap), total);
    }

    public boolean isActive(String floorId) {
        FloorRuntime runtime = runtimes.get(floorId);
        return runtime != null && runtime.active;
    }

    public int activeCount() {
        int count = 0;
        for (FloorRuntime runtime : runtimes.values()) {
            if (runtime.active) {
                count++;
            }
        }
        return count;
    }
}
