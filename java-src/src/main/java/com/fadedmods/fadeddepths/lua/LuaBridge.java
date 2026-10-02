package com.fadedmods.fadeddepths.lua;

import com.fadedmods.fadeddepths.DepthsRuntime;
import com.fadedmods.fadeddepths.FadedDepths;
import com.fadedmods.fadeddepths.FadedDepthsPlugin;
import com.fadedmods.fadeddepths.admin.AdminService;
import com.fadedmods.fadeddepths.dungeon.TransitionSession;
import com.fadedmods.fadeddepths.net.Digest;
import com.fadedmods.fadeddepths.persist.FloorRecord;
import com.fadedmods.fadeddepths.place.PlacementMode;
import com.fadedmods.fadeddepths.sandbox.SandboxSnapshot;
import com.fadedmods.fadeddepths.world.PzWorldProbe;
import com.fadedmods.fadeddepths.world.SquareBudgetQueue;

import java.lang.reflect.Field;
import java.lang.reflect.InvocationHandler;
import java.lang.reflect.Method;
import java.lang.reflect.Proxy;
import java.nio.file.Path;
import java.util.Locale;
import java.util.Map;

public final class LuaBridge {
    private LuaBridge() {}

    public static void bindWhenLuaReady(String path) {
        FadedDepthsPlugin plugin = FadedDepthsPlugin.instance();
        if (plugin == null || path == null) {
            return;
        }
        String normalized = path.replace('\\', '/').toLowerCase(Locale.ROOT);
        if (!normalized.endsWith("/" + FadedDepths.BRIDGE_PATH)
                && !normalized.equals(FadedDepths.BRIDGE_PATH)) {
            return;
        }
        plugin.bindLua();
    }

    public static void install(FadedDepthsPlugin plugin) throws Exception {
        ClassLoader loader = Thread.currentThread().getContextClassLoader();
        if (loader == null) {
            loader = LuaBridge.class.getClassLoader();
        }
        Class<?> luaManager = Class.forName("zombie.Lua.LuaManager", false, loader);
        Object environment = luaManager.getField("env").get(null);
        Object caller = luaManager.getField("caller").get(null);
        Object thread = luaManager.getField("thread").get(null);
        if (environment == null || caller == null || thread == null) {
            throw new IllegalStateException("PZ Lua runtime is not initialized");
        }
        Method rawGet = environment.getClass().getMethod("rawget", Object.class);
        Object ns = rawGet.invoke(environment, FadedDepths.LUA_NAMESPACE);
        if (ns == null) {
            throw new IllegalStateException("FadedDepths Lua namespace is missing");
        }
        Object table = ns.getClass().getMethod("rawget", Object.class).invoke(ns, "Java");
        if (table == null) {
            throw new IllegalStateException("FadedDepths.Java Lua table is missing");
        }
        Method rawSet = table.getClass().getMethod("rawset", Object.class, Object.class);
        Class<?> javaFunction = Class.forName("se.krka.kahlua.vm.JavaFunction", false, loader);
        bind(plugin, table, rawSet, javaFunction, "_javaStatus", LuaBridge::status);
        bind(plugin, table, rawSet, javaFunction, "_javaWorldInit", LuaBridge::worldInit);
        bind(plugin, table, rawSet, javaFunction, "_javaSave", LuaBridge::save);
        bind(plugin, table, rawSet, javaFunction, "_javaTick", LuaBridge::tick);
        bind(plugin, table, rawSet, javaFunction, "_javaRequestEntrance", LuaBridge::requestEntrance);
        bind(plugin, table, rawSet, javaFunction, "_javaRequestTransition", LuaBridge::requestTransition);
        bind(plugin, table, rawSet, javaFunction, "_javaClientReady", LuaBridge::clientReady);
        bind(plugin, table, rawSet, javaFunction, "_javaTransfer", LuaBridge::transfer);
        bind(plugin, table, rawSet, javaFunction, "_javaRecover", LuaBridge::recover);
        bind(plugin, table, rawSet, javaFunction, "_javaAdmin", LuaBridge::admin);
        bind(plugin, table, rawSet, javaFunction, "_javaOverlay", LuaBridge::overlay);
        bind(plugin, table, rawSet, javaFunction, "_javaDigest", LuaBridge::digest);
        bind(plugin, table, rawSet, javaFunction, "_javaDiagnostics", LuaBridge::diagnostics);
        bind(plugin, table, rawSet, javaFunction, "_javaNearbyEntrance", LuaBridge::nearbyEntrance);
        bind(plugin, table, rawSet, javaFunction, "_javaOnPlayerDeath", LuaBridge::onPlayerDeath);
        bind(plugin, table, rawSet, javaFunction, "_javaBeginExpedition", LuaBridge::beginExpedition);
        bind(plugin, table, rawSet, javaFunction, "_javaFloorInfo", LuaBridge::floorInfo);
        bind(plugin, table, rawSet, javaFunction, "_javaSurvey", LuaBridge::survey);
        bind(plugin, table, rawSet, javaFunction, "_javaStartNode", LuaBridge::startNode);
        bind(plugin, table, rawSet, javaFunction, "_javaCompleteNode", LuaBridge::completeNode);
        bind(plugin, table, rawSet, javaFunction, "_javaEnvironmentMinute", LuaBridge::environmentMinute);
        Object javaBind = table.getClass().getMethod("rawget", Object.class).invoke(table, "_javaBind");
        if (javaBind == null) {
            throw new IllegalStateException("FadedDepths.Java._javaBind is missing");
        }
        Method protectedCall = findProtectedCall(caller.getClass());
        Object result = protectedCall.invoke(caller, thread, javaBind, new Object[]{
                plugin.context().getLoaderVersion().toString(),
                FadedDepths.PLUGIN_ID,
                FadedDepths.VERSION,
                (double) FadedDepths.API_VERSION,
                plugin.context().getGameBuild().getVersion(),
                FadedDepths.CAPABILITIES
        });
        verifyCall(result);
    }

