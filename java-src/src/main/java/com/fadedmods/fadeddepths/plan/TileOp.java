package com.fadedmods.fadeddepths.plan;

import java.io.DataInput;
import java.io.DataOutput;
import java.io.IOException;

public final class TileOp {
    public int x;
    public int y;
    public int z;
    public TileKind kind = TileKind.FLOOR;
    public String sprite = "";
    public String role = "";
    public String name = "";

    public TileOp() {}

    public TileOp(int x, int y, int z, TileKind kind, String sprite) {
        this.x = x;
        this.y = y;
        this.z = z;
        this.kind = kind;
        this.sprite = sprite == null ? "" : sprite;
    }

    public TileOp role(String value) {
        this.role = value == null ? "" : value;
        return this;
    }

    public TileOp name(String value) {
        this.name = value == null ? "" : value;
        return this;
    }

    public void write(DataOutput out) throws IOException {
        out.writeInt(x);
        out.writeInt(y);
        out.writeInt(z);
        RoomNode.writeUtf(out, kind.name());
        RoomNode.writeUtf(out, sprite);
        RoomNode.writeUtf(out, role);
        RoomNode.writeUtf(out, name);
    }

    public static TileOp read(DataInput in) throws IOException {
        TileOp op = new TileOp();
        op.x = in.readInt();
        op.y = in.readInt();
        op.z = in.readInt();
        op.kind = TileKind.valueOf(RoomNode.readUtf(in));
        op.sprite = RoomNode.readUtf(in);
        op.role = RoomNode.readUtf(in);
        op.name = RoomNode.readUtf(in);
        return op;
    }
}
