package com.fadedmods.fadeddepths.plan;

import java.io.DataInput;
import java.io.DataOutput;
import java.io.IOException;

public final class TransitionMark {
    public String id = "";
    public String kind = "stairs"; // stairs | elevator | entrance | exit
    public int x;
    public int y;
    public int z;
    public int targetDepthDelta;
    public Dir facing = Dir.N;
    public boolean locked;

    public TransitionMark() {}

    public TransitionMark(String id, String kind, int x, int y, int z, int targetDepthDelta, Dir facing) {
        this.id = id;
        this.kind = kind;
        this.x = x;
        this.y = y;
        this.z = z;
        this.targetDepthDelta = targetDepthDelta;
        this.facing = facing;
    }

    public void write(DataOutput out) throws IOException {
        RoomNode.writeUtf(out, id);
        RoomNode.writeUtf(out, kind);
        out.writeInt(x);
        out.writeInt(y);
        out.writeInt(z);
        out.writeInt(targetDepthDelta);
        RoomNode.writeUtf(out, facing.name());
        out.writeBoolean(locked);
    }

    public static TransitionMark read(DataInput in) throws IOException {
        TransitionMark mark = new TransitionMark();
        mark.id = RoomNode.readUtf(in);
        mark.kind = RoomNode.readUtf(in);
        mark.x = in.readInt();
        mark.y = in.readInt();
        mark.z = in.readInt();
        mark.targetDepthDelta = in.readInt();
        mark.facing = Dir.from(RoomNode.readUtf(in));
        mark.locked = in.readBoolean();
        return mark;
    }
}
