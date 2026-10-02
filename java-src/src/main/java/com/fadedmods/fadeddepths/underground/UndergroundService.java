package com.fadedmods.fadeddepths.underground;

import com.fadedmods.fadeddepths.DepthsRuntime;
import com.fadedmods.fadeddepths.persist.FloorRecord;
import com.fadedmods.fadeddepths.plan.RoomNode;
import com.fadedmods.fadeddepths.plan.TransitionMark;
import com.fadedmods.fadeddepths.rng.DepthsRng;
import java.util.*;
import java.util.function.LongSupplier;

/** Server-owned exploration, utilities, bad air and finite resource work. No PZ calls. */
public final class UndergroundService {
    public record Actor(String username, int x, int y, int z, boolean alive, boolean pickaxe) {}
    public record Work(String ticket, String floorId, String nodeId, long readyAt, long expiresAt) {}
    public record Result(boolean ok, String reason, String ticket, int seconds, List<String> items) {
        static Result denied(String reason) { return new Result(false, reason, "", 0, List.of()); }
    }
    public record Air(int level, String band, int flood) {}
    private final DepthsRuntime runtime;
    private final LongSupplier clock;
    private final Map<String, Work> pending = new HashMap<>();
    private final Map<String, Long> lastSurvey = new HashMap<>();
    private final Map<String, Long> lastStart = new HashMap<>();

    public UndergroundService(DepthsRuntime runtime) { this(runtime, () -> System.nanoTime() / 1_000_000); }
    public UndergroundService(DepthsRuntime runtime, LongSupplier clock) { this.runtime = runtime; this.clock = clock; }

    private FloorRecord current(Actor actor) {
        if (!runtime.authority || actor == null || !actor.alive || !runtime.sandbox.enabled
                || runtime.registry.restartRequired || !runtime.registry.failClosedReason.isBlank()) return null;
        FloorRecord floor = runtime.registry.floorAtWorld(actor.x, actor.y);
        return floor != null && floor.geometryFrozen() && floor.state != com.fadedmods.fadeddepths.persist.FloorState.COMMITTING
                && actor.z == floor.originZ ? floor : null;
    }

    public Map<String, Object> survey(Actor actor) {
        FloorRecord floor = current(actor);
        if (floor == null) return Map.of("ok", false, "reason", "outside-depths");
        long now = clock.getAsLong();
        if (now - lastSurvey.getOrDefault(actor.username, Long.MIN_VALUE / 2) < 1500)
            return Map.of("ok", false, "reason", "survey-cooldown");
        lastSurvey.put(actor.username, now);
        Set<String> known = runtime.registry.exploredRooms.computeIfAbsent(actor.username, k -> new LinkedHashSet<>());
        RoomNode room = floor.plan.roomAt(actor.x, actor.y);
        if (room != null && known.add(floor.floorId + ":" + room.id)) runtime.persist();
        StringBuilder rooms = new StringBuilder(), nodes = new StringBuilder(), exits = new StringBuilder();
        int explored = 0;
        for (RoomNode r : floor.plan.rooms) {
            if (!known.contains(floor.floorId + ":" + r.id)) continue;
            explored++;
            rooms.append(r.id).append('|').append(r.x0 - floor.originX).append('|').append(r.y0 - floor.originY)
                    .append('|').append(r.x1 - floor.originX).append('|').append(r.y1 - floor.originY)
                    .append('|').append(r.role).append('\n');
        }
        for (var node : UndergroundPlanner.nodes(floor.plan)) {
            if (!known.contains(floor.floorId + ":" + node.roomId())) continue;
            nodes.append(node.id()).append('|').append(node.type()).append('|').append(node.x() - floor.originX)
                    .append('|').append(node.y() - floor.originY).append('|').append(done(floor, node) ? 1 : 0).append('\n');
        }
        for (TransitionMark exit : floor.plan.transitions) {
            RoomNode r = floor.plan.roomAt(exit.x, exit.y);
            if (r != null && known.contains(floor.floorId + ":" + r.id))
                exits.append(exit.kind).append('|').append(exit.x - floor.originX).append('|')
                        .append(exit.y - floor.originY).append('|').append(exit.targetDepthDelta).append('\n');
        }
        Air air = air(floor, actor.x, actor.y);
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("ok", true);
        result.put("floorId", floor.floorId);
        result.put("title", com.fadedmods.fadeddepths.dungeon.FloorCatalog.title(floor.depth, floor.kind));
        result.put("rooms", rooms.toString()); result.put("nodes", nodes.toString()); result.put("exits", exits.toString());
        result.put("x", actor.x - floor.originX); result.put("y", actor.y - floor.originY);
        result.put("width", floor.width); result.put("height", floor.height);
        result.put("air", air.level); result.put("band", air.band); result.put("flood", air.flood);
        result.put("powered", utility(floor, UndergroundPlanner.Type.POWER));
        result.put("ventilated", utility(floor, UndergroundPlanner.Type.VENT));
        result.put("drained", utility(floor, UndergroundPlanner.Type.PUMP));
        result.put("explored", explored); result.put("totalRooms", floor.plan.rooms.size());
        return result;
    }

