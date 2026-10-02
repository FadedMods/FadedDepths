package com.fadedmods.fadeddepths.persist;

import com.fadedmods.fadeddepths.plan.FloorKind;
import com.fadedmods.fadeddepths.plan.FloorPlan;
import com.fadedmods.fadeddepths.plan.RoomNode;

import java.io.DataInput;
import java.io.DataOutput;
import java.io.IOException;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public final class FloorRecord {
    public String floorId = "";
    public FloorKind kind = FloorKind.DUNGEON;
    public int depth;
    public long seed;
    public int generatorVersion;
    public String moduleSetDigest = "";
    public String planDigest = "";
    public FloorState state = FloorState.RESERVED;
    public int cellX;
    public int cellY;
    public int originX;
    public int originY;
    public int originZ;
    public int width;
    public int height;
    public String parentFloorId = "";
    public String childFloorId = "";
    public FloorPlan plan;
    public final Map<String, Boolean> doorsLocked = new LinkedHashMap<>();
    public final Map<String, Boolean> objectivesDone = new LinkedHashMap<>();
    public final Map<String, Boolean> lootSpawned = new LinkedHashMap<>();
    public final Map<String, Boolean> encountersCleared = new LinkedHashMap<>();
    public boolean bossDefeated;
    public int occupancy;
    public long committedAt;
    public String failReason = "";

    public void attachPlan(FloorPlan generated) {
        this.plan = generated;
        this.kind = generated.kind;
        this.depth = generated.depth;
        this.seed = generated.seed;
        this.generatorVersion = generated.generatorVersion;
        this.moduleSetDigest = generated.moduleSetDigest;
        this.planDigest = generated.digest();
        this.cellX = generated.cellX;
        this.cellY = generated.cellY;
        this.originX = generated.originX;
        this.originY = generated.originY;
        this.originZ = generated.originZ;
        this.width = generated.width;
        this.height = generated.height;
        this.parentFloorId = generated.parentFloorId;
        this.childFloorId = generated.childFloorId;
        this.state = FloorState.VALIDATED;
        for (RoomNode room : generated.rooms) {
            if (room.locked) {
                doorsLocked.put("room-" + room.id, true);
            }
            if (room.objective) {
                objectivesDone.put("objective:" + room.role + ":" + room.id, false);
            }
        }
    }

    public boolean geometryFrozen() {
        return state.geometryFrozen() && plan != null;
    }

    public void write(DataOutput out) throws IOException {
        RoomNode.writeUtf(out, floorId);
        RoomNode.writeUtf(out, kind.name());
        out.writeInt(depth);
        out.writeLong(seed);
        out.writeInt(generatorVersion);
        RoomNode.writeUtf(out, moduleSetDigest);
        RoomNode.writeUtf(out, planDigest);
        RoomNode.writeUtf(out, state.name());
        out.writeInt(cellX);
        out.writeInt(cellY);
        out.writeInt(originX);
        out.writeInt(originY);
        out.writeInt(originZ);
        out.writeInt(width);
        out.writeInt(height);
        RoomNode.writeUtf(out, parentFloorId);
        RoomNode.writeUtf(out, childFloorId);
        out.writeBoolean(plan != null);
        if (plan != null) {
            plan.write(out);
        }
        writeBoolMap(out, doorsLocked);
        writeBoolMap(out, objectivesDone);
        writeBoolMap(out, lootSpawned);
        writeBoolMap(out, encountersCleared);
        out.writeBoolean(bossDefeated);
        out.writeInt(occupancy);
        out.writeLong(committedAt);
        RoomNode.writeUtf(out, failReason);
    }

    public static FloorRecord read(DataInput in) throws IOException {
        FloorRecord record = new FloorRecord();
        record.floorId = RoomNode.readUtf(in);
        record.kind = FloorKind.from(RoomNode.readUtf(in));
        record.depth = in.readInt();
        record.seed = in.readLong();
        record.generatorVersion = in.readInt();
        record.moduleSetDigest = RoomNode.readUtf(in);
        record.planDigest = RoomNode.readUtf(in);
        record.state = FloorState.from(RoomNode.readUtf(in));
        record.cellX = in.readInt();
        record.cellY = in.readInt();
        record.originX = in.readInt();
        record.originY = in.readInt();
        record.originZ = in.readInt();
        record.width = in.readInt();
        record.height = in.readInt();
        record.parentFloorId = RoomNode.readUtf(in);
        record.childFloorId = RoomNode.readUtf(in);
        if (in.readBoolean()) {
            record.plan = FloorPlan.read(in);
        }
        readBoolMap(in, record.doorsLocked);
        readBoolMap(in, record.objectivesDone);
        readBoolMap(in, record.lootSpawned);
        readBoolMap(in, record.encountersCleared);
        record.bossDefeated = in.readBoolean();
        record.occupancy = in.readInt();
        record.committedAt = in.readLong();
        record.failReason = RoomNode.readUtf(in);
        return record;
    }

    private static void writeBoolMap(DataOutput out, Map<String, Boolean> map) throws IOException {
        out.writeInt(map.size());
        for (Map.Entry<String, Boolean> entry : map.entrySet()) {
            RoomNode.writeUtf(out, entry.getKey());
            out.writeBoolean(Boolean.TRUE.equals(entry.getValue()));
        }
    }

    private static void readBoolMap(DataInput in, Map<String, Boolean> map) throws IOException {
        int count = in.readInt();
        for (int i = 0; i < count; i++) {
            map.put(RoomNode.readUtf(in), in.readBoolean());
        }
    }

    public List<String> occupiedChunks() {
        List<String> keys = new ArrayList<>();
        int x0 = originX;
        int y0 = originY;
        // BSP edge walls occupy the inclusive eastern/southern boundary.
        int x1 = originX + Math.max(1, width);
        int y1 = originY + Math.max(1, height);
        int cx0 = Math.floorDiv(x0, 8);
        int cy0 = Math.floorDiv(y0, 8);
        int cx1 = Math.floorDiv(x1, 8);
        int cy1 = Math.floorDiv(y1, 8);
        for (int cx = cx0; cx <= cx1; cx++) {
            for (int cy = cy0; cy <= cy1; cy++) {
                keys.add(cx + ":" + cy);
            }
        }
        return keys;
    }
}