    private static Object[] status(FadedDepthsPlugin plugin, Object[] args) {
        DepthsRuntime runtime = plugin.runtime();
        boolean ready = runtime != null && runtime.bound && runtime.sandbox.enabled
                && runtime.registry.failClosedReason.isBlank() && !runtime.registry.restartRequired;
        String reason = runtime == null ? "unbound"
                : runtime.registry.restartRequired ? "restart-required"
                : runtime.registry.failClosedReason.isBlank() ? "ok" : runtime.registry.failClosedReason;
        return new Object[]{ready ? 1.0 : 0.0, reason};
    }

    private static Object[] survey(FadedDepthsPlugin plugin, Object[] args) {
        if (!NativeAuthority.ok()) return new Object[]{0.0, "not-authority"};
        var actor = com.fadedmods.fadeddepths.world.NativeUnderground.actor(str(args, 0, ""));
        var result = plugin.runtime().underground.survey(actor);
        if (!Boolean.TRUE.equals(result.get("ok"))) return new Object[]{0.0, result.get("reason")};
        return new Object[]{1.0, result.get("floorId"), result.get("title"), result.get("rooms"), result.get("nodes"),
                result.get("exits"), result.get("x"), result.get("y"), result.get("width"), result.get("height"),
                result.get("air"), result.get("band"), result.get("flood"), result.get("powered"), result.get("ventilated"),
                result.get("drained"), result.get("explored"), result.get("totalRooms")};
    }

    private static Object[] startNode(FadedDepthsPlugin plugin, Object[] args) {
        if (!NativeAuthority.ok()) return new Object[]{0.0, "not-authority"};
        var result = plugin.runtime().underground.start(
                com.fadedmods.fadeddepths.world.NativeUnderground.actor(str(args, 0, "")), str(args, 1, ""));
        return new Object[]{result.ok() ? 1.0 : 0.0, result.reason(), result.ticket(), result.seconds()};
    }

