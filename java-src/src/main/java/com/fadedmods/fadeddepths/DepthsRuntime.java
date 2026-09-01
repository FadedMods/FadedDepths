package com.fadedmods.fadeddepths;

import com.fadedmods.fadeddepths.diag.Diagnostics;
import com.fadedmods.fadeddepths.dungeon.EncounterDirector;
import com.fadedmods.fadeddepths.dungeon.TransitionSession;
import com.fadedmods.fadeddepths.dungeon.TransitionState;
import com.fadedmods.fadeddepths.modules.ModuleLibrary;
import com.fadedmods.fadeddepths.net.Digest;
import com.fadedmods.fadeddepths.net.PacketBudget;
import com.fadedmods.fadeddepths.persist.AtomicRegistryStore;
import com.fadedmods.fadeddepths.persist.DepthsRegistry;
import com.fadedmods.fadeddepths.persist.FloorRecord;
import com.fadedmods.fadeddepths.persist.FloorState;
import com.fadedmods.fadeddepths.persist.PartyRecord;
import com.fadedmods.fadeddepths.place.MigrationPlanner;
import com.fadedmods.fadeddepths.place.PlacementMode;
import com.fadedmods.fadeddepths.place.WorldProbe;
import com.fadedmods.fadeddepths.plan.FloorGenerator;
import com.fadedmods.fadeddepths.plan.FloorKind;
import com.fadedmods.fadeddepths.plan.FloorPlan;
import com.fadedmods.fadeddepths.plan.TransitionMark;
import com.fadedmods.fadeddepths.rng.DepthsRng;
import com.fadedmods.fadeddepths.sandbox.SandboxSnapshot;
import com.fadedmods.fadeddepths.world.InstanceAllocator;
import com.fadedmods.fadeddepths.world.SquareBudgetQueue;

import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.ThreadFactory;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * Server-authoritative engine. Planning may run off-thread. World mutation is
 * queued for the main thread and is never performed here.
 */
public final class DepthsRuntime {
    public final ModuleLibrary modules = new ModuleLibrary();
    public final FloorGenerator generator = new FloorGenerator(modules);
    public final SandboxSnapshot sandbox = new SandboxSnapshot();
    public final Diagnostics diagnostics = new Diagnostics();
    public final PacketBudget packets = new PacketBudget();
    public final SquareBudgetQueue queue = new SquareBudgetQueue();
    public final EncounterDirector encounters;
    public final Map<String, TransitionSession> transitions = new ConcurrentHashMap<>();
    public final Map<String, Future<FloorPlan>> planning = new ConcurrentHashMap<>();
    private final ExecutorService planner;
    private final AtomicInteger planSerial = new AtomicInteger();
    public DepthsRegistry registry = new DepthsRegistry();
    public AtomicRegistryStore store;
    public WorldProbe worldProbe;
    public boolean bound;
    public boolean authority = true;
    public String lastMismatch = "";

    public DepthsRuntime() {
        this.encounters = new EncounterDirector(sandbox.zombieBudget);
        this.planner = Executors.newSingleThreadExecutor(threadFactory());
        this.registry.moduleSetDigest = modules.digest();
    }

    public void setStore(Path file) {
        this.store = new AtomicRegistryStore(file);
    }

    public synchronized void loadOrCreate(String worldId, long fallbackSeed, boolean existingSave, WorldProbe probe) {
        this.worldProbe = probe;
        if (store != null && store.exists()) {
            registry = store.load();
            if (!registry.moduleSetDigest.isBlank() && !registry.moduleSetDigest.equals(modules.digest())) {
                diagnostics.lastError = "module digest changed; committed floors will not regenerate";
            }
            return;
        }
        registry = new DepthsRegistry();
        registry.worldId = worldId == null || worldId.isBlank() ? "world" : worldId;
        registry.worldSeed = resolveSeed(fallbackSeed);
        registry.moduleSetDigest = modules.digest();
        registry.placementMode = existingSave ? PlacementMode.SAFE_INSTANCE : sandbox.placementMode;
        if (existingSave && sandbox.placementMode == PlacementMode.NEW_WORLD_NATIVE) {
            registry.placementMode = PlacementMode.SAFE_INSTANCE;
        }
        registry.surfaceEntranceX = sandbox.entranceX;
        registry.surfaceEntranceY = sandbox.entranceY;
        registry.surfaceEntranceZ = sandbox.entranceZ;
        registry.recoveryX = sandbox.entranceX;
        registry.recoveryY = sandbox.entranceY;
        registry.recoveryZ = sandbox.entranceZ;
        registry.dungeonEnabled = sandbox.dungeonEnabled;
        registry.stationEnabled = sandbox.stationEnabled;
        MigrationPlanner.Plan plan = MigrationPlanner.build(registry, probe, existingSave);
        MigrationPlanner.record(registry, plan);
        registry.restartRequired = plan.restartRequired;
        if (!plan.ok) {
            persist();
            throw new IllegalStateException(plan.summary);
        }
        persist();
    }

