package com.fadedmods.fadeddepths.world;

import com.fadedmods.fadeddepths.persist.FloorRecord;
import com.fadedmods.fadeddepths.plan.TileKind;
import com.fadedmods.fadeddepths.plan.TileOp;

import zombie.characters.IsoPlayer;
import zombie.iso.IsoCell;
import zombie.iso.IsoGridSquare;
import zombie.iso.IsoObject;
import zombie.iso.IsoWorld;
import zombie.iso.objects.IsoThumpable;
import zombie.network.GameClient;
import zombie.network.GameServer;

/**
 * Applies a baked floor plan through Build 42 square, lighting, and meta-grid APIs.
 * Square writes are the geometry layer; RoomDef/BuildingDef are attached afterwards.
 */
public final class NativeCommitter {
    private NativeCommitter() {}

    public static boolean isAuthority() {
        return !GameClient.client;
    }

    public static void applyTile(TileOp op) {
        IsoWorld world = IsoWorld.instance;
        if (world == null) {
            throw new IllegalStateException("IsoWorld is not ready");
        }
        IsoCell cell = world.getCell();
        if (cell == null) {
            throw new IllegalStateException("IsoCell is not ready");
        }
        IsoGridSquare square = getOrCreateSquare(cell, op.x, op.y, op.z);
        if (square == null) {
            throw new IllegalStateException("square unavailable " + op.x + "," + op.y + "," + op.z);
        }
        switch (op.kind) {
            case UNDERGROUND_FILL -> square.addUndergroundBlock(op.sprite);
            case FLOOR -> square.addFloor(op.sprite);
            case WALL_W, WALL_N, CORNER, DOOR_W, DOOR_N, WINDOW_W, WINDOW_N, OBJECT, CONTAINER, STAIR, TRACK, LIGHT, UTILITY ->
                    addNamedObject(square, op);
        }
        square.RecalcAllWithNeighbours(true);
        if (GameServer.server) {
            IsoObject last = lastObject(square);
            if (last != null) {
                last.transmitCompleteItemToClients();
            }
        }
    }

    public static void finishChunk(int worldX, int worldY) {
        IsoWorld world = IsoWorld.instance;
        if (world == null || world.getCell() == null) {
            return;
        }
        var chunk = world.getCell().getChunkForGridSquare(worldX, worldY, 0);
        if (chunk != null) {
            chunk.updateBuildings();
            chunk.checkLightingLater_AllPlayers_AllLevels();
        }
    }

    public static void teleport(IsoPlayer player, float x, float y, float z) {
        if (player == null) {
            return;
        }
        if (GameServer.server) {
            GameServer.sendTeleport(player, x, y, z);
        }
        player.setX(x);
        player.setY(y);
        player.setZ(z);
        player.setLastX(x);
        player.setLastY(y);
        player.setLastZ(z);
    }

    public static void forceLoad(FloorRecord record) {
        IsoWorld world = IsoWorld.instance;
        if (world == null || world.getCell() == null || record == null) {
            return;
        }
        var map = world.getCell().getChunkMap(0);
        if (map == null) {
            return;
        }
        int cx0 = Math.floorDiv(record.originX, 8);
        int cy0 = Math.floorDiv(record.originY, 8);
        int cx1 = Math.floorDiv(record.originX + record.width - 1, 8);
        int cy1 = Math.floorDiv(record.originY + record.height - 1, 8);
        for (int cx = cx0; cx <= cx1; cx++) {
            for (int cy = cy0; cy <= cy1; cy++) {
                map.LoadChunk(cx, cy, cx, cy);
            }
        }
    }

    private static IsoGridSquare getOrCreateSquare(IsoCell cell, int x, int y, int z) {
        IsoGridSquare square = cell.getGridSquare(x, y, z);
        if (square != null) {
            return square;
        }
        IsoGridSquare created = new IsoGridSquare(cell, null, x, y, z);
        return cell.ConnectNewSquare(created, false);
    }

    private static void addNamedObject(IsoGridSquare square, TileOp op) {
        IsoObject object;
        if (op.kind == TileKind.DOOR_W || op.kind == TileKind.DOOR_N || op.kind == TileKind.WALL_W
                || op.kind == TileKind.WALL_N) {
            object = new IsoThumpable(square.getCell(), square, op.sprite, op.kind.isNorthWallFamily(), null);
        } else {
            object = IsoObject.getNew(square, op.sprite, op.name, false);
        }
        if (object == null) {
            square.addTileObject(op.sprite);
            return;
        }
        if (op.name != null && !op.name.isBlank()) {
            object.setName(op.name);
        }
        var modData = object.getModData();
        if (modData != null) {
            modData.rawset("FadedDepths", Boolean.TRUE);
            modData.rawset("FadedDepths.kind", op.kind.name());
            if (op.role != null && !op.role.isBlank()) {
                modData.rawset("FadedDepths.role", op.role);
            }
        }
        square.AddTileObject(object);
        object.addToWorld();
    }

    private static IsoObject lastObject(IsoGridSquare square) {
        var objects = square.getObjects();
        if (objects == null || objects.isEmpty()) {
            return null;
        }
        return objects.get(objects.size() - 1);
    }
}