    public Result start(Actor actor, String nodeId) {
        FloorRecord floor = current(actor);
        if (floor == null) return Result.denied("outside-depths");
        var node = node(floor, nodeId);
        String rejection = check(actor, floor, node);
        if (!rejection.isBlank()) return Result.denied(rejection);
        long now = clock.getAsLong();
        if (now - lastStart.getOrDefault(actor.username, Long.MIN_VALUE / 2) < 1000)
            return Result.denied("work-cooldown");
        lastStart.put(actor.username, now);
        int seconds = switch (node.type()) { case ORE -> 8; case CACHE, FUNGUS -> 5; default -> 3; };
        String ticket = UUID.randomUUID().toString();
        pending.put(actor.username, new Work(ticket, floor.floorId, node.id(), now + seconds * 1000L, now + 120_000));
        return new Result(true, "started", ticket, seconds, List.of());
    }

    /** Completion rechecks the live position, tools, floor, ticket and elapsed time. */
    public Result complete(Actor actor, String ticket) {
        if (actor == null) return Result.denied("no-player");
        Work work = pending.get(actor.username);
        if (work == null || !work.ticket.equals(ticket)) return Result.denied("invalid-ticket");
        long now = clock.getAsLong();
        if (now < work.readyAt) return Result.denied("work-not-ready");
        pending.remove(actor.username);
        if (now > work.expiresAt) return Result.denied("work-expired");
        FloorRecord floor = current(actor);
        if (floor == null || !floor.floorId.equals(work.floorId)) return Result.denied("floor-changed");
        var node = node(floor, work.nodeId);
        String rejection = check(actor, floor, node);
        if (!rejection.isBlank()) return Result.denied(rejection);
        List<String> items = drops(floor, node);
        if (isUtility(node)) floor.objectivesDone.put(node.id(), true);
        else floor.lootSpawned.put(node.id(), true);
        runtime.persist(); // Claim before delivery: a replay/reconnect cannot duplicate a deposit.
        return new Result(true, "completed", "", 0, items);
    }

    private String check(Actor actor, FloorRecord floor, UndergroundPlanner.Node node) {
        if (node == null) return "unknown-node";
        if (Math.max(Math.abs(actor.x - node.x()), Math.abs(actor.y - node.y())) > 2 || actor.z != node.z()) return "too-far";
        if (done(floor, node)) return "already-completed";
        if (node.type() == UndergroundPlanner.Type.ORE && !actor.pickaxe) return "pickaxe-required";
        if ((node.type() == UndergroundPlanner.Type.PUMP || node.type() == UndergroundPlanner.Type.VENT)
                && !utility(floor, UndergroundPlanner.Type.POWER)) return "restore-power-first";
        return "";
    }

    public static boolean utility(FloorRecord floor, UndergroundPlanner.Type type) {
        return UndergroundPlanner.nodes(floor.plan).stream().anyMatch(n -> n.type() == type && done(floor, n));
    }
    public static boolean done(FloorRecord floor, UndergroundPlanner.Node node) {
        return Boolean.TRUE.equals((isUtility(node) ? floor.objectivesDone : floor.lootSpawned).get(node.id()));
    }
    private static boolean isUtility(UndergroundPlanner.Node n) {
        return n.type() == UndergroundPlanner.Type.POWER || n.type() == UndergroundPlanner.Type.VENT
                || n.type() == UndergroundPlanner.Type.PUMP;
    }
    private static UndergroundPlanner.Node node(FloorRecord floor, String id) {
        return UndergroundPlanner.nodes(floor.plan).stream().filter(n -> n.id().equals(id)).findFirst().orElse(null);
    }
    private static List<String> drops(FloorRecord floor, UndergroundPlanner.Node node) {
        DepthsRng rng = DepthsRng.stream(floor.seed, node.id(), "finite-resources");
        return switch (node.type()) {
            case ORE -> List.of(rng.pick(List.of("Base.IronOre", "Base.CopperOre", "Base.Limestone", "Base.SharpedStone")));
            case FUNGUS -> List.of("Base.MushroomGeneric1");
            case CACHE -> List.of(rng.pick(List.of("Base.Battery", "Base.Bandage", "Base.CannedSoup", "Base.ScrapMetal")));
            default -> List.of();
        };
    }

    /** HydeCo's distance/vent bands combined with Sewars' contaminated wet sectors. */
    public static Air air(FloorRecord floor, int x, int y) {
        if (floor == null || floor.plan == null || floor.generatorVersion < 3) return new Air(100, "FRESH", 0);
        boolean power = utility(floor, UndergroundPlanner.Type.POWER);
        boolean vent = power && utility(floor, UndergroundPlanner.Type.VENT);
        boolean drain = power && utility(floor, UndergroundPlanner.Type.PUMP);
        var entrance = floor.plan.entrance();
        int distance = entrance == null ? 0 : Math.max(Math.abs(x - entrance.x), Math.abs(y - entrance.y));
        int flood = !drain && ("sewer".equals(floor.plan.themeId) || "flooded_market".equals(floor.plan.themeId))
                ? Math.min(85, 35 + floor.depth * 2) : 0;
        int level = vent || floor.plan.rest || distance <= 8 ? 100
                : Math.max(25, 100 - (distance - 8) * 2 - Math.min(25, floor.depth));
        if (flood > 0 && !vent && distance > 12) level = Math.max(20, level - 15);
        return new Air(level, level >= 75 ? "FRESH" : level >= 40 ? "STALE" : "FOUL", flood);
    }

    public void prune() {
        long now = clock.getAsLong();
        pending.entrySet().removeIf(e -> e.getValue().expiresAt < now);
        lastSurvey.entrySet().removeIf(e -> now - e.getValue() > 300_000);
        lastStart.entrySet().removeIf(e -> now - e.getValue() > 300_000);
    }
}
