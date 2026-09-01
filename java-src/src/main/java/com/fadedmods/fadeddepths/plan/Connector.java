package com.fadedmods.fadeddepths.plan;

import java.io.DataInput;
import java.io.DataOutput;
import java.io.IOException;

public final class Connector {
    public String id = "";
    public Dir dir = Dir.N;
    public String type = "door";
    public int x;
    public int y;
    public int width = 1;
    public int roomId = -1;
    public boolean matched;

    public Connector() {}

    public Connector(String id, Dir dir, String type, int x, int y, int width, int roomId) {
        this.id = id;
        this.dir = dir;
        this.type = type;
        this.x = x;
        this.y = y;
        this.width = width;
        this.roomId = roomId;
    }

    public boolean compatibleWith(Connector other) {
        if (other == null) {
            return false;
        }
        if (dir.opposite() != other.dir) {
            return false;
        }
        return type.equals(other.type) && width == other.width;
    }

    public void write(DataOutput out) throws IOException {
        RoomNode.writeUtf(out, id);
        RoomNode.writeUtf(out, dir.name());
        RoomNode.writeUtf(out, type);
        out.writeInt(x);
        out.writeInt(y);
        out.writeInt(width);
        out.writeInt(roomId);
        out.writeBoolean(matched);
    }

    public static Connector read(DataInput in) throws IOException {
        Connector connector = new Connector();
        connector.id = RoomNode.readUtf(in);
        connector.dir = Dir.from(RoomNode.readUtf(in));
        connector.type = RoomNode.readUtf(in);
        connector.x = in.readInt();
        connector.y = in.readInt();
        connector.width = in.readInt();
        connector.roomId = in.readInt();
        connector.matched = in.readBoolean();
        return connector;
    }
}
