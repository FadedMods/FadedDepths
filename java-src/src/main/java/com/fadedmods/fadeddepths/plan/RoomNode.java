package com.fadedmods.fadeddepths.plan;

import java.io.DataInput;
import java.io.DataOutput;
import java.io.IOException;

public final class RoomNode {
    public int id;
    public int x0;
    public int y0;
    public int x1;
    public int y1;
    public String role = "storage";
    public String loot = "storage";
    public String roomDefName = "warehouse";
    public boolean locked;
    public boolean mandatory;
    public boolean objective;
    public String moduleId = "";

    public RoomNode() {}

    public RoomNode(int id, int x0, int y0, int x1, int y1) {
        this.id = id;
        this.x0 = x0;
        this.y0 = y0;
        this.x1 = x1;
        this.y1 = y1;
    }

    public int width() {
        return x1 - x0 + 1;
    }

    public int height() {
        return y1 - y0 + 1;
    }

    public int area() {
        return width() * height();
    }

    public int centerX() {
        return (x0 + x1) / 2;
    }

    public int centerY() {
        return (y0 + y1) / 2;
    }

    public boolean contains(int x, int y) {
        return x >= x0 && x <= x1 && y >= y0 && y <= y1;
    }

    public boolean legal() {
        return x1 >= x0 && y1 >= y0 && width() >= 2 && height() >= 2;
    }

    public void write(DataOutput out) throws IOException {
        out.writeInt(id);
        out.writeInt(x0);
        out.writeInt(y0);
        out.writeInt(x1);
        out.writeInt(y1);
        writeUtf(out, role);
        writeUtf(out, loot);
        writeUtf(out, roomDefName);
        out.writeBoolean(locked);
        out.writeBoolean(mandatory);
        out.writeBoolean(objective);
        writeUtf(out, moduleId);
    }

    public static RoomNode read(DataInput in) throws IOException {
        RoomNode room = new RoomNode();
        room.id = in.readInt();
        room.x0 = in.readInt();
        room.y0 = in.readInt();
        room.x1 = in.readInt();
        room.y1 = in.readInt();
        room.role = readUtf(in);
        room.loot = readUtf(in);
        room.roomDefName = readUtf(in);
        room.locked = in.readBoolean();
        room.mandatory = in.readBoolean();
        room.objective = in.readBoolean();
        room.moduleId = readUtf(in);
        return room;
    }

    public static void writeUtf(DataOutput out, String value) throws IOException {
        out.writeUTF(value == null ? "" : value);
    }

    public static String readUtf(DataInput in) throws IOException {
        String value = in.readUTF();
        return value == null ? "" : value;
    }
}
