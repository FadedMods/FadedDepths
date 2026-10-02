package com.fadedmods.fadeddepths.persist;

import com.fadedmods.fadeddepths.plan.RoomNode;

import java.io.DataInput;
import java.io.DataOutput;
import java.io.IOException;
import java.util.LinkedHashSet;
import java.util.Set;

/** Per-player expedition, death-save, and reward claim state. Geometry is never stored here. */
public final class PlayerProgress {
    public String username = "";
    public int runId = 1;
    public int deepestFloor;
    public int floorsCompleted;
    public int deathSaves;
    public int deaths;
    public String lastEntranceId = "";
    public int lastSurfaceX;
    public int lastSurfaceY;
    public int lastSurfaceZ;
    public final Set<String> claimedRewards = new LinkedHashSet<>();

    public String claimKey(String floorId) {
        return runId + ":" + (floorId == null ? "" : floorId);
    }

    public boolean hasClaimed(String floorId) {
        return claimedRewards.contains(claimKey(floorId));
    }

    public void claim(String floorId) {
        claimedRewards.add(claimKey(floorId));
    }

    public void write(DataOutput out) throws IOException {
        RoomNode.writeUtf(out, username);
        out.writeInt(runId);
        out.writeInt(deepestFloor);
        out.writeInt(floorsCompleted);
        out.writeInt(deathSaves);
        out.writeInt(deaths);
        RoomNode.writeUtf(out, lastEntranceId);
        out.writeInt(lastSurfaceX);
        out.writeInt(lastSurfaceY);
        out.writeInt(lastSurfaceZ);
        out.writeInt(claimedRewards.size());
        for (String key : claimedRewards) {
            RoomNode.writeUtf(out, key);
        }
    }

    public static PlayerProgress read(DataInput in) throws IOException {
        PlayerProgress progress = new PlayerProgress();
        progress.username = RoomNode.readUtf(in);
        progress.runId = in.readInt();
        progress.deepestFloor = in.readInt();
        progress.floorsCompleted = in.readInt();
        progress.deathSaves = in.readInt();
        progress.deaths = in.readInt();
        progress.lastEntranceId = RoomNode.readUtf(in);
        progress.lastSurfaceX = in.readInt();
        progress.lastSurfaceY = in.readInt();
        progress.lastSurfaceZ = in.readInt();
        int claimed = in.readInt();
        for (int i = 0; i < claimed; i++) {
            progress.claimedRewards.add(RoomNode.readUtf(in));
        }
        if (progress.runId < 1) {
            progress.runId = 1;
        }
        return progress;
    }
}