    public synchronized void markRestartComplete() {
        registry.restartRequired = false;
        registry.firstBootComplete = true;
        persist();
    }

    public long resolveSeed(long fallbackSeed) {
        return switch (sandbox.seedPolicy) {
            case FIXED -> sandbox.fixedSeed == 0L ? 1L : sandbox.fixedSeed;
            case WORLD -> fallbackSeed == 0L ? DepthsRng.hash(registry.worldId, "FadedDepths") : fallbackSeed;
            case AUTO -> fallbackSeed == 0L ? DepthsRng.hash(registry.worldId, System.currentTimeMillis() / 86400000L)
                    : fallbackSeed;
        };
    }

    public synchronized FloorRecord reserveOrGet(String floorId, FloorKind kind, int depth, String parentFloorId) {
        FloorRecord existing = registry.floor(floorId);
        if (existing != null) {
            return existing;
        }
        FloorRecord record = new FloorRecord();
        record.floorId = floorId;
        record.kind = kind;
        record.depth = depth;
        record.parentFloorId = parentFloorId == null ? "" : parentFloorId;
        record.state = FloorState.RESERVED;
        InstanceAllocator.Slot slot = InstanceAllocator.allocate(
                registry, widthFor(kind), heightFor(kind), worldProbe);
        record.cellX = slot.cellX();
        record.cellY = slot.cellY();
        record.originX = slot.originX();
        record.originY = slot.originY();
        record.originZ = slot.originZ();
        record.width = widthFor(kind);
        record.height = heightFor(kind);
        registry.putFloor(record);
        persist();
        return record;
    }

    public FloorRecord generateNow(FloorRecord record) {
        if (record.plan != null || record.geometryFrozen()) {
            return record;
        }
        long start = System.nanoTime();
        FloorGenerator.Request request = new FloorGenerator.Request(
                record.floorId, record.kind, record.depth, registry.worldSeed,
                record.originX, record.originY, record.originZ, record.width, record.height,
                record.cellX, record.cellY, record.parentFloorId, 0);
        FloorPlan plan = generator.generateValidated(request);
        record.attachPlan(plan);
        diagnostics.lastPlanNanos = System.nanoTime() - start;
        persist();
        return record;
    }

    public Future<FloorPlan> generateAsync(FloorRecord record) {
        return planning.computeIfAbsent(record.floorId, id -> planner.submit(() -> {
            FloorGenerator.Request request = new FloorGenerator.Request(
                    record.floorId, record.kind, record.depth, registry.worldSeed,
                    record.originX, record.originY, record.originZ, record.width, record.height,
                    record.cellX, record.cellY, record.parentFloorId, 0);
            FloorPlan plan = generator.generateValidated(request);
            synchronized (this) {
                if (record.plan == null && !record.geometryFrozen()) {
                    record.attachPlan(plan);
                    persist();
                }
            }
            return plan;
        }));
    }

