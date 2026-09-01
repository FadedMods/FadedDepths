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

    private static Object[] worldInit(FadedDepthsPlugin plugin, Object[] args) {
        DepthsRuntime runtime = plugin.runtime();
        String worldId = str(args, 0, "world");
        long seed = lng(args, 1, 0L);
        boolean existing = bool(args, 2);
        applySandbox(runtime, args, 3);
        Path saveDir = plugin.context().getPaths().getZomboidHome().resolve("Saves");
        try {
            Object world = Class.forName("zombie.iso.IsoWorld").getField("instance").get(null);
            if (world != null) {
                String folder = String.valueOf(world.getClass().getMethod("getWorld").invoke(world));
                Path gameSave = plugin.context().getPaths().getZomboidHome().resolve("Saves")
                        .resolve(String.valueOf(folder));
                if (java.nio.file.Files.isDirectory(gameSave)) {
                    saveDir = gameSave;
                }
            }
        } catch (Exception ignored) {
            // fall back to Zomboid home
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
        plugin.runtime().persist();
        return new Object[]{1.0, "saved"};
    }

    private static Object[] tick(FadedDepthsPlugin plugin, Object[] args) {
        DepthsRuntime runtime = plugin.runtime();
        if (!NativeAuthority.ok()) {
            return new Object[]{0.0, "client"};
        }
        runtime.tick();
        runtime.queue.drain(
                com.fadedmods.fadeddepths.world.NativeCommitter::applyTile,
                job -> finishJobMetadata(runtime, job),
                job -> finishJob(runtime, job)
        );
        runtime.diagnostics.opsThisTick = runtime.queue.lastOps();
        runtime.diagnostics.lastCommitNanos = runtime.queue.lastDrainNanos();
        return new Object[]{1.0, runtime.diagnostics.snapshot()};
    }

    private static Object[] requestEntrance(FadedDepthsPlugin plugin, Object[] args) {
        if (!NativeAuthority.ok()) {
            return new Object[]{0.0, "not-authority"};
        }
        try {
            TransitionSession session = plugin.runtime().beginSurfaceEntrance(str(args, 0, "player"));
            enqueueCommit(plugin.runtime(), session.toFloorId);
            return new Object[]{1.0, session.sessionId, session.toFloorId, session.digest, session.state.name()};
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
            TransitionSession session = plugin.runtime().beginTransition(user, from, delta);
            enqueueCommit(plugin.runtime(), session.toFloorId);
            return new Object[]{1.0, session.sessionId, session.toFloorId, session.digest, session.state.name()};
        } catch (RuntimeException failure) {
            return new Object[]{0.0, String.valueOf(failure.getMessage())};
        }
    }

    private static Object[] clientReady(FadedDepthsPlugin plugin, Object[] args) {
        try {
            String state = plugin.runtime().clientReady(str(args, 0, ""), str(args, 1, ""), str(args, 2, ""));
            return new Object[]{1.0, state};
        } catch (RuntimeException failure) {
            return new Object[]{0.0, String.valueOf(failure.getMessage())};
        }
    }

    private static Object[] transfer(FadedDepthsPlugin plugin, Object[] args) {
        TransitionSession session = plugin.runtime().transitions.get(str(args, 0, ""));
        Map<String, Object> result = plugin.runtime().transferIfReady(session);
        boolean ok = Boolean.TRUE.equals(result.get("ok"));
        if (!ok) {
            return new Object[]{0.0, String.valueOf(result.get("reason"))};
        }
        return new Object[]{1.0, result.get("floorId"), result.get("digest"),
                Double.valueOf(((Number) result.get("x")).doubleValue()),
                Double.valueOf(((Number) result.get("y")).doubleValue()),
                Double.valueOf(((Number) result.get("z")).doubleValue())};
    }

    private static Object[] recover(FadedDepthsPlugin plugin, Object[] args) {
        Map<String, Object> result = plugin.runtime().recoverPlayer(str(args, 0, ""));
        return new Object[]{1.0, result.get("floorId"),
                Double.valueOf(((Number) result.get("x")).doubleValue()),
                Double.valueOf(((Number) result.get("y")).doubleValue()),
                Double.valueOf(((Number) result.get("z")).doubleValue())};
    }

    private static Object[] admin(FadedDepthsPlugin plugin, Object[] args) {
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

    private static void enqueueCommit(DepthsRuntime runtime, String floorId) {
        FloorRecord record = runtime.registry.floor(floorId);
        if (record == null || record.plan == null || record.geometryFrozen()
                && record.state != com.fadedmods.fadeddepths.persist.FloorState.VALIDATED) {
            if (record != null && record.state == com.fadedmods.fadeddepths.persist.FloorState.COMMITTED) {
                runtime.markCommitted(floorId);
            }
            return;
        }
        record.state = com.fadedmods.fadeddepths.persist.FloorState.COMMITTING;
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
            int budget = runtime.encounters.plannedSpawns(record);
            com.fadedmods.fadeddepths.world.RoomDefBinder.populate(record, budget);
        } catch (RuntimeException failure) {
            runtime.diagnostics.lastError = String.valueOf(failure.getMessage());
            job.failed = true;
            job.error = runtime.diagnostics.lastError;
        }
    }

    private static void finishJob(DepthsRuntime runtime, SquareBudgetQueue.Job job) {
        if (!job.failed) {
            runtime.markCommitted(job.floorId);
        } else {
            FloorRecord record = runtime.registry.floor(job.floorId);
            if (record != null) {
                record.state = com.fadedmods.fadeddepths.persist.FloorState.FAILED;
                record.failReason = job.error;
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
        sandbox.maxActiveFloors = SandboxSnapshot.clamp((int) num(args, offset + 7, 4), 1, 16);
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
        runtime.queue.setBudget(sandbox.opsPerTick);
        runtime.packets.setLimit(sandbox.packetBudget);
        runtime.encounters.setZombieBudget(sandbox.zombieBudget);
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
            push.invoke(frame, result);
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
                return true;
            }
        }
    }
}
