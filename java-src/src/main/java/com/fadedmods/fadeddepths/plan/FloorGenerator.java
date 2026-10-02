package com.fadedmods.fadeddepths.plan;

import com.fadedmods.fadeddepths.FadedDepths;
import com.fadedmods.fadeddepths.dungeon.EcologyPlanner;
import com.fadedmods.fadeddepths.dungeon.FloorCatalog;
import com.fadedmods.fadeddepths.dungeon.FloorTheme;
import com.fadedmods.fadeddepths.modules.ModuleLibrary;
import com.fadedmods.fadeddepths.modules.ModuleTemplate;
import com.fadedmods.fadeddepths.rng.DepthsRng;
import com.fadedmods.fadeddepths.validate.FloorValidator;
import com.fadedmods.fadeddepths.validate.ValidationReport;

/**
 * Deterministic BSP/graph floor generator. Pure data; never touches live PZ objects.
 */
public final class FloorGenerator {
    private final ModuleLibrary library;

    public FloorGenerator(ModuleLibrary library) {
        this.library = library;
    }

    public FloorPlan generate(Request request) {
        DepthsRng rng = DepthsRng.stream(request.worldSeed, request.floorId, request.kind.name(),
                request.depth, request.attempt);
        FloorPlan plan = new FloorPlan();
        plan.floorId = request.floorId;
        plan.kind = request.kind;
        plan.depth = request.depth;
        plan.seed = rng.state();
        plan.generatorVersion = FadedDepths.GENERATOR_VERSION;
        plan.moduleSetDigest = library.digest();
        plan.originX = request.originX;
        plan.originY = request.originY;
        plan.originZ = request.originZ;
        plan.cellX = request.cellX;
        plan.cellY = request.cellY;
        plan.parentFloorId = request.parentFloorId == null ? "" : request.parentFloorId;
        plan.width = request.width;
        plan.height = request.height;
        FloorTheme theme = FloorCatalog.themeFor(request.depth, request.kind);
        plan.themeId = theme.id;
        plan.danger = FloorCatalog.isDanger(request.depth);
        plan.rest = FloorCatalog.isRest(request.depth);
        SpriteSet set = SpriteSet.byId(theme.spriteSetId);
        if (request.kind == FloorKind.STATION) {
            set = SpriteSet.forKind(FloorKind.STATION);
        }
        plan.wallSetId = set.id;
        plan.floorSetId = set.id;

        int x0 = request.originX;
        int y0 = request.originY;
        int x1 = request.originX + request.width - 1;
        int y1 = request.originY + request.height - 1;
        int maxDepth = request.kind == FloorKind.STATION ? 4 : 5;
        if (request.width * request.height < 200) {
            maxDepth = 3;
        }
        BspPlanner.Result bsp = BspPlanner.partition(x0, y0, x1, y1, FadedDepths.MIN_ROOM, maxDepth, rng);
        plan.rooms.addAll(bsp.rooms());
        plan.cuts.addAll(bsp.cuts());
        RoleAssigner.assign(plan.rooms, rng, request.kind, request.depth);
        stampModules(plan, rng);
        com.fadedmods.fadeddepths.underground.UndergroundPlanner.assignRooms(plan);

        if (!plan.rooms.isEmpty()) {
            plan.entranceRoomId = plan.rooms.get(0).id;
            plan.exitRoomId = plan.rooms.get(plan.rooms.size() - 1).id;
            RoomNode entrance = plan.roomById(plan.entranceRoomId);
            RoomNode exit = plan.roomById(plan.exitRoomId);
            TransitionMark in = new TransitionMark(plan.floorId + "_in", "entrance",
                    entrance.centerX(), entrance.y0, plan.originZ,
                    plan.floorId.contains("/") && plan.parentFloorId.isBlank() ? -request.depth - 1 : -1, Dir.S);
            plan.transitions.add(in);
            if (request.depth < request.maxDepth) {
                TransitionMark out = new TransitionMark(plan.floorId + "_out",
                        request.kind == FloorKind.STATION ? "elevator" : "stairs",
                        exit.centerX(), exit.y1, plan.originZ, 1, Dir.N);
                plan.transitions.add(out);
                plan.objectives.add("reach_exit:" + out.id);
            } else {
                TransitionMark surface = new TransitionMark(plan.floorId + "_surface",
                        "elevator", exit.centerX(), exit.y1, plan.originZ, -request.depth, Dir.N);
                plan.transitions.add(surface);
                plan.objectives.add("reach_surface:" + surface.id);
            }
            if (request.kind == FloorKind.DUNGEON && FloorCatalog.allowsHiddenExit(request.depth)
                    && plan.rooms.size() >= 3) {
                RoomNode secret = plan.rooms.get(Math.min(plan.rooms.size() - 1, 2));
                TransitionMark hidden = new TransitionMark(plan.floorId + "_hidden",
                        "hidden_exit", secret.centerX(), secret.centerY(), plan.originZ,
                        FadedDepths.HIDDEN_SURFACE_DELTA, Dir.E);
                plan.transitions.add(hidden);
            }
            for (RoomNode room : plan.rooms) {
                if (room.objective) {
                    plan.objectives.add("objective:" + room.role + ":" + room.id);
                    room.mandatory = true;
                }
                plan.lootZones.add(new ZoneMark("loot-" + room.id, "loot",
                        room.x0, room.y0, room.x1, room.y1, room.id, 2));
                int encounter = Math.max(1, room.area() / 18);
                if (plan.rest) {
                    encounter = Math.max(0, encounter / 3);
                } else if (plan.danger) {
                    encounter = encounter + 2;
                }
                plan.encounterZones.add(new ZoneMark("enc-" + room.id, "encounter",
                        room.x0, room.y0, room.x1, room.y1, room.id, encounter));
                plan.connectors.add(new Connector("room-" + room.id + "-N", Dir.N, "door",
                        room.centerX(), room.y0, 1, room.id));
            }
        }

        FloorBaker.bake(plan, rng);
        EcologyPlanner.stamp(plan, rng, theme, request.ecology);
        com.fadedmods.fadeddepths.underground.UndergroundPlanner.stamp(plan);
        ValidationReport report = FloorValidator.validate(plan);
        if (!report.ok()) {
            throw new IllegalStateException("Generated floor failed validation: " + report.summary());
        }
        return plan;
    }

