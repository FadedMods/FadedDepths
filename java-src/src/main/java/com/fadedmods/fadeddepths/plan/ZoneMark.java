package com.fadedmods.fadeddepths.plan;

import java.io.DataInput;
import java.io.DataOutput;
import java.io.IOException;

public final class ZoneMark {
    public String id = "";
    public String type = "loot";
    public int x0;
    public int y0;
    public int x1;
    public int y1;
    public int roomId = -1;
    public int budget;

    public ZoneMark() {}

    public ZoneMark(String id, String type, int x0, int y0, int x1, int y1, int roomId, int budget) {
        this.id = id;
        this.type = type;
        this.x0 = x0;
        this.y0 = y0;
        this.x1 = x1;
        this.y1 = y1;
        this.roomId = roomId;
        this.budget = budget;
    }

    public boolean contains(int x, int y) {
        return x >= x0 && x <= x1 && y >= y0 && y <= y1;
    }

    public void write(DataOutput out) throws IOException {
        RoomNode.writeUtf(out, id);
        RoomNode.writeUtf(out, type);
        out.writeInt(x0);
        out.writeInt(y0);
        out.writeInt(x1);
        out.writeInt(y1);
        out.writeInt(roomId);
        out.writeInt(budget);
    }

    public static ZoneMark read(DataInput in) throws IOException {
        ZoneMark zone = new ZoneMark();
        zone.id = RoomNode.readUtf(in);
        zone.type = RoomNode.readUtf(in);
        zone.x0 = in.readInt();
        zone.y0 = in.readInt();
        zone.x1 = in.readInt();
        zone.y1 = in.readInt();
        zone.roomId = in.readInt();
        zone.budget = in.readInt();
        return zone;
    }
}
