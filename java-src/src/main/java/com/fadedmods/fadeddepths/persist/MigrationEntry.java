package com.fadedmods.fadeddepths.persist;

import com.fadedmods.fadeddepths.plan.RoomNode;

import java.io.DataInput;
import java.io.DataOutput;
import java.io.IOException;

public final class MigrationEntry {
    public long at;
    public int fromSchema;
    public int toSchema;
    public String reason = "";
    public boolean applied;

    public MigrationEntry() {}

    public MigrationEntry(long at, int fromSchema, int toSchema, String reason, boolean applied) {
        this.at = at;
        this.fromSchema = fromSchema;
        this.toSchema = toSchema;
        this.reason = reason;
        this.applied = applied;
    }

    public void write(DataOutput out) throws IOException {
        out.writeLong(at);
        out.writeInt(fromSchema);
        out.writeInt(toSchema);
        RoomNode.writeUtf(out, reason);
        out.writeBoolean(applied);
    }

    public static MigrationEntry read(DataInput in) throws IOException {
        MigrationEntry entry = new MigrationEntry();
        entry.at = in.readLong();
        entry.fromSchema = in.readInt();
        entry.toSchema = in.readInt();
        entry.reason = RoomNode.readUtf(in);
        entry.applied = in.readBoolean();
        return entry;
    }
}