    private static Object[] completeNode(FadedDepthsPlugin plugin, Object[] args) {
        if (!NativeAuthority.ok()) return new Object[]{0.0, "not-authority"};
        String username = str(args, 0, "");
        var actor = com.fadedmods.fadeddepths.world.NativeUnderground.actor(username);
        var result = plugin.runtime().underground.complete(actor, str(args, 1, ""));
        int delivered = 0;
        if (result.ok()) {
            delivered = com.fadedmods.fadeddepths.dungeon.RewardService.deliver(username, result.items());
            var floor = actor == null ? null : plugin.runtime().registry.floorAtWorld(actor.x(), actor.y());
            com.fadedmods.fadeddepths.world.NativeUnderground.schedulePower(floor);
        }
        return new Object[]{result.ok() ? 1.0 : 0.0, result.reason(), String.join(",", result.items()), delivered};
    }

    private static Object[] environmentMinute(FadedDepthsPlugin plugin, Object[] args) {
        com.fadedmods.fadeddepths.world.NativeUnderground.minute(plugin.runtime());
        return new Object[]{1.0};
    }

    private static Object[] worldInit(FadedDepthsPlugin plugin, Object[] args) {
        if (!NativeAuthority.ok()) return new Object[]{0.0, "not-authority"};
        DepthsRuntime runtime = plugin.runtime();
        String worldId = str(args, 0, "world");
        long seed = lng(args, 1, 0L);
        boolean existing = bool(args, 2);
        applySandbox(runtime, args, 3);
        Path saveDir;
        try {
            var filesystem = Class.forName("zombie.ZomboidFileSystem");
            Object instance = filesystem.getField("instance").get(null);
            String directory = (String) filesystem.getMethod("getCurrentSaveDir").invoke(instance);
            if (directory == null || directory.isBlank()) throw new IllegalStateException("save directory unavailable");
            saveDir = Path.of(directory);
        } catch (ReflectiveOperationException | RuntimeException failure) {
            return new Object[]{0.0, "current save directory unavailable; refusing a shared registry", 0.0};
        }
        runtime.setStore(saveDir.resolve(FadedDepths.REGISTRY_FILE));
        try {
            runtime.loadOrCreate(worldId, seed, existing, new PzWorldProbe());
            runtime.bound = true;
            return new Object[]{1.0, runtime.registry.restartRequired ? "restart-required" : "ok",
                    Double.valueOf(runtime.registry.worldSeed)};
        } catch (RuntimeException failure) {
            runtime.diagnostics.lastError = String.valueOf(failure.getMessage());
            return new Object[]{0.0, String.valueOf(failure.getMessage()), 0.0};
        }
    }

    private static Object[] save(FadedDepthsPlugin plugin, Object[] args) {
        if (!NativeAuthority.ok()) return new Object[]{0.0, "not-authority"};
        plugin.runtime().persist();
        return new Object[]{1.0, "saved"};
    }

