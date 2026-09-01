package com.fadedmods.fadeddepths.persist;

import com.fadedmods.fadeddepths.plan.RoomNode;

import java.io.DataInput;
import java.io.DataOutput;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;

public final class PartyRecord {
    public String partyId = "";
    public String floorId = "";
    public String checkpointFloorId = "";
    public int checkpointX;
    public int checkpointY;
    public int checkpointZ;
    public String surfaceRecoveryFloorId = "";
    public int surfaceX;
    public int surfaceY;
    public int surfaceZ;
    public final List<String> members = new ArrayList<>();
    public String transitionState = "IDLE";
    public long transitionDeadline;
    public String digest = "";

    public void write(DataOutput out) throws IOException {
        RoomNode.writeUtf(out, partyId);
        RoomNode.writeUtf(out, floorId);
        RoomNode.writeUtf(out, checkpointFloorId);
        out.writeInt(checkpointX);
        out.writeInt(checkpointY);
        out.writeInt(checkpointZ);
        RoomNode.writeUtf(out, surfaceRecoveryFloorId);
        out.writeInt(surfaceX);
        out.writeInt(surfaceY);
        out.writeInt(surfaceZ);
        out.writeInt(members.size());
        for (String member : members) {
            RoomNode.writeUtf(out, member);
        }
        RoomNode.writeUtf(out, transitionState);
        out.writeLong(transitionDeadline);
        RoomNode.writeUtf(out, digest);
    }

    public static PartyRecord read(DataInput in) throws IOException {
        PartyRecord record = new PartyRecord();
        record.partyId = RoomNode.readUtf(in);
        record.floorId = RoomNode.readUtf(in);
        record.checkpointFloorId = RoomNode.readUtf(in);
        record.checkpointX = in.readInt();
        record.checkpointY = in.readInt();
        record.checkpointZ = in.readInt();
        record.surfaceRecoveryFloorId = RoomNode.readUtf(in);
        record.surfaceX = in.readInt();
        record.surfaceY = in.readInt();
        record.surfaceZ = in.readInt();
        int count = in.readInt();
        for (int i = 0; i < count; i++) {
            record.members.add(RoomNode.readUtf(in));
        }
        record.transitionState = RoomNode.readUtf(in);
        record.transitionDeadline = in.readLong();
        record.digest = RoomNode.readUtf(in);
        return record;
    }
}
