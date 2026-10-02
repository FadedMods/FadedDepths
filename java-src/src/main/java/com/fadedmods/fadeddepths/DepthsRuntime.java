package com.fadedmods.fadeddepths;

import com.fadedmods.fadeddepths.diag.Diagnostics;
import com.fadedmods.fadeddepths.dungeon.DeathService;
import com.fadedmods.fadeddepths.dungeon.EncounterDirector;
import com.fadedmods.fadeddepths.dungeon.FloorCatalog;
import com.fadedmods.fadeddepths.dungeon.RewardService;
import com.fadedmods.fadeddepths.dungeon.TransitionSession;
import com.fadedmods.fadeddepths.dungeon.TransitionState;
import com.fadedmods.fadeddepths.entrance.HiddenEntrance;
import com.fadedmods.fadeddepths.entrance.HiddenEntranceCatalog;
import com.fadedmods.fadeddepths.modules.ModuleLibrary;
import com.fadedmods.fadeddepths.net.Digest;
import com.fadedmods.fadeddepths.net.PacketBudget;
import com.fadedmods.fadeddepths.persist.AtomicRegistryStore;
import com.fadedmods.fadeddepths.persist.DepthsRegistry;
import com.fadedmods.fadeddepths.persist.FloorRecord;
import com.fadedmods.fadeddepths.persist.FloorState;
import com.fadedmods.fadeddepths.persist.PartyRecord;
import com.fadedmods.fadeddepths.persist.PlayerProgress;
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
    public final com.fadedmods.fadeddepths.underground.UndergroundService underground =
            new com.fadedmods.fadeddepths.underground.UndergroundService(this);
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
            if (registry.restartRequired && registry.failClosedReason.isBlank()) markRestartComplete();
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
        registry.maxDepth = FloorCatalog.clampMaxDepth(sandbox.maxDepth);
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
        int width = FloorCatalog.widthFor(depth, kind);
        int height = FloorCatalog.heightFor(depth, kind);
        InstanceAllocator.Slot slot = InstanceAllocator.allocate(
                registry, width, height, worldProbe);
        record.cellX = slot.cellX();
        record.cellY = slot.cellY();
        record.originX = slot.originX();
        record.originY = slot.originY();
        record.originZ = slot.originZ();
        record.width = width;
        record.height = height;
        registry.putFloor(record);
        persist();
        return record;
    }

    public FloorRecord generateNow(FloorRecord record) {
        if (record.plan != null || record.geometryFrozen()) {
            return record;
        }
        long start = System.nanoTime();
        FloorGenerator.Request request = requestFor(record, 0);
        FloorPlan plan = generator.generateValidated(request);
        record.attachPlan(plan);
        diagnostics.lastPlanNanos = System.nanoTime() - start;
        persist();
        return record;
    }

    public Future<FloorPlan> generateAsync(FloorRecord record) {
        return planning.computeIfAbsent(record.floorId, id -> planner.submit(() -> {
            FloorGenerator.Request request = requestFor(record, 0);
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
        assertTravelAllowed();
        for (var pending : transitions.values()) {
            if (pending.members.contains(username) && pending.state != TransitionState.ACTIVE
                    && pending.state != TransitionState.FAILED && System.currentTimeMillis() < pending.deadlineMs)
                throw new IllegalStateException("a transition is already in progress");
        }
        FloorRecord from = fromFloorId == null || fromFloorId.isBlank() ? null : registry.floor(fromFloorId);
        if (depthDelta <= FadedDepths.HIDDEN_SURFACE_DELTA) {
            return hiddenSurfaceHandoff(username, from);
        }
        int nextDepth = from == null ? depthDelta : from.depth + depthDelta;
        int maxDepth = FloorCatalog.clampMaxDepth(sandbox.maxDepth);
        if (nextDepth > maxDepth) {
            PlayerProgress progress = progressFor(username);
            if (from != null) {
                RewardService.grant(progress, from, sandbox.difficulty, registry.worldSeed, username);
            }
            return surfaceHandoff(username, from, false);
        }
        if (nextDepth < 0) {
            return surfaceHandoff(username, from, false);
        }
        suspendIdleFloors();
        String branch = from == null ? "" : branchPrefix(from.floorId);
        String toId = branch + (nextDepth == 0 ? "station" : "dungeon-" + nextDepth);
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
        TransitionSession session = openSession(username, from, to);
        if (from != null && depthDelta > 0) {
            session.completedFloorId = from.floorId;
        }
        persist();
        prefetchNext(to);
        return session;
    }

    public synchronized TransitionSession beginSurfaceEntrance(String username) {
        return beginSurfaceEntrance(username, "", Integer.MIN_VALUE, Integer.MIN_VALUE, 0);
    }

    public synchronized TransitionSession beginSurfaceEntrance(String username, String entranceId,
            int playerX, int playerY, int playerZ) {
        assertTravelAllowed();
        HiddenEntrance entrance = resolveEntrance(entranceId, playerX, playerY, playerZ);
        PlayerProgress progress = progressFor(username);
        progress.lastEntranceId = entrance.id;
        progress.lastSurfaceX = entrance.x;
        progress.lastSurfaceY = entrance.y;
        progress.lastSurfaceZ = entrance.z;
        registry.recoveryX = entrance.x;
        registry.recoveryY = entrance.y;
        registry.recoveryZ = entrance.z;
        TransitionSession session;
        if (entrance.id.startsWith("donor_")) {
            if (!registry.dungeonEnabled) throw new IllegalStateException("dungeon disabled");
            boolean caveEntrance = "well".equals(entrance.kind);
            String prefix = (caveEntrance ? "cavern-" : "district-")
                    + entrance.town.toLowerCase(java.util.Locale.ROOT).replaceAll("[^a-z0-9]+", "-") + "/";
            int depth = caveEntrance ? 4 : 1;
            FloorRecord hub = reserveOrGet(prefix + "dungeon-" + depth, FloorKind.DUNGEON, depth, "");
            if (!hub.geometryFrozen()) generateNow(hub);
            session = openSession(username, null, hub);
            prefetchNext(hub);
            persist();
        } else if (registry.stationEnabled) {
            session = beginTransition(username, "", 0);
        } else {
            session = beginTransition(username, "", 1);
        }
        session.entranceId = entrance.id;
        return session;
    }

    public synchronized Map<String, Object> beginExpedition(String username) {
        if (!sandbox.repeatableExpeditions) {
            throw new IllegalStateException("repeatable expeditions are disabled");
        }
        assertTravelAllowed();
        PlayerProgress progress = progressFor(username);
        progress.runId++;
        registry.expeditionCounter = Math.max(registry.expeditionCounter, progress.runId);
        for (FloorRecord record : registry.floors.values()) {
            if (record.occupancy <= 0) {
                record.encountersCleared.clear();
                encounters.suspend(record);
            }
        }
        persist();
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("ok", true);
        result.put("runId", progress.runId);
        return result;
    }

    public synchronized String clientReady(String sessionId, String username, String clientDigest) {
        TransitionSession session = transitions.get(sessionId);
        if (session == null) {
            throw new IllegalStateException("unknown transition");
        }
        if (!session.members.contains(username)) throw new IllegalStateException("not a transition member");
        if (session.state == TransitionState.ACTIVE || session.state == TransitionState.FAILED)
            throw new IllegalStateException("transition already finished");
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
        if (session.state == TransitionState.FAILED || session.state == TransitionState.ACTIVE) {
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
        if (session != null && session.state == TransitionState.FAILED)
            return Map.of("ok", false, "reason", "commit failed: " + session.error);
        if (!canTransfer(session)) {
            return Map.of("ok", false, "reason", "destination not ready");
        }
        if (session.surface || session.toFloorId == null || session.toFloorId.isBlank()) {
            return finishSurfaceTransfer(session);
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
        if (session.fromFloorId != null && !session.fromFloorId.isBlank()) {
            for (String member : session.members) {
                leaveFloor(member, session.fromFloorId);
            }
        }
        to.occupancy = Math.max(0, to.occupancy) + session.members.size();
        encounters.activate(to);
        session.state = TransitionState.ACTIVATING;
        List<String> rewards = new ArrayList<>();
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
            if (session.completedFloorId != null && !session.completedFloorId.isBlank()) {
                FloorRecord completed = registry.floor(session.completedFloorId);
                rewards.addAll(RewardService.grant(progressFor(member), completed, sandbox.difficulty,
                        registry.worldSeed, member));
            }
        }
        session.state = TransitionState.ACTIVE;
        persist();
        prefetchNext(to);
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("ok", true);
        result.put("x", spawn.x);
        result.put("y", spawn.y);
        result.put("z", spawn.z);
        result.put("floorId", to.floorId);
        result.put("digest", session.digest);
        result.put("title", FloorCatalog.title(to.depth, to.kind));
        result.put("danger", FloorCatalog.isDanger(to.depth));
        result.put("rest", FloorCatalog.isRest(to.depth));
        result.put("rewards", String.join(",", rewards));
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
        long now = System.currentTimeMillis();
        transitions.entrySet().removeIf(e -> now > e.getValue().deadlineMs + 300_000);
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
                + "|members=" + session.members.size()
                + "|title=" + session.title
                + "|danger=" + session.danger;
    }

    public PlayerProgress progressFor(String username) {
        return registry.progressFor(username);
    }

    public FloorRecord floorAtWorld(int tileX, int tileY) {
        FloorRecord record = registry.floorAtWorld(tileX, tileY);
        if (record != null) {
            return record;
        }
        return null;
    }

    public Map<String, Object> dungeonStartFor(String username) {
        String checkpoint = registry.playerCheckpoints.get(username);
        String branch = checkpoint == null ? "" : branchPrefix(checkpoint);
        FloorRecord start = branch.isBlank() ? registry.dungeonStart() : registry.floor(branch + "station");
        if (start == null) start = registry.floor(branch + (branch.startsWith("cavern-") ? "dungeon-4" : "dungeon-1"));
        Map<String, Object> dest = DeathService.startSquare(start);
        if (start == null || start.plan == null || start.plan.entrance() == null) {
            dest.put("x", registry.recoveryX);
            dest.put("y", registry.recoveryY);
            dest.put("z", registry.recoveryZ);
            dest.put("floorId", "");
        }
        if (username != null) {
            registry.playerCheckpoints.put(username, String.valueOf(dest.get("floorId")));
        }
        return dest;
    }

    public void leaveFloor(String username, String floorId) {
        FloorRecord record = floorId == null ? null : registry.floor(floorId);
        if (record != null) {
            record.occupancy = Math.max(0, record.occupancy - 1);
            if (record.occupancy <= 0) {
                encounters.suspend(record);
            }
        }
        if (username != null && floorId != null && floorId.equals(registry.playerCheckpoints.get(username))) {
            registry.playerCheckpoints.remove(username);
        }
    }

    public Map<String, Object> nearbyEntrance(int x, int y, int z) {
        Map<String, Object> result = new LinkedHashMap<>();
        HiddenEntrance entrance = HiddenEntranceCatalog.nearest(x, y, z);
        if (entrance == null && Math.abs(x - sandbox.entranceX) <= 6 && Math.abs(y - sandbox.entranceY) <= 6) {
            entrance = HiddenEntranceCatalog.official();
        }
        result.put("ok", entrance != null);
        if (entrance != null) {
            result.put("id", entrance.id);
            result.put("label", entrance.label);
            result.put("kind", entrance.kind);
            result.put("town", entrance.town);
            result.put("x", entrance.x);
            result.put("y", entrance.y);
            result.put("official", entrance.official);
        }
        return result;
    }

    public Map<String, Object> floorInfo(String floorId) {
        Map<String, Object> result = new LinkedHashMap<>();
        FloorRecord record = floorId == null || floorId.isBlank() ? null : registry.floor(floorId);
        if (record == null) {
            result.put("ok", false);
            return result;
        }
        result.put("ok", true);
        result.put("floorId", record.floorId);
        result.put("depth", record.depth);
        result.put("title", FloorCatalog.title(record.depth, record.kind));
        result.put("danger", FloorCatalog.isDanger(record.depth));
        result.put("rest", FloorCatalog.isRest(record.depth));
        result.put("theme", FloorCatalog.themeFor(record.depth, record.kind).id);
        result.put("occupancy", record.occupancy);
        return result;
    }

    private void assertTravelAllowed() {
        if (!sandbox.enabled || registry.entrancesDisabled) {
            throw new IllegalStateException("Faded Depths is disabled");
        }
        if (!registry.failClosedReason.isBlank()) {
            throw new IllegalStateException(registry.failClosedReason);
        }
        if (registry.restartRequired) {
            throw new IllegalStateException("Faded Depths requires a full restart before travel");
        }
    }

    private HiddenEntrance resolveEntrance(String entranceId, int playerX, int playerY, int playerZ) {
        HiddenEntrance requested = entranceId != null && !entranceId.isBlank()
                && HiddenEntranceCatalog.knownId(entranceId)
                ? HiddenEntranceCatalog.byId(entranceId) : null;
        HiddenEntrance nearby = playerX != Integer.MIN_VALUE
                ? HiddenEntranceCatalog.nearest(playerX, playerY, playerZ) : null;
        HiddenEntrance entrance = nearby != null ? nearby : requested;
        if (entrance == null) {
            if (playerX != Integer.MIN_VALUE
                    && Math.abs(playerX - sandbox.entranceX) <= 8
                    && Math.abs(playerY - sandbox.entranceY) <= 8) {
                entrance = HiddenEntranceCatalog.official();
            }
        }
        if (!sandbox.hiddenEntrances && entrance != null && !entrance.official) {
            throw new IllegalStateException("hidden entrances are disabled");
        }
        boolean configured = Math.abs(playerX - sandbox.entranceX) <= 8
                && Math.abs(playerY - sandbox.entranceY) <= 8 && playerZ == sandbox.entranceZ;
        if (playerX != Integer.MIN_VALUE && !configured && (entrance == null || !entrance.contains(playerX, playerY, playerZ))) {
            throw new IllegalStateException("not close enough to a depths entrance");
        }
        return entrance == null ? HiddenEntranceCatalog.official() : entrance;
    }

    private TransitionSession openSession(String username, FloorRecord from, FloorRecord to) {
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
        session.title = FloorCatalog.title(to.depth, to.kind);
        session.danger = FloorCatalog.isDanger(to.depth);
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
        return session;
    }

    private TransitionSession surfaceHandoff(String username, FloorRecord from, boolean hidden) {
        PlayerProgress progress = progressFor(username);
        HiddenEntrance dest = hidden
                ? HiddenEntranceCatalog.pickExit(DepthsRng.stream(registry.worldSeed, "hidden-exit", username,
                from == null ? "" : from.floorId), progress.lastEntranceId)
                : HiddenEntranceCatalog.byId(progress.lastEntranceId);
        if (!hidden && (progress.lastEntranceId == null || progress.lastEntranceId.isBlank())) {
            dest = new HiddenEntrance("recovery", "surface", "elevator", "surface recovery",
                    registry.recoveryX, registry.recoveryY, registry.recoveryZ, 6, true);
        }
        if (from != null) {
            leaveFloor(username, from.floorId);
        }
        TransitionSession session = new TransitionSession();
        session.sessionId = UUID.randomUUID().toString();
        session.partyId = "party-" + username;
        session.fromFloorId = from == null ? "" : from.floorId;
        session.toFloorId = "";
        session.surface = true;
        session.destX = dest.x;
        session.destY = dest.y;
        session.destZ = dest.z;
        session.digest = FadedDepths.sha256Hex("surface|" + registry.worldId + "|" + dest.id);
        session.state = TransitionState.AWAITING_CLIENTS;
        session.members.add(username);
        session.destinationCommitted = true;
        session.destinationValidated = true;
        session.title = hidden ? "Hidden exit — " + dest.label : "Surface — " + dest.label;
        session.deadlineMs = System.currentTimeMillis() + sandbox.transitionTimeoutSec * 1000L;
        session.entranceId = dest.id;
        transitions.put(session.sessionId, session);
        registry.playerCheckpoints.remove(username);
        persist();
        return session;
    }

    private TransitionSession hiddenSurfaceHandoff(String username, FloorRecord from) {
        return surfaceHandoff(username, from, true);
    }

    private Map<String, Object> finishSurfaceTransfer(TransitionSession session) {
        session.state = TransitionState.ACTIVE;
        for (String member : session.members) {
            registry.playerCheckpoints.remove(member);
        }
        persist();
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("ok", true);
        result.put("x", session.destX);
        result.put("y", session.destY);
        result.put("z", session.destZ);
        result.put("floorId", "");
        result.put("digest", session.digest);
        result.put("title", session.title);
        result.put("surface", true);
        return result;
    }

    private void suspendIdleFloors() {
        if (registry.activeFloorCount() < sandbox.maxActiveFloors) {
            return;
        }
        for (FloorRecord record : registry.floors.values()) {
            if (record.occupancy == 0 && record.state == FloorState.ACTIVE) {
                encounters.suspend(record);
            }
        }
    }

    private void prefetchNext(FloorRecord current) {
        if (current == null || current.kind != FloorKind.DUNGEON) {
            return;
        }
        int next = current.depth + 1;
        if (next > FloorCatalog.clampMaxDepth(sandbox.maxDepth)) {
            return;
        }
        FloorRecord upcoming = reserveOrGet(branchPrefix(current.floorId) + "dungeon-" + next, FloorKind.DUNGEON, next, current.floorId);
        if (upcoming.plan == null && !upcoming.geometryFrozen()) {
            generateAsync(upcoming);
        }
    }

    private FloorGenerator.Request requestFor(FloorRecord record, int attempt) {
        return new FloorGenerator.Request(
                record.floorId, record.kind, record.depth, registry.worldSeed,
                record.originX, record.originY, record.originZ, record.width, record.height,
                record.cellX, record.cellY, record.parentFloorId, attempt,
                FloorCatalog.clampMaxDepth(sandbox.maxDepth), sandbox.ecologyEnabled);
    }

    private static String branchPrefix(String floorId) {
        int slash = floorId.lastIndexOf('/');
        return slash < 0 ? "" : floorId.substring(0, slash + 1);
    }

    private static ThreadFactory threadFactory() {
        return runnable -> {
            Thread thread = new Thread(runnable, "FadedDepths-Planner");
            thread.setDaemon(true);
            return thread;
        };
    }
}