    private static Object[] tick(FadedDepthsPlugin plugin, Object[] args) {
        DepthsRuntime runtime = plugin.runtime();
        if (!NativeAuthority.ok()) {
            return new Object[]{0.0, "client"};
        }
        runtime.tick();
        var held = new java.util.HashSet<String>();
        for (FloorRecord floor : runtime.registry.floors.values())
            if (floor.occupancy > 0) held.add(floor.floorId);
        for (TransitionSession session : runtime.transitions.values())
            if (!session.surface && session.state != com.fadedmods.fadeddepths.dungeon.TransitionState.ACTIVE
                    && session.state != com.fadedmods.fadeddepths.dungeon.TransitionState.FAILED)
                held.add(session.toFloorId);
        if (!zombie.network.GameServer.server) {
            // SP has one streaming window: pending travel takes precedence over its previous floor.
            var pending = runtime.transitions.values().stream().filter(s -> !s.surface
                    && s.state != com.fadedmods.fadeddepths.dungeon.TransitionState.ACTIVE
                    && s.state != com.fadedmods.fadeddepths.dungeon.TransitionState.FAILED).findFirst();
            if (pending.isPresent()) { held.clear(); held.add(pending.get().toFloorId); }
        }
        for (String floorId : held) {
            try { com.fadedmods.fadeddepths.world.NativeCommitter.forceLoad(runtime.registry.floor(floorId)); }
            catch (RuntimeException failure) { runtime.diagnostics.lastError = String.valueOf(failure.getMessage()); }
        }
        runtime.queue.drain(
                job -> com.fadedmods.fadeddepths.world.NativeCommitter.forceLoad(runtime.registry.floor(job.floorId)),
                op -> com.fadedmods.fadeddepths.world.NativeCommitter.applyTile(op, false),
                chunk -> com.fadedmods.fadeddepths.world.NativeCommitter.finishChunk(chunk.x() * 8, chunk.y() * 8),
                job -> finishJobMetadata(runtime, job),
                job -> finishJob(runtime, job)
        );
        runtime.diagnostics.opsThisTick = runtime.queue.lastOps();
        com.fadedmods.fadeddepths.world.NativeUnderground.drainPower(runtime,
                Math.max(0, runtime.sandbox.opsPerTick - runtime.queue.lastOps()));
        runtime.diagnostics.lastCommitNanos = runtime.queue.lastDrainNanos();
        return new Object[]{1.0, runtime.diagnostics.snapshot()};
    }

    private static Object[] requestEntrance(FadedDepthsPlugin plugin, Object[] args) {
        if (!NativeAuthority.ok()) {
            return new Object[]{0.0, "not-authority"};
        }
        try {
            TransitionSession session = plugin.runtime().beginSurfaceEntrance(
                    str(args, 0, "player"),
                    str(args, 1, ""),
                    (int) num(args, 2, Integer.MIN_VALUE),
                    (int) num(args, 3, Integer.MIN_VALUE),
                    (int) num(args, 4, 0));
            enqueueCommit(plugin.runtime(), session.toFloorId);
            return new Object[]{1.0, session.sessionId, session.toFloorId, session.digest, session.state.name(),
                    session.title, session.danger ? 1.0 : 0.0};
        } catch (RuntimeException failure) {
            return new Object[]{0.0, String.valueOf(failure.getMessage())};
        }
    }

    private static Object[] requestTransition(FadedDepthsPlugin plugin, Object[] args) {
        if (!NativeAuthority.ok()) {
            return new Object[]{0.0, "not-authority"};
        }
        try {
            String user = str(args, 0, "player");
            String from = str(args, 1, "");
            int delta = (int) num(args, 2, 1);
            var actor = com.fadedmods.fadeddepths.world.NativeUnderground.actor(user);
            FloorRecord floor = actor == null ? null : plugin.runtime().registry.floorAtWorld(actor.x(), actor.y());
            if (floor == null || !floor.floorId.equals(from) || actor.z() != floor.originZ
                    || floor.plan == null || floor.plan.transitions.stream().noneMatch(t -> t.targetDepthDelta == delta
                    && Math.max(Math.abs(t.x - actor.x()), Math.abs(t.y - actor.y())) <= 4))
                throw new IllegalStateException("not close enough to the requested floor exit");
            TransitionSession session = plugin.runtime().beginTransition(user, from, delta);
            enqueueCommit(plugin.runtime(), session.toFloorId);
            return new Object[]{1.0, session.sessionId, session.toFloorId, session.digest, session.state.name(),
                    session.title, session.danger ? 1.0 : 0.0};
        } catch (RuntimeException failure) {
            return new Object[]{0.0, String.valueOf(failure.getMessage())};
        }
    }

    private static Object[] clientReady(FadedDepthsPlugin plugin, Object[] args) {
        if (!NativeAuthority.ok()) return new Object[]{0.0, "not-authority"};
        try {
            String state = plugin.runtime().clientReady(str(args, 0, ""), str(args, 1, ""), str(args, 2, ""));
            return new Object[]{1.0, state};
        } catch (RuntimeException failure) {
            return new Object[]{0.0, String.valueOf(failure.getMessage())};
        }
    }

