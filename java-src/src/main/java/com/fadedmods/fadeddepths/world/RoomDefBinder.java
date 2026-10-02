package com.fadedmods.fadeddepths.world;

import com.fadedmods.fadeddepths.FadedDepths;
import com.fadedmods.fadeddepths.persist.FloorRecord;
import com.fadedmods.fadeddepths.plan.FloorPlan;
import com.fadedmods.fadeddepths.plan.RoomNode;

import zombie.VirtualZombieManager;
import zombie.iso.BuildingDef;
import zombie.iso.IsoMetaCell;
import zombie.iso.IsoMetaGrid;
import zombie.iso.IsoWorld;
import zombie.iso.RoomDef;
import zombie.iso.zones.Zone;

/** Attaches real RoomDef/BuildingDef metadata after geometry is committed. */
public final class RoomDefBinder {
    private RoomDefBinder() {}

    public static BuildingDef bind(FloorRecord record) {
        if (record == null || record.plan == null) {
            throw new IllegalStateException("cannot bind metadata without a validated plan");
        }
        IsoWorld world = IsoWorld.instance;
        if (world == null || world.getMetaGrid() == null) {
            throw new IllegalStateException("meta-grid is not ready");
        }
        FloorPlan plan = record.plan;
        IsoMetaGrid meta = world.getMetaGrid();
        int cellX = Math.floorDiv(record.originX, FadedDepths.CELL_SIZE_TILES);
        int cellY = Math.floorDiv(record.originY, FadedDepths.CELL_SIZE_TILES);
        IsoMetaCell cell = meta.getCellOrCreate(cellX - meta.getMinX(), cellY - meta.getMinY());
        long id = buildingId(record);
        BuildingDef building = null;
        for (BuildingDef existing : meta.getBuildings())
            if (existing.isUserDefined() && (existing.id == id || existing.id == FadedDepths.hashCodeSafe(record.floorId))) {
                building = existing; break;
            }
        if (building == null) { building = new BuildingDef(true); building.setUserDefined(true); }
        building.id = id;
        for (RoomNode node : plan.rooms) {
            long roomId = zombie.iso.RoomID.makeID(cellX, cellY, 1_000_000 + node.id);
            RoomDef room = cell.rooms.get(roomId);
            if (room == null) {
                room = new RoomDef(roomId, node.roomDefName);
                room.level = plan.originZ;
                room.userDefined = true;
                room.rects.add(new RoomDef.RoomRect(node.x0, node.y0, node.width(), node.height()));
                room.CalculateBounds();
                room.metaId = room.calculateMetaID(cellX, cellY);
                cell.rooms.put(room.id, room);
                cell.roomByMetaId.put(room.metaId, room);
                cell.roomList.add(room);
                // This API takes the tile origin of the meta cell, not its cell index.
                cell.addRoom(room, cellX * 256, cellY * 256);
            }
            room.setBuilding(building);
            if (!building.rooms.contains(room)) building.rooms.add(room);
        }
        // CalculateBounds clears its scratch argument: never pass building.rooms.
        building.CalculateBounds(new java.util.ArrayList<>());
        building.metaId = building.calculateMetaID(cellX, cellY);
        cell.buildingByMetaId.put(building.metaId, building);
        meta.addRoomsToAdjacentCells(building);
        if (!cell.buildings.contains(building)) cell.buildings.add(building);
        if (!meta.getBuildings().contains(building)) meta.getBuildings().add(building);
        if (building.zone == null) {
            try {
                Zone zone = new Zone("FadedDepths_" + record.floorId, "FadedDepths",
                        record.originX, record.originY, record.originZ, record.width, record.height);
                meta.addZone(zone);
                building.zone = zone;
            } catch (RuntimeException ignored) { /* optional zone metadata */ }
        }
        return building;
    }

    public static long buildingId(FloorRecord record) {
        return zombie.iso.BuildingID.makeID(Math.floorDiv(record.originX, 256), Math.floorDiv(record.originY, 256), 1_000_000);
    }

    public static int populate(FloorRecord record, int budget) {
        if (record == null || record.plan == null || VirtualZombieManager.instance == null) {
            return 0;
        }
        IsoWorld world = IsoWorld.instance;
        if (world == null || world.getMetaGrid() == null) {
            return 0;
        }
        int remaining = budget;
        int spawned = 0;
        var meta = world.getMetaGrid();
        var rooms = meta.getCellOrCreate(Math.floorDiv(record.originX, FadedDepths.CELL_SIZE_TILES) - meta.getMinX(),
                Math.floorDiv(record.originY, FadedDepths.CELL_SIZE_TILES) - meta.getMinY()).roomList;
        long buildingId = buildingId(record);
        for (RoomDef room : rooms) {
            if (remaining <= 0) {
                break;
            }
            if (room.getName() == null) {
                continue;
            }
            if (room.getBuilding() == null || room.getBuilding().id != buildingId) continue;
            int want = Math.min(remaining, Math.max(1, room.getArea() / 18));
            var created = VirtualZombieManager.instance.addZombiesToMap(want, room, false);
            int got = created == null ? 0 : created.size();
            spawned += got;
            remaining -= got;
        }
        return spawned;
    }
}