    public synchronized TransitionSession beginTransition(String username, String fromFloorId, int depthDelta) {
        if (!sandbox.enabled || registry.entrancesDisabled) {
            throw new IllegalStateException("Faded Depths is disabled");
        }
        if (!registry.failClosedReason.isBlank()) {
            throw new IllegalStateException(registry.failClosedReason);
        }
        if (registry.restartRequired) {
            throw new IllegalStateException("Faded Depths requires a full restart before travel");
        }
        FloorRecord from = fromFloorId == null || fromFloorId.isBlank() ? null : registry.floor(fromFloorId);
        int nextDepth = from == null ? 1 : from.depth + depthDelta;
        if (nextDepth < 0) {
            return surfaceHandoff(username, from);
        }
        if (registry.activeFloorCount() >= sandbox.maxActiveFloors && from != null) {
            for (FloorRecord record : registry.floors.values()) {
                if (record.occupancy == 0 && record.state == FloorState.ACTIVE) {
                    encounters.suspend(record);
                }
            }
        }
        String toId = nextDepth == 0 ? "station" : "dungeon-" + nextDepth;
        FloorKind kind = nextDepth == 0 ? FloorKind.STATION : FloorKind.DUNGEON;
        if (kind == FloorKind.DUNGEON && !registry.dungeonEnabled) {
            throw new IllegalStateException("dungeon disabled");
        }
        if (kind == FloorKind.STATION && !registry.stationEnabled) {
            throw new IllegalStateException("station disabled");
        }
        FloorRecord to = reserveOrGet(toId, kind, nextDepth, from == null ? "" : from.floorId);
        if (from != null) {
            from.childFloorId = to.floorId;
            to.parentFloorId = from.floorId;
        }
        if (!to.geometryFrozen()) {
            generateNow(to);
        }
        TransitionSession session = new TransitionSession();
        session.sessionId = UUID.randomUUID().toString();
        session.partyId = "party-" + username;
        session.fromFloorId = from == null ? "" : from.floorId;
        session.toFloorId = to.floorId;
        session.digest = Digest.floor(to);
        session.state = TransitionState.COMMITTING;
        session.members.add(username);
        session.deadlineMs = System.currentTimeMillis() + sandbox.transitionTimeoutSec * 1000L;
        session.destinationValidated = to.plan != null;
        transitions.put(session.sessionId, session);
        PartyRecord party = registry.parties.computeIfAbsent(session.partyId, id -> {
            PartyRecord created = new PartyRecord();
            created.partyId = id;
            return created;
        });
        party.floorId = to.floorId;
        party.digest = session.digest;
        party.transitionState = session.state.name();
        party.transitionDeadline = session.deadlineMs;
        if (!party.members.contains(username)) {
            party.members.add(username);
        }
        persist();
        return session;
    }

    public synchronized TransitionSession beginSurfaceEntrance(String username) {
        if (registry.stationEnabled) {
            return beginTransition(username, "", 0);
        }
        return beginTransition(username, "", 1);
    }

    public synchronized String clientReady(String sessionId, String username, String clientDigest) {
        TransitionSession session = transitions.get(sessionId);
        if (session == null) {
            throw new IllegalStateException("unknown transition");
        }
        if (!Digest.matches(session.digest, clientDigest)) {
            lastMismatch = "digest mismatch for " + username;
            session.state = TransitionState.FAILED;
            session.error = lastMismatch;
            persist();
            throw new IllegalStateException(lastMismatch);
        }
        session.ready.add(username);
        session.state = TransitionState.AWAITING_CLIENTS;
        return session.state.name();
    }

    public synchronized boolean canTransfer(TransitionSession session) {
        if (session == null || !session.destinationValidated || !session.destinationCommitted) {
            return false;
        }
        if (session.state == TransitionState.FAILED) {
            return false;
        }
        if (session.allReady()) {
            return true;
        }
        return System.currentTimeMillis() >= session.deadlineMs && session.destinationCommitted;
    }

    public synchronized void markCommitted(String floorId) {
        FloorRecord record = registry.floor(floorId);
        if (record != null && record.plan != null) {
            if (record.state != FloorState.COMMITTED && record.state != FloorState.ACTIVE
                    && record.state != FloorState.INACTIVE) {
                record.state = FloorState.COMMITTED;
                record.committedAt = System.currentTimeMillis();
            }
        }
        for (TransitionSession session : transitions.values()) {
            if (floorId.equals(session.toFloorId)) {
                session.destinationCommitted = true;
                session.destinationValidated = true;
                if (session.state == TransitionState.COMMITTING) {
                    session.state = TransitionState.AWAITING_CLIENTS;
                }
            }
        }
        persist();
    }

    public synchronized Map<String, Object> transferIfReady(TransitionSession session) {
        if (!canTransfer(session)) {
            return Map.of("ok", false, "reason", "destination not ready");
        }
        FloorRecord to = registry.requireFloor(session.toFloorId);
        TransitionMark spawn = to.plan == null ? null : to.plan.entrance();
        if (spawn == null) {
            session.state = TransitionState.FAILED;
            session.error = "missing spawn";
            persist();
            return Map.of("ok", false, "reason", session.error);
        }
        session.state = TransitionState.TRANSFERRING;
        to.occupancy = session.members.size();
        encounters.activate(to);
        session.state = TransitionState.ACTIVATING;
        for (String member : session.members) {
            registry.playerCheckpoints.put(member, to.floorId);
            PartyRecord party = registry.partyForPlayer(member);
            if (party != null) {
                party.checkpointFloorId = to.floorId;
                party.checkpointX = spawn.x;
                party.checkpointY = spawn.y;
                party.checkpointZ = spawn.z;
                party.floorId = to.floorId;
                party.transitionState = TransitionState.ACTIVE.name();
            }
        }
        session.state = TransitionState.ACTIVE;
        persist();
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("ok", true);
        result.put("x", spawn.x);
        result.put("y", spawn.y);
        result.put("z", spawn.z);
        result.put("floorId", to.floorId);
        result.put("digest", session.digest);
        return result;
    }