    private static Object[] transfer(FadedDepthsPlugin plugin, Object[] args) {
        if (!NativeAuthority.ok()) return new Object[]{0.0, "not-authority"};
        TransitionSession session = plugin.runtime().transitions.get(str(args, 0, ""));
        if (session != null && !session.surface && session.destinationCommitted
                && !com.fadedmods.fadeddepths.world.NativeCommitter.forceLoad(plugin.runtime().registry.floor(session.toFloorId)))
            return new Object[]{0.0, "destination chunks loading"};
        Map<String, Object> result = plugin.runtime().transferIfReady(session);
        boolean ok = Boolean.TRUE.equals(result.get("ok"));
        if (!ok) {
            return new Object[]{0.0, String.valueOf(result.get("reason"))};
        }
        for (String member : session.members) {
            com.fadedmods.fadeddepths.world.NativeCommitter.teleportTyped(
                    com.fadedmods.fadeddepths.world.PlayerLookup.byUsername(member),
                    ((Number)result.get("x")).floatValue(), ((Number)result.get("y")).floatValue(),
                    ((Number)result.get("z")).floatValue());
        }
        return new Object[]{1.0, result.get("floorId"), result.get("digest"),
                Double.valueOf(((Number) result.get("x")).doubleValue()),
                Double.valueOf(((Number) result.get("y")).doubleValue()),
                Double.valueOf(((Number) result.get("z")).doubleValue()),
                String.valueOf(result.getOrDefault("title", "")),
                Boolean.TRUE.equals(result.get("danger")) ? 1.0 : 0.0,
                String.valueOf(result.getOrDefault("rewards", ""))};
    }

    private static Object[] recover(FadedDepthsPlugin plugin, Object[] args) {
        Map<String, Object> result = plugin.runtime().recoverPlayer(str(args, 0, ""));
        return new Object[]{1.0, result.get("floorId"),
                Double.valueOf(((Number) result.get("x")).doubleValue()),
                Double.valueOf(((Number) result.get("y")).doubleValue()),
                Double.valueOf(((Number) result.get("z")).doubleValue())};
    }

    private static Object[] admin(FadedDepthsPlugin plugin, Object[] args) {
        if (!NativeAuthority.ok()) return new Object[]{0.0, "not-authority"};
        String response = AdminService.dispatch(plugin.runtime(), new PzWorldProbe(),
                str(args, 0, ""), str(args, 1, ""), str(args, 2, ""));
        return new Object[]{response.startsWith("OK") ? 1.0 : 0.0, response};
    }

    private static Object[] overlay(FadedDepthsPlugin plugin, Object[] args) {
        TransitionSession session = plugin.runtime().transitions.get(str(args, 0, ""));
        return new Object[]{1.0, plugin.runtime().overlayPayload(session)};
    }

    private static Object[] digest(FadedDepthsPlugin plugin, Object[] args) {
        FloorRecord record = plugin.runtime().registry.floor(str(args, 0, ""));
        return new Object[]{1.0, Digest.floor(record)};
    }

    private static Object[] diagnostics(FadedDepthsPlugin plugin, Object[] args) {
        return new Object[]{1.0, plugin.runtime().diagnostics.snapshot(),
                plugin.runtime().packets.snapshot()};
    }

    private static Object[] nearbyEntrance(FadedDepthsPlugin plugin, Object[] args) {
        var nearby = plugin.runtime().nearbyEntrance(
                (int) num(args, 0, 0), (int) num(args, 1, 0), (int) num(args, 2, 0));
        boolean ok = Boolean.TRUE.equals(nearby.get("ok"));
        if (!ok) {
            return new Object[]{0.0, ""};
        }
        return new Object[]{1.0, nearby.get("id"), nearby.get("label"), nearby.get("kind"), nearby.get("town")};
    }

