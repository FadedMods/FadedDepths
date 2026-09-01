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
        IsoMetaCell cell = meta.getCellOrCreate(record.cellX, record.cellY);
        BuildingDef building = new BuildingDef(true);
        building.setUserDefined(true);
        building.id = FadedDepths.hashCodeSafe(record.floorId);
        for (RoomNode node : plan.rooms) {
            long roomId = FadedDepths.hashCodeSafe(record.floorId + ":" + node.id);
            RoomDef room = new RoomDef(roomId, node.roomDefName);
            room.level = plan.originZ;
            room.userDefined = true;
            room.rects.add(new RoomDef.RoomRect(node.x0, node.y0, node.width(), node.height()));
            room.CalculateBounds();
            room.setBuilding(building);
            building.rooms.add(room);
            cell.addRoom(room, record.cellX, record.cellY);
        }
        building.CalculateBounds(building.rooms);
        building.calculateMetaID(record.cellX, record.cellY);
        if (!cell.buildings.contains(building)) {
            cell.buildings.add(building);
        }
        if (!meta.getBuildings().contains(building)) {
            meta.getBuildings().add(building);
        }
        try {
            Zone zone = new Zone("FadedDepths_" + record.floorId, "FadedDepths",
                    record.originX, record.originY, record.originZ, record.width, record.height);
            meta.addZone(zone);
        } catch (RuntimeException ignored) {
            // zone construction is optional metadata
        }
        building.refreshSquares();
        return building;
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
        var rooms = world.getMetaGrid().getCellOrCreate(record.cellX, record.cellY).roomList;
        for (RoomDef room : rooms) {
            if (remaining <= 0) {
                break;
            }
            if (room.getName() == null) {
                continue;
            }
            int want = Math.min(remaining, Math.max(1, room.getArea() / 18));
            var created = VirtualZombieManager.instance.addZombiesToMap(want, room, false);
            int got = created == null ? 0 : created.size();
            spawned += got;
            remaining -= got;
        }
        return spawned;
    }
}
