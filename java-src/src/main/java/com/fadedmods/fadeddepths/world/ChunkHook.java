package com.fadedmods.fadeddepths.world;

import com.fadedmods.fadeddepths.persist.FloorState;
import zombie.iso.IsoChunk;

/** Native lifecycle callback: schedule bounded repair outside the chunk-load callback. */
public final class ChunkHook {
    private ChunkHook() {}

    public static void onMainThreadLoaded(IsoChunk chunk) {
        if (chunk == null || !NativeCommitter.isAuthority()) return;
        var plugin = com.fadedmods.fadeddepths.FadedDepthsPlugin.instance();
        if (plugin == null || plugin.runtime() == null || !plugin.runtime().sandbox.enabled) return;
        var runtime = plugin.runtime();
        var record = runtime.registry.floorAtChunk(chunk.wx, chunk.wy);
        if (record == null || record.plan == null || record.state == FloorState.COMMITTING) return;
        // Saved per-operation stamps make baked-plan replay idempotent.
        runtime.queue.enqueue(record.floorId, record.plan.tiles);
    }
}