    private static Object[] onPlayerDeath(FadedDepthsPlugin plugin, Object[] args) {
        if (!NativeAuthority.ok()) {
            return new Object[]{0.0, "not-authority"};
        }
        var result = com.fadedmods.fadeddepths.dungeon.DeathService.handleFromLua(
                plugin.runtime(), str(args, 0, "player"),
                (int) num(args, 1, 0), (int) num(args, 2, 0), (int) num(args, 3, 0));
        boolean ok = Boolean.TRUE.equals(result.get("ok"));
        return new Object[]{ok ? 1.0 : 0.0, String.valueOf(result.getOrDefault("reason", "ok")),
                String.valueOf(result.getOrDefault("floorId", "")),
                Double.valueOf(((Number) result.getOrDefault("x", 0)).doubleValue()),
                Double.valueOf(((Number) result.getOrDefault("y", 0)).doubleValue()),
                Double.valueOf(((Number) result.getOrDefault("z", 0)).doubleValue())};
    }

    private static Object[] beginExpedition(FadedDepthsPlugin plugin, Object[] args) {
        if (!NativeAuthority.ok()) {
            return new Object[]{0.0, "not-authority"};
        }
        try {
            var result = plugin.runtime().beginExpedition(str(args, 0, "player"));
            return new Object[]{1.0, Double.valueOf(((Number) result.get("runId")).doubleValue())};
        } catch (RuntimeException failure) {
            return new Object[]{0.0, String.valueOf(failure.getMessage())};
        }
    }

    private static Object[] floorInfo(FadedDepthsPlugin plugin, Object[] args) {
        var info = plugin.runtime().floorInfo(str(args, 0, ""));
        boolean ok = Boolean.TRUE.equals(info.get("ok"));
        if (!ok) {
            return new Object[]{0.0, ""};
        }
        return new Object[]{1.0, info.get("title"), Boolean.TRUE.equals(info.get("danger")) ? 1.0 : 0.0,
                info.get("theme"), Double.valueOf(((Number) info.get("depth")).doubleValue())};
    }

    public static void enqueueCommit(DepthsRuntime runtime, String floorId) {
        FloorRecord record = runtime.registry.floor(floorId);
        if (record == null || record.plan == null) return;
        for (TransitionSession session : runtime.transitions.values())
            if (floorId.equals(session.toFloorId) && session.state != com.fadedmods.fadeddepths.dungeon.TransitionState.ACTIVE)
                session.destinationCommitted = false;
        // Re-entry must not disable surveys/work for players already on this floor.
        if (!record.geometryFrozen()) record.state = com.fadedmods.fadeddepths.persist.FloorState.COMMITTING;
        runtime.queue.enqueue(floorId, record.plan.tiles);
    }

    private static void finishJobMetadata(DepthsRuntime runtime, SquareBudgetQueue.Job job) {
        FloorRecord record = runtime.registry.floor(job.floorId);
        if (record == null) {
            return;
        }
        try {
            com.fadedmods.fadeddepths.world.NativeCommitter.forceLoad(record);
            com.fadedmods.fadeddepths.world.RoomDefBinder.bind(record);
        } catch (RuntimeException failure) {
            runtime.diagnostics.lastError = String.valueOf(failure.getMessage());
            job.failed = true;
            job.error = runtime.diagnostics.lastError;
        }
    }

