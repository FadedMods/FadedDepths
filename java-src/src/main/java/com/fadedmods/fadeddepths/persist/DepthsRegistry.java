package com.fadedmods.fadeddepths.persist;

import com.fadedmods.fadeddepths.FadedDepths;
import com.fadedmods.fadeddepths.place.PlacementMode;
import com.fadedmods.fadeddepths.plan.FloorKind;
import com.fadedmods.fadeddepths.plan.RoomNode;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.IOException;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public final class DepthsRegistry {
    public int schemaVersion = FadedDepths.SCHEMA_VERSION;
    public int generatorVersion = FadedDepths.GENERATOR_VERSION;
    public String moduleSetDigest = "";
    public long worldSeed;
    public String worldId = "";
    public PlacementMode placementMode = PlacementMode.SAFE_INSTANCE;
    public boolean restartRequired;
    public boolean firstBootComplete;
    public boolean dungeonEnabled = true;
    public boolean stationEnabled = true;
    public boolean nativeStationPlaced;
    public boolean entrancesDisabled;
    public int surfaceEntranceX = FadedDepths.LOUISVILLE_STATION_X;
    public int surfaceEntranceY = FadedDepths.LOUISVILLE_STATION_Y;
    public int surfaceEntranceZ;
    public int recoveryX = FadedDepths.LOUISVILLE_STATION_X;
    public int recoveryY = FadedDepths.LOUISVILLE_STATION_Y;
    public int recoveryZ;
    public int nextInstanceIndex;
    public String failClosedReason = "";
    public int maxDepth = FadedDepths.DEFAULT_MAX_DEPTH;
    public int expeditionCounter = 1;
    public final Map<String, FloorRecord> floors = new LinkedHashMap<>();
    public final Map<String, PartyRecord> parties = new LinkedHashMap<>();
    public final Map<String, String> playerCheckpoints = new LinkedHashMap<>();
    public final Map<String, PlayerProgress> progress = new LinkedHashMap<>();
    public final List<MigrationEntry> migrations = new ArrayList<>();
    /** Schema 3 extension: player -> saved floor/room keys. Never resets on a new descent. */
    public final Map<String, java.util.Set<String>> exploredRooms = new LinkedHashMap<>();

    public FloorRecord floor(String id) {
        return floors.get(id);
    }

    public FloorRecord requireFloor(String id) {
        FloorRecord record = floors.get(id);
        if (record == null) {
            throw new IllegalStateException("unknown floor " + id);
        }
        return record;
    }

    public FloorRecord putFloor(FloorRecord record) {
        floors.put(record.floorId, record);
        return record;
    }

    public PartyRecord partyForPlayer(String username) {
        for (PartyRecord party : parties.values()) {
            if (party.members.contains(username)) {
                return party;
            }
        }
        return null;
    }

    public FloorRecord stationFloor() {
        for (FloorRecord record : floors.values()) {
            if (record.kind == FloorKind.STATION) {
                return record;
            }
        }
        return null;
    }

    public int activeFloorCount() {
        int count = 0;
        for (FloorRecord record : floors.values()) {
            if (record.state == FloorState.ACTIVE || record.occupancy > 0) {
                count++;
            }
        }
        return count;
    }

    public PlayerProgress progressFor(String username) {
        String key = username == null || username.isBlank() ? "player" : username;
        return progress.computeIfAbsent(key, id -> {
            PlayerProgress created = new PlayerProgress();
            created.username = id;
            created.runId = Math.max(1, expeditionCounter);
            return created;
        });
    }

    public FloorRecord floorAtWorld(int tileX, int tileY) {
        for (FloorRecord record : floors.values()) {
            if (!record.geometryFrozen() && record.plan == null) {
                continue;
            }
            int x0 = record.originX;
            int y0 = record.originY;
            int x1 = record.originX + Math.max(1, record.width) - 1;
            int y1 = record.originY + Math.max(1, record.height) - 1;
            if (tileX >= x0 && tileX <= x1 && tileY >= y0 && tileY <= y1) {
                return record;
            }
        }
        return null;
    }

    public FloorRecord dungeonStart() {
        FloorRecord station = stationFloor();
        if (station != null && station.plan != null) {
            return station;
        }
        FloorRecord first = floor("dungeon-1");
        if (first != null && first.plan != null) {
            return first;
        }
        for (FloorRecord record : floors.values()) {
            if (record.kind == FloorKind.DUNGEON && record.depth == 1 && record.plan != null) {
                return record;
            }
        }
        return station;
    }

    public FloorRecord floorAtChunk(int chunkX, int chunkY) {
        String key = chunkX + ":" + chunkY;
        for (FloorRecord record : floors.values()) {
            if (record.geometryFrozen() && record.occupiedChunks().contains(key)) {
                return record;
            }
        }
        return null;
    }

    public void failClosed(String reason) {
        this.failClosedReason = reason;
    }

    public byte[] toBytes() {
        try {
            ByteArrayOutputStream buffer = new ByteArrayOutputStream();
            DataOutputStream out = new DataOutputStream(buffer);
            out.writeInt(FadedDepths.MAGIC);
            out.writeInt(schemaVersion);
            out.writeInt(generatorVersion);
            RoomNode.writeUtf(out, moduleSetDigest);
            out.writeLong(worldSeed);
            RoomNode.writeUtf(out, worldId);
            RoomNode.writeUtf(out, placementMode.name());
            out.writeBoolean(restartRequired);
            out.writeBoolean(firstBootComplete);
            out.writeBoolean(dungeonEnabled);
            out.writeBoolean(stationEnabled);
            out.writeBoolean(nativeStationPlaced);
            out.writeBoolean(entrancesDisabled);
            out.writeInt(surfaceEntranceX);
            out.writeInt(surfaceEntranceY);
            out.writeInt(surfaceEntranceZ);
            out.writeInt(recoveryX);
            out.writeInt(recoveryY);
            out.writeInt(recoveryZ);
            out.writeInt(nextInstanceIndex);
            RoomNode.writeUtf(out, failClosedReason);
            out.writeInt(floors.size());
            for (FloorRecord record : floors.values()) {
                record.write(out);
            }
            out.writeInt(parties.size());
            for (PartyRecord record : parties.values()) {
                record.write(out);
            }
            out.writeInt(playerCheckpoints.size());
            for (Map.Entry<String, String> entry : playerCheckpoints.entrySet()) {
                RoomNode.writeUtf(out, entry.getKey());
                RoomNode.writeUtf(out, entry.getValue());
            }
            out.writeInt(migrations.size());
            for (MigrationEntry entry : migrations) {
                entry.write(out);
            }
            out.writeInt(maxDepth);
            out.writeInt(expeditionCounter);
            out.writeInt(progress.size());
            for (PlayerProgress entry : progress.values()) {
                entry.write(out);
            }
            if (schemaVersion >= 3) {
                out.writeInt(exploredRooms.size());
                for (var entry : exploredRooms.entrySet()) {
                    RoomNode.writeUtf(out, entry.getKey());
                    out.writeInt(entry.getValue().size());
                    for (String key : entry.getValue()) RoomNode.writeUtf(out, key);
                }
            }
            out.flush();
            return buffer.toByteArray();
        } catch (IOException failure) {
            throw new IllegalStateException("registry encode failed", failure);
        }
    }

    public static DepthsRegistry fromBytes(byte[] data) {
        try {
            DataInputStream in = new DataInputStream(new ByteArrayInputStream(data));
            int magic = in.readInt();
            if (magic != FadedDepths.MAGIC) {
                throw new IOException("not a faded_depths.bin file");
            }
            int schema = in.readInt();
            if (schema < 1 || schema > FadedDepths.SCHEMA_VERSION) throw new IOException("unsupported registry schema " + schema);
            DepthsRegistry registry = new DepthsRegistry();
            registry.schemaVersion = schema;
            registry.generatorVersion = in.readInt();
            registry.moduleSetDigest = RoomNode.readUtf(in);
            registry.worldSeed = in.readLong();
            registry.worldId = RoomNode.readUtf(in);
            registry.placementMode = PlacementMode.from(RoomNode.readUtf(in));
            registry.restartRequired = in.readBoolean();
            registry.firstBootComplete = in.readBoolean();
            registry.dungeonEnabled = in.readBoolean();
            registry.stationEnabled = in.readBoolean();
            registry.nativeStationPlaced = in.readBoolean();
            registry.entrancesDisabled = in.readBoolean();
            registry.surfaceEntranceX = in.readInt();
            registry.surfaceEntranceY = in.readInt();
            registry.surfaceEntranceZ = in.readInt();
            registry.recoveryX = in.readInt();
            registry.recoveryY = in.readInt();
            registry.recoveryZ = in.readInt();
            registry.nextInstanceIndex = in.readInt();
            registry.failClosedReason = RoomNode.readUtf(in);
            int floorCount = in.readInt();
            for (int i = 0; i < floorCount; i++) {
                FloorRecord record = FloorRecord.read(in);
                registry.floors.put(record.floorId, record);
            }
            int partyCount = in.readInt();
            for (int i = 0; i < partyCount; i++) {
                PartyRecord record = PartyRecord.read(in);
                registry.parties.put(record.partyId, record);
            }
            int checkpointCount = in.readInt();
            for (int i = 0; i < checkpointCount; i++) {
                registry.playerCheckpoints.put(RoomNode.readUtf(in), RoomNode.readUtf(in));
            }
            int migrationCount = in.readInt();
            for (int i = 0; i < migrationCount; i++) {
                registry.migrations.add(MigrationEntry.read(in));
            }
            if (schema >= 2) {
                registry.maxDepth = in.readInt();
                registry.expeditionCounter = in.readInt();
                int progressCount = in.readInt();
                for (int i = 0; i < progressCount; i++) {
                    PlayerProgress entry = PlayerProgress.read(in);
                    registry.progress.put(entry.username, entry);
                }
            }
            if (schema >= 3) {
                int players = boundedCount(in.readInt());
                for (int i = 0; i < players; i++) {
                    String username = RoomNode.readUtf(in);
                    int rooms = boundedCount(in.readInt());
                    var keys = new java.util.LinkedHashSet<String>();
                    for (int j = 0; j < rooms; j++) keys.add(RoomNode.readUtf(in));
                    registry.exploredRooms.put(username, keys);
                }
            }
            if (schema < FadedDepths.SCHEMA_VERSION) {
                registry.migrateForward(schema);
            }
            if (schema > FadedDepths.SCHEMA_VERSION) {
                throw new IOException("registry schema " + schema + " is newer than " + FadedDepths.SCHEMA_VERSION);
            }
            return registry;
        } catch (IOException failure) {
            throw new IllegalStateException("registry decode failed", failure);
        }
    }

    public void migrateForward(int fromSchema) {
        if (maxDepth < 8) {
            maxDepth = FadedDepths.DEFAULT_MAX_DEPTH;
        }
        if (expeditionCounter < 1) {
            expeditionCounter = 1;
        }
        migrations.add(new MigrationEntry(System.currentTimeMillis(), fromSchema,
                FadedDepths.SCHEMA_VERSION, "forward schema migration", true));
        schemaVersion = FadedDepths.SCHEMA_VERSION;
    }

    private static int boundedCount(int count) throws IOException {
        if (count < 0 || count > 1_000_000) throw new IOException("invalid registry collection size " + count);
        return count;
    }
}
