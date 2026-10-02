package com.fadedmods.fadeddepths.plan;

import com.fadedmods.fadeddepths.FadedDepths;

import java.io.DataInput;
import java.io.DataOutput;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;

public final class FloorPlan {
    public String floorId = "";
    public FloorKind kind = FloorKind.DUNGEON;
    public int depth;
    public long seed;
    public int generatorVersion = FadedDepths.GENERATOR_VERSION;
    public String moduleSetDigest = "";
    public int originX;
    public int originY;
    public int originZ = FadedDepths.UNDERGROUND_Z;
    public int width;
    public int height;
    public int cellX;
    public int cellY;
    public String wallSetId = "grey";
    public String floorSetId = "interior";
    public final List<RoomNode> rooms = new ArrayList<>();
    public final List<Cut> cuts = new ArrayList<>();
    public final List<Connector> connectors = new ArrayList<>();
    public final List<TileOp> tiles = new ArrayList<>();
    public final List<ZoneMark> lootZones = new ArrayList<>();
    public final List<ZoneMark> encounterZones = new ArrayList<>();
    public final List<TransitionMark> transitions = new ArrayList<>();
    public final List<String> objectives = new ArrayList<>();
    public int entranceRoomId = -1;
    public int exitRoomId = -1;
    public String parentFloorId = "";
    public String childFloorId = "";
    /** Derived from depth; not part of the baked binary. */
    public String themeId = "";
    public boolean danger;
    public boolean rest;

    public RoomNode roomById(int id) {
        for (RoomNode room : rooms) {
            if (room.id == id) {
                return room;
            }
        }
        return null;
    }

    public RoomNode roomAt(int x, int y) {
        for (RoomNode room : rooms) {
            if (room.contains(x, y)) {
                return room;
            }
        }
        return null;
    }

    public TransitionMark entrance() {
        for (TransitionMark mark : transitions) {
            if ("entrance".equals(mark.kind) || mark.targetDepthDelta < 0) {
                return mark;
            }
        }
        return transitions.isEmpty() ? null : transitions.get(0);
    }

    public TransitionMark deeperExit() {
        for (TransitionMark mark : transitions) {
            if (mark.targetDepthDelta > 0) {
                return mark;
            }
        }
        return null;
    }

    public String digest() {
        StringBuilder builder = new StringBuilder(256);
        builder.append(floorId).append('|')
                .append(kind).append('|')
                .append(depth).append('|')
                .append(seed).append('|')
                .append(generatorVersion).append('|')
                .append(moduleSetDigest).append('|')
                .append(originX).append(',').append(originY).append(',').append(originZ).append('|')
                .append(width).append('x').append(height).append('|')
                .append(tiles.size()).append('|')
                .append(rooms.size());
        for (RoomNode room : rooms) {
            builder.append('#').append(room.id).append(':')
                    .append(room.x0).append(',').append(room.y0).append('-')
                    .append(room.x1).append(',').append(room.y1).append(':')
                    .append(room.role);
        }
        for (TransitionMark mark : transitions) {
            builder.append('T').append(mark.id).append('@').append(mark.x).append(',').append(mark.y);
        }
        if (generatorVersion >= 3) {
            for (TileOp tile : tiles) {
                builder.append('|').append(tile.x).append(',').append(tile.y).append(',').append(tile.z)
                        .append(':').append(tile.kind).append(':').append(tile.sprite).append(':').append(tile.role);
            }
            for (TransitionMark mark : transitions) builder.append('|').append(mark.z).append(':').append(mark.targetDepthDelta);
        }
        return FadedDepths.sha256Hex(builder.toString());
    }

    public void write(DataOutput out) throws IOException {
        RoomNode.writeUtf(out, floorId);
        RoomNode.writeUtf(out, kind.name());
        out.writeInt(depth);
        out.writeLong(seed);
        out.writeInt(generatorVersion);
        RoomNode.writeUtf(out, moduleSetDigest);
        out.writeInt(originX);
        out.writeInt(originY);
        out.writeInt(originZ);
        out.writeInt(width);
        out.writeInt(height);
        out.writeInt(cellX);
        out.writeInt(cellY);
        RoomNode.writeUtf(out, wallSetId);
        RoomNode.writeUtf(out, floorSetId);
        writeList(out, rooms, RoomNode::write);
        writeList(out, cuts, Cut::write);
        writeList(out, connectors, Connector::write);
        writeList(out, tiles, TileOp::write);
        writeList(out, lootZones, ZoneMark::write);
        writeList(out, encounterZones, ZoneMark::write);
        writeList(out, transitions, TransitionMark::write);
        out.writeInt(objectives.size());
        for (String objective : objectives) {
            RoomNode.writeUtf(out, objective);
        }
        out.writeInt(entranceRoomId);
        out.writeInt(exitRoomId);
        RoomNode.writeUtf(out, parentFloorId);
        RoomNode.writeUtf(out, childFloorId);
    }

    public static FloorPlan read(DataInput in) throws IOException {
        FloorPlan plan = new FloorPlan();
        plan.floorId = RoomNode.readUtf(in);
        plan.kind = FloorKind.from(RoomNode.readUtf(in));
        plan.depth = in.readInt();
        plan.seed = in.readLong();
        plan.generatorVersion = in.readInt();
        plan.moduleSetDigest = RoomNode.readUtf(in);
        plan.originX = in.readInt();
        plan.originY = in.readInt();
        plan.originZ = in.readInt();
        plan.width = in.readInt();
        plan.height = in.readInt();
        plan.cellX = in.readInt();
        plan.cellY = in.readInt();
        plan.wallSetId = RoomNode.readUtf(in);
        plan.floorSetId = RoomNode.readUtf(in);
        readList(in, plan.rooms, RoomNode::read);
        readList(in, plan.cuts, Cut::read);
        readList(in, plan.connectors, Connector::read);
        readList(in, plan.tiles, TileOp::read);
        readList(in, plan.lootZones, ZoneMark::read);
        readList(in, plan.encounterZones, ZoneMark::read);
        readList(in, plan.transitions, TransitionMark::read);
        int objectiveCount = in.readInt();
        for (int i = 0; i < objectiveCount; i++) {
            plan.objectives.add(RoomNode.readUtf(in));
        }
        plan.entranceRoomId = in.readInt();
        plan.exitRoomId = in.readInt();
        plan.parentFloorId = RoomNode.readUtf(in);
        plan.childFloorId = RoomNode.readUtf(in);
        com.fadedmods.fadeddepths.dungeon.FloorTheme theme =
                com.fadedmods.fadeddepths.dungeon.FloorCatalog.themeFor(plan.depth, plan.kind);
        plan.themeId = theme.id;
        plan.danger = com.fadedmods.fadeddepths.dungeon.FloorCatalog.isDanger(plan.depth);
        plan.rest = com.fadedmods.fadeddepths.dungeon.FloorCatalog.isRest(plan.depth);
        return plan;
    }

    @FunctionalInterface
    private interface Writer<T> {
        void write(T value, DataOutput out) throws IOException;
    }

    @FunctionalInterface
    private interface Reader<T> {
        T read(DataInput in) throws IOException;
    }

    private static <T> void writeList(DataOutput out, List<T> list, Writer<T> writer) throws IOException {
        out.writeInt(list.size());
        for (T item : list) {
            writer.write(item, out);
        }
    }

    private static <T> void readList(DataInput in, List<T> list, Reader<T> reader) throws IOException {
        int count = in.readInt();
        for (int i = 0; i < count; i++) {
            list.add(reader.read(in));
        }
    }
}
