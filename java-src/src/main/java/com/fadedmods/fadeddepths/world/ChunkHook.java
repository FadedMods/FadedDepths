package com.fadedmods.fadeddepths.world;

import com.fadedmods.fadeddepths.FadedDepthsPlugin;
import com.fadedmods.fadeddepths.persist.FloorRecord;
import com.fadedmods.fadeddepths.persist.FloorState;
import com.fadedmods.fadeddepths.plan.TileOp;

import zombie.iso.IsoChunk;
import zombie.iso.IsoGridSquare;
import zombie.iso.IsoObject;

public final class ChunkHook {
    private ChunkHook() {}

    public static void onMainThreadLoaded(IsoChunk chunk) {
        if (chunk == null || !NativeCommitter.isAuthority()) {
            return;
        }
        var plugin = FadedDepthsPlugin.instance();
        if (plugin == null || plugin.runtime() == null || !plugin.runtime().sandbox.enabled) {
            return;
        }
        FloorRecord record = plugin.runtime().registry.floorAtChunk(chunk.wx, chunk.wy);
        if (record == null || record.plan == null) {
            return;
        }
        if (alreadyCommittedGeometry(chunk)) {
            return;
        }
        int x0 = chunk.wx * 8;
        int y0 = chunk.wy * 8;
        int x1 = x0 + 8;
        int y1 = y0 + 8;
        for (TileOp op : record.plan.tiles) {
            if (op.x >= x0 && op.x < x1 && op.y >= y0 && op.y < y1) {
                NativeCommitter.applyTile(op);
            }
        }
        NativeCommitter.finishChunk(x0, y0);
        if (record.state == FloorState.VALIDATED || record.state == FloorState.COMMITTING) {
            record.state = FloorState.COMMITTING;
        }
    }

    private static boolean alreadyCommittedGeometry(IsoChunk chunk) {
        IsoGridSquare[][] squares = chunk.squares;
        if (squares == null || squares.length == 0 || squares[0] == null || squares[0].length == 0) {
            return false;
        }
        IsoGridSquare square = squares[0][0];
        if (square == null) {
            return false;
        }
        var objects = square.getObjects();
        if (objects == null) {
            return false;
        }
        for (int i = 0; i < objects.size(); i++) {
            IsoObject object = objects.get(i);
            if (object == null || object.getModData() == null) {
                continue;
            }
            Object flag = object.getModData().rawget("FadedDepths");
            if (Boolean.TRUE.equals(flag) || "true".equals(String.valueOf(flag))) {
                return true;
            }
        }
        return false;
    }
}