    public FloorPlan generateValidated(Request request) {
        IllegalStateException last = null;
        for (int attempt = 0; attempt < 8; attempt++) {
            Request salted = request.withAttempt(attempt);
            try {
                return generate(salted);
            } catch (IllegalStateException failure) {
                last = failure;
            }
        }
        throw last == null ? new IllegalStateException("generator failed") : last;
    }

    private void stampModules(FloorPlan plan, DepthsRng rng) {
        for (RoomNode room : plan.rooms) {
            ModuleTemplate template = library.pick(plan.kind, rng, plan.depth);
            if (template == null) {
                continue;
            }
            room.moduleId = template.id;
            if (template.lockedBranch) {
                room.locked = true;
            }
            if (template.mandatoryObjective) {
                room.objective = true;
                room.mandatory = true;
            }
            if (template.stationTrack && !"platform".equals(room.role) && !"abandoned_train".equals(room.role)) {
                room.role = "platform";
                room.roomDefName = "hall";
            }
        }
    }

    public record Request(
            String floorId,
            FloorKind kind,
            int depth,
            long worldSeed,
            int originX,
            int originY,
            int originZ,
            int width,
            int height,
            int cellX,
            int cellY,
            String parentFloorId,
            int attempt,
            int maxDepth,
            boolean ecology
    ) {
        public Request withAttempt(int value) {
            return new Request(floorId, kind, depth, worldSeed, originX, originY, originZ,
                    width, height, cellX, cellY, parentFloorId, value, maxDepth, ecology);
        }

        public static Request dungeon(String floorId, int depth, long worldSeed, int originX, int originY,
                int cellX, int cellY, String parentFloorId) {
            return new Request(floorId, FloorKind.DUNGEON, depth, worldSeed, originX, originY,
                    FadedDepths.UNDERGROUND_Z, FadedDepths.DEFAULT_FLOOR_WIDTH, FadedDepths.DEFAULT_FLOOR_HEIGHT,
                    cellX, cellY, parentFloorId, 0, FadedDepths.DEFAULT_MAX_DEPTH, true);
        }

        public static Request station(String floorId, long worldSeed, int originX, int originY,
                int cellX, int cellY) {
            return new Request(floorId, FloorKind.STATION, 0, worldSeed, originX, originY,
                    FadedDepths.UNDERGROUND_Z, FadedDepths.STATION_WIDTH, FadedDepths.STATION_HEIGHT,
                    cellX, cellY, "", 0, FadedDepths.DEFAULT_MAX_DEPTH, true);
        }
    }
}
