package com.fadedmods.fadeddepths.plan;

import java.io.DataInput;
import java.io.DataOutput;
import java.io.IOException;

/** A BSP partition. Axis W is a west-wall column at x=at; axis N is a north-wall row at y=at. */
public final class Cut {
    public char axis; // 'W' or 'N'
    public int at;
    public int from;
    public int to;
    public int doorAt;

    public Cut() {}

    public Cut(char axis, int at, int from, int to, int doorAt) {
        this.axis = axis;
        this.at = at;
        this.from = from;
        this.to = to;
        this.doorAt = doorAt;
    }

    public boolean westAxis() {
        return axis == 'W';
    }

    public void write(DataOutput out) throws IOException {
        out.writeChar(axis);
        out.writeInt(at);
        out.writeInt(from);
        out.writeInt(to);
        out.writeInt(doorAt);
    }

    public static Cut read(DataInput in) throws IOException {
        Cut cut = new Cut();
        cut.axis = in.readChar();
        cut.at = in.readInt();
        cut.from = in.readInt();
        cut.to = in.readInt();
        cut.doorAt = in.readInt();
        return cut;
    }
}