    public synchronized Map<String, Object> recoverPlayer(String username) {
        String floorId = registry.playerCheckpoints.get(username);
        FloorRecord record = floorId == null ? null : registry.floor(floorId);
        if (record != null && record.plan != null && record.geometryFrozen()) {
            TransitionMark spawn = record.plan.entrance();
            if (spawn != null) {
                Map<String, Object> result = new LinkedHashMap<>();
                result.put("ok", true);
                result.put("x", spawn.x);
                result.put("y", spawn.y);
                result.put("z", spawn.z);
                result.put("floorId", record.floorId);
                return result;
            }
        }
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("ok", true);
        result.put("x", registry.recoveryX);
        result.put("y", registry.recoveryY);
        result.put("z", registry.recoveryZ);
        result.put("floorId", "");
        return result;
    }

    public synchronized List<Map<String, Object>> evacuateAll() {
        List<Map<String, Object>> moved = new ArrayList<>();
        for (String player : new ArrayList<>(registry.playerCheckpoints.keySet())) {
            Map<String, Object> where = new LinkedHashMap<>();
            where.put("player", player);
            where.put("x", registry.recoveryX);
            where.put("y", registry.recoveryY);
            where.put("z", registry.recoveryZ);
            moved.add(where);
            registry.playerCheckpoints.remove(player);
        }
        registry.entrancesDisabled = true;
        for (FloorRecord record : registry.floors.values()) {
            record.occupancy = 0;
            encounters.suspend(record);
        }
        persist();
        return moved;
    }

    public synchronized void tick() {
        long start = System.nanoTime();
        packets.beginTick();
        diagnostics.queueDepth = queue.depth();
        diagnostics.activeFloors = encounters.activeCount();
        diagnostics.packetsSent = packets.totalSent();
        diagnostics.packetsDropped = packets.totalDropped();
        diagnostics.lastTickNanos = System.nanoTime() - start;
        diagnostics.touchMemory();
    }

    public synchronized void persist() {
        if (store != null) {
            store.save(registry);
        }
    }

    public void shutdown() {
        planner.shutdownNow();
        persist();
    }

    public String overlayPayload(TransitionSession session) {
        if (session == null) {
            return "state=IDLE";
        }
        return "state=" + session.state.name()
                + "|floor=" + session.toFloorId
                + "|digest=" + session.digest
                + "|ready=" + session.ready.size()
                + "|members=" + session.members.size();
    }

    private TransitionSession surfaceHandoff(String username, FloorRecord from) {
        TransitionSession session = new TransitionSession();
        session.sessionId = UUID.randomUUID().toString();
        session.partyId = "party-" + username;
        session.fromFloorId = from == null ? "" : from.floorId;
        session.toFloorId = "";
        session.digest = FadedDepths.sha256Hex("surface|" + registry.worldId);
        session.state = TransitionState.AWAITING_CLIENTS;
        session.members.add(username);
        session.destinationCommitted = true;
        session.destinationValidated = true;
        session.deadlineMs = System.currentTimeMillis() + sandbox.transitionTimeoutSec * 1000L;
        transitions.put(session.sessionId, session);
        return session;
    }

    private static int widthFor(FloorKind kind) {
        return kind == FloorKind.STATION ? FadedDepths.STATION_WIDTH : FadedDepths.DEFAULT_FLOOR_WIDTH;
    }

    private static int heightFor(FloorKind kind) {
        return kind == FloorKind.STATION ? FadedDepths.STATION_HEIGHT : FadedDepths.DEFAULT_FLOOR_HEIGHT;
    }

    private static ThreadFactory threadFactory() {
        return runnable -> {
            Thread thread = new Thread(runnable, "FadedDepths-Planner");
            thread.setDaemon(true);
            return thread;
        };
    }
}