    private static void finishJob(DepthsRuntime runtime, SquareBudgetQueue.Job job) {
        if (!job.failed) {
            FloorRecord populationFloor = runtime.registry.floor(job.floorId);
            if (populationFloor != null) {
                FloorRecord record = populationFloor;
            if (!Boolean.TRUE.equals(record.encountersCleared.get("native:population"))) {
                record.encountersCleared.put("native:population", true);
                runtime.persist();
                int budget = runtime.encounters.plannedSpawns(record);
                com.fadedmods.fadeddepths.world.RoomDefBinder.populate(record, budget);
            }
            if (runtime.sandbox.ecologyEnabled && !Boolean.TRUE.equals(record.objectivesDone.get("native:ecology"))) {
                record.objectivesDone.put("native:ecology", true);
                runtime.persist();
                com.fadedmods.fadeddepths.world.EcologyPopulator.populate(record,
                        runtime.encounters.animalBudget(record, runtime.sandbox.animalBudget));
            }
            }
            runtime.markCommitted(job.floorId);
            var record = runtime.registry.floor(job.floorId);
            if (record != null) record.failReason = "";
            if (record != null && record.occupancy > 0) runtime.encounters.activate(record);
            com.fadedmods.fadeddepths.world.NativeUnderground.schedulePower(runtime.registry.floor(job.floorId));
        } else {
            FloorRecord record = runtime.registry.floor(job.floorId);
            if (record != null) {
                record.state = com.fadedmods.fadeddepths.persist.FloorState.FAILED;
                record.failReason = job.error;
                runtime.diagnostics.lastError = job.error;
                for (TransitionSession session : runtime.transitions.values()) {
                    if (job.floorId.equals(session.toFloorId)) {
                        session.state = com.fadedmods.fadeddepths.dungeon.TransitionState.FAILED;
                        session.error = job.error;
                    }
                }
                runtime.persist();
            }
        }
    }

    private static void applySandbox(DepthsRuntime runtime, Object[] args, int offset) {
        SandboxSnapshot sandbox = runtime.sandbox;
        sandbox.enabled = bool(args, offset);
        sandbox.placementMode = PlacementMode.from(str(args, offset + 1, "SAFE_INSTANCE"));
        sandbox.dungeonEnabled = bool(args, offset + 2, true);
        sandbox.stationEnabled = bool(args, offset + 3, true);
        sandbox.seedPolicy = SandboxSnapshot.SeedPolicy.from(str(args, offset + 4, "AUTO"));
        sandbox.fixedSeed = lng(args, offset + 5, 0L);
        sandbox.difficulty = (int) num(args, offset + 6, 1);
        sandbox.maxActiveFloors = SandboxSnapshot.clamp((int) num(args, offset + 7, 3), 1, 8);
        sandbox.zombieBudget = SandboxSnapshot.clamp((int) num(args, offset + 8, 48), 0, 400);
        sandbox.lootBudget = SandboxSnapshot.clamp((int) num(args, offset + 9, 32), 0, 400);
        sandbox.packetBudget = SandboxSnapshot.clamp((int) num(args, offset + 10, 24), 1, 200);
        sandbox.opsPerTick = SandboxSnapshot.clamp((int) num(args, offset + 11, 48), 1, 400);
        sandbox.transitionTimeoutSec = SandboxSnapshot.clamp((int) num(args, offset + 12, 45), 5, 180);
        sandbox.allowRegenerate = bool(args, offset + 13);
        sandbox.debug = bool(args, offset + 14);
        sandbox.entranceX = (int) num(args, offset + 15, FadedDepths.LOUISVILLE_STATION_X);
        sandbox.entranceY = (int) num(args, offset + 16, FadedDepths.LOUISVILLE_STATION_Y);
        sandbox.entranceZ = (int) num(args, offset + 17, 0);
        sandbox.maxDepth = SandboxSnapshot.clamp((int) num(args, offset + 18, FadedDepths.DEFAULT_MAX_DEPTH), 8, 128);
        sandbox.hiddenEntrances = bool(args, offset + 19, true);
        sandbox.dungeonDeathSave = bool(args, offset + 20, true);
        sandbox.ecologyEnabled = bool(args, offset + 21, true);
        sandbox.animalBudget = SandboxSnapshot.clamp((int) num(args, offset + 22, FadedDepths.DEFAULT_ANIMAL_BUDGET), 0, 16);
        sandbox.repeatableExpeditions = bool(args, offset + 23, true);
        sandbox.undergroundHazards = bool(args, offset + 24, true);
        runtime.queue.setBudget(sandbox.opsPerTick);
        runtime.packets.setLimit(sandbox.packetBudget);
        runtime.encounters.setZombieBudget(sandbox.zombieBudget);
        runtime.registry.maxDepth = sandbox.maxDepth;
    }

