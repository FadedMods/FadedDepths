package com.fadedmods.fadeddepths;

import com.fadedmods.fadeddepths.lua.LuaBridge;
import com.fadedmods.fjl.api.FJLContext;
import com.fadedmods.fjl.api.FJLPlugin;

public final class FadedDepthsPlugin implements FJLPlugin {
    private static volatile FadedDepthsPlugin instance;
    private FJLContext context;
    private DepthsRuntime runtime;
    private volatile boolean luaBound;

    @Override
    public void onLoad(FJLContext context) {
        this.context = context;
        String build = context.getGameBuild().getVersion();
        if (!FadedDepths.SUPPORTED_BUILDS.contains(build) && !"0.0.0".equals(build)) {
            throw new IllegalStateException("Faded Depths supports PZ "
                    + FadedDepths.SUPPORTED_BUILDS + ", detected " + context.getGameBuild());
        }
        runtime = new DepthsRuntime();
        instance = this;
        context.getLogger().info("Faded Depths " + FadedDepths.VERSION
                + " loaded for " + context.getGameBuild()
                + "; server remains authoritative and Lua is a thin integration layer");
    }

    @Override
    public void onGameReady() {
        context.getLogger().info("Faded Depths game-ready; waiting for Lua bridge "
                + FadedDepths.BRIDGE_PATH);
    }

    @Override
    public void onDisable() {
        shutdown();
    }

    @Override
    public void onShutdown() {
        shutdown();
    }

    public static FadedDepthsPlugin instance() {
        return instance;
    }

    public FJLContext context() {
        return context;
    }

    public DepthsRuntime runtime() {
        return runtime;
    }

    public synchronized void bindLua() {
        if (luaBound) {
            return;
        }
        try {
            LuaBridge.install(this);
            luaBound = true;
            runtime.bound = true;
            context.getLogger().info("Faded Depths Lua bridge bound (API " + FadedDepths.API_VERSION + ")");
        } catch (Throwable failure) {
            context.getLogger().error("Faded Depths Lua bridge failed; the native layer is unavailable", failure);
        }
    }

    private synchronized void shutdown() {
        com.fadedmods.fadeddepths.world.NativeUnderground.clear();
        luaBound = false;
        if (runtime != null) {
            runtime.shutdown();
        }
        instance = null;
    }
}
