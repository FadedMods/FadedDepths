package com.fadedmods.fadeddepths.place;

import com.fadedmods.fadeddepths.FadedDepths;
import com.fadedmods.fadeddepths.persist.DepthsRegistry;
import com.fadedmods.fadeddepths.persist.MigrationEntry;
import com.fadedmods.fadeddepths.world.InstanceAllocator;

public final class MigrationPlanner {
    public static final class Plan {
        public boolean ok = true;
        public boolean restartRequired = true;
        public String summary = "";
        public PlacementMode mode = PlacementMode.SAFE_INSTANCE;
        public final StringBuilder details = new StringBuilder();

        public void fail(String reason) {
            ok = false;
            details.append("FAIL: ").append(reason).append('\n');
        }

        public void note(String line) {
            details.append(line).append('\n');
        }
    }

    private MigrationPlanner() {}

    public static Plan build(DepthsRegistry registry, WorldProbe probe, boolean existingSave) {
        Plan plan = new Plan();
        plan.mode = registry.placementMode;
        plan.note("worldId=" + registry.worldId);
        plan.note("seed=" + registry.worldSeed);
        plan.note("mode=" + registry.placementMode);
        plan.note("existingSave=" + existingSave);
        if (registry.worldId == null || registry.worldId.isBlank()) {
            plan.fail("world identity missing");
        }
        if (registry.worldSeed == 0L) {
            plan.fail("world seed missing");
        }
        if (existingSave && registry.placementMode == PlacementMode.NEW_WORLD_NATIVE) {
            plan.note("existing save cannot use NEW_WORLD_NATIVE; downgrading to SAFE_INSTANCE");
            plan.mode = PlacementMode.SAFE_INSTANCE;
        }
        if (plan.mode == PlacementMode.NATIVE_IN_PLACE) {
            WorldProbe.Report audit = NativeInPlaceAuditor.auditDefaultStation(probe);
            if (!audit.safe()) {
                plan.fail("NATIVE_IN_PLACE rejected: " + audit.summary());
                plan.note("refusing partial apply");
            } else {
                plan.note("native in-place audit passed");
            }
        } else {
            plan.note("SAFE_INSTANCE will not rewrite explored Louisville chunks");
            plan.note("Faded Depths has no map folder and must not be added to Map=");
            plan.note("station and dungeon use reserved cells from "
                    + FadedDepths.INSTANCE_CELL_ORIGIN_X + "," + FadedDepths.INSTANCE_CELL_ORIGIN_Y);
            plan.note("avoiding KnoxReborn 0-121, RVsReborn interiors, IntoTheRiver 150-153");
            if (InstanceAllocator.conflictsWithMap(FadedDepths.INSTANCE_CELL_ORIGIN_X,
                    FadedDepths.INSTANCE_CELL_ORIGIN_Y, probe)) {
                plan.fail("instance origin overlaps Knox Reborn, RVs Reborn, Into The River, or the meta-grid");
            }
        }
        if (!registry.floors.isEmpty()) {
            plan.note("existing floors=" + registry.floors.size() + " will not be reshuffled");
        }
        if (!plan.ok) {
            plan.summary = plan.details.toString().trim();
            return plan;
        }
        plan.restartRequired = !registry.firstBootComplete;
        plan.summary = plan.restartRequired
                ? "Faded Depths requires a full game/server restart before players enter generated floors."
                : "Faded Depths registry is ready.";
        return plan;
    }

    public static void record(DepthsRegistry registry, Plan plan) {
        registry.migrations.add(new MigrationEntry(System.currentTimeMillis(),
                registry.schemaVersion, registry.schemaVersion, plan.summary, plan.ok));
        if (!plan.ok) {
            registry.failClosed(plan.summary);
        }
    }
}