    private static void bind(FadedDepthsPlugin plugin, Object table, Method rawSet, Class<?> javaFunction,
            String name, BridgeFn fn) throws Exception {
        InvocationHandler handler = (proxy, method, invocationArguments) -> {
            if (method.getDeclaringClass() == Object.class) {
                return switch (method.getName()) {
                    case "toString" -> "FadedDepthsJavaFunction[" + name + "]";
                    case "hashCode" -> System.identityHashCode(proxy);
                    case "equals" -> proxy == invocationArguments[0];
                    default -> null;
                };
            }
            Object frame = invocationArguments[0];
            int count = ((Number) invocationArguments[1]).intValue();
            try {
                return pushResults(frame, fn.call(plugin, readArguments(frame, count)));
            } catch (Throwable failure) {
                plugin.context().getLogger().error("Faded Depths bridge " + name + " failed", failure);
                return pushResults(frame, new Object[]{0.0, String.valueOf(failure.getMessage())});
            }
        };
        Object proxy = Proxy.newProxyInstance(javaFunction.getClassLoader(), new Class<?>[]{javaFunction}, handler);
        rawSet.invoke(table, name, proxy);
    }

    private static Object[] readArguments(Object frame, int count) throws Exception {
        Method get = frame.getClass().getMethod("get", int.class);
        Object[] values = new Object[count];
        for (int i = 0; i < count; i++) {
            values[i] = get.invoke(frame, i);
        }
        return values;
    }

    private static int pushResults(Object frame, Object[] results) throws Exception {
        Method push = frame.getClass().getMethod("push", Object.class);
        for (Object result : results) {
            push.invoke(frame, result instanceof Number number ? number.doubleValue() : result);
        }
        return results.length;
    }

    private static Method findProtectedCall(Class<?> type) throws Exception {
        for (Method method : type.getMethods()) {
            Class<?>[] parameters = method.getParameterTypes();
            if (method.getName().equals("protectedCall") && parameters.length == 3 && parameters[2].isArray()) {
                return method;
            }
        }
        throw new NoSuchMethodException("LuaCaller.protectedCall");
    }

    private static void verifyCall(Object result) throws Exception {
        if (result == null) {
            throw new IllegalStateException("Lua bind returned no result");
        }
        if (Boolean.TRUE.equals(result.getClass().getMethod("isSuccess").invoke(result))) {
            return;
        }
        throw new IllegalStateException("Lua bind failed: "
                + result.getClass().getMethod("getErrorString").invoke(result));
    }

    private static String str(Object[] args, int index, String fallback) {
        if (args == null || index >= args.length || args[index] == null) {
            return fallback;
        }
        return String.valueOf(args[index]);
    }

    private static double num(Object[] args, int index, double fallback) {
        if (args == null || index >= args.length || !(args[index] instanceof Number number)) {
            return fallback;
        }
        return number.doubleValue();
    }

    private static long lng(Object[] args, int index, long fallback) {
        return (long) num(args, index, fallback);
    }

    private static boolean bool(Object[] args, int index) {
        return bool(args, index, false);
    }

    private static boolean bool(Object[] args, int index, boolean fallback) {
        if (args == null || index >= args.length || args[index] == null) {
            return fallback;
        }
        if (args[index] instanceof Boolean flag) {
            return flag;
        }
        if (args[index] instanceof Number number) {
            return number.doubleValue() != 0.0;
        }
        return "true".equalsIgnoreCase(String.valueOf(args[index]));
    }

    @FunctionalInterface
    private interface BridgeFn {
        Object[] call(FadedDepthsPlugin plugin, Object[] args) throws Exception;
    }

    private static final class NativeAuthority {
        private NativeAuthority() {}

        static boolean ok() {
            try {
                Class<?> client = Class.forName("zombie.network.GameClient");
                Field field;
                try {
                    field = client.getField("client");
                } catch (NoSuchFieldException missing) {
                    field = client.getField("bClient");
                }
                return !field.getBoolean(null);
            } catch (Exception failure) {
                return false;
            }
        }
    }
}
