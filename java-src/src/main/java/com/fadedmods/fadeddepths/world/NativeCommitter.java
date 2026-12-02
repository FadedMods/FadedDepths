package com.fadedmods.fadeddepths.world;

import com.fadedmods.fadeddepths.persist.FloorRecord;
import com.fadedmods.fadeddepths.plan.TileKind;
import com.fadedmods.fadeddepths.plan.TileOp;

import java.lang.invoke.MethodHandle;
import java.lang.invoke.MethodHandles;
import java.lang.invoke.MethodType;

import zombie.characters.IsoPlayer;
import zombie.iso.IsoCell;
import zombie.iso.IsoChunk;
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
    private static final MethodHandle UPDATE_LEGACY_BUILDINGS = resolveLegacyBuildingUpdate();

    private NativeCommitter() {}

    private static MethodHandle resolveLegacyBuildingUpdate() {
        try {
            return MethodHandles.publicLookup().findVirtual(
                    IsoChunk.class, "updateBuildings", MethodType.methodType(void.class));
        } catch (NoSuchMethodException removed) {
            // B42.23 removed this call after it became a no-op in B42.22.2.
            return null;
        } catch (IllegalAccessException invalid) {
            throw new ExceptionInInitializerError(invalid);
        }
    }

    private static void updateLegacyBuildings(IsoChunk chunk) {
        if (UPDATE_LEGACY_BUILDINGS == null) {
            return;
        }
        try {
            UPDATE_LEGACY_BUILDINGS.invokeExact(chunk);
        } catch (RuntimeException | Error failure) {
            throw failure;
        } catch (Throwable failure) {
            throw new IllegalStateException("Could not finalize legacy building state", failure);
        }
    }

    public static boolean isAuthority() {
        return !GameClient.client;
    }

    public static boolean holdPlayerStreamWindow(zombie.characters.IsoGameCharacter character) {
        if (GameClient.client || GameServer.server || !(character instanceof IsoPlayer player)) return false;
        var plugin = com.fadedmods.fadeddepths.FadedDepthsPlugin.instance();
        if (plugin == null || !plugin.runtime().sandbox.enabled) return false;
        for (var session : plugin.runtime().transitions.values())
            if (!session.surface && session.members.contains(player.getUsername())
                    && session.state != com.fadedmods.fadeddepths.dungeon.TransitionState.ACTIVE
                    && session.state != com.fadedmods.fadeddepths.dungeon.TransitionState.FAILED) return true;
        return false;
    }

    public static void applyTile(TileOp op) {
        applyTile(op, true);
    }

    public static void applyTile(TileOp op, boolean recalc) {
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
        String stamp = op.kind + ":" + op.sprite + ":" + op.name + ":" + op.role;
        if (Boolean.TRUE.equals(square.getModData().rawget("FadedDepths.op:" + stamp))) return;
        try {
            switch (op.kind) {
                case UNDERGROUND_FILL -> square.addUndergroundBlock(op.sprite);
                case FLOOR -> square.addFloor(op.sprite);
                case WALL_W, WALL_N, CORNER, DOOR_W, DOOR_N, WINDOW_W, WINDOW_N, OBJECT, CONTAINER, STAIR, TRACK, LIGHT,
                        UTILITY, VEGETATION, DECOR -> addNamedObject(square, op);
            }
        } catch (RuntimeException failure) {
            if (op.kind != null && op.kind.optional()) {
                return;
            }
            throw failure;
        }
        square.getModData().rawset("FadedDepths.op:" + stamp, Boolean.TRUE);
        square.getChunk().flagForHotSave();
        if (recalc) {
            square.RecalcAllWithNeighbours(true);
        }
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
            var plugin = com.fadedmods.fadeddepths.FadedDepthsPlugin.instance();
            var record = plugin == null ? null : plugin.runtime().registry.floorAtChunk(chunk.wx, chunk.wy);
            if (record != null) {
                for (int x = worldX; x < worldX + 8; x++) for (int y = worldY; y < worldY + 8; y++) {
                    var square = world.getCell().getGridSquare(x, y, record.originZ);
                    if (square == null) continue;
                    var room = world.getMetaGrid().getRoomAt(x, y, record.originZ);
                    if (room != null) {
                        square.setRoomID(room.id);
                        room.getIsoRoom().addSquare(square);
                        square.associatedBuilding = room.getBuilding();
                    }
                    square.RecalcAllWithNeighbours(true);
                }
                NativeUnderground.applyChunkPower(record, worldX, worldY);
            }
            chunk.recalcNeighboursNow();
            chunk.doPathfind();
            updateLegacyBuildings(chunk);
            chunk.checkLightingLater_AllPlayers_AllLevels();
        }
    }

    public static void teleport(IsoPlayer player, float x, float y, float z) {
        teleportTyped(player, x, y, z);
    }

    /** Teleport used for floor transitions, hidden exits, and dungeon death-saves. */
    public static void teleportTyped(Object player, float x, float y, float z) {
        if (player == null) {
            return;
        }
        try {
            if (player instanceof IsoPlayer iso) {
                if (GameServer.server) {
                    GameServer.sendTeleport(iso, x, y, z);
                }
                iso.setX(x);
                iso.setY(y);
                iso.setZ(z);
                iso.setLastX(x);
                iso.setLastY(y);
                iso.setLastZ(z);
                return;
            }
            if (GameServer.server) {
                try {
                    GameServer.class.getMethod("sendTeleport", IsoPlayer.class, float.class, float.class, float.class)
                            .invoke(null, player, x, y, z);
                } catch (ReflectiveOperationException ignored) {
                    // SP
                }
            }
            player.getClass().getMethod("setX", float.class).invoke(player, x);
            player.getClass().getMethod("setY", float.class).invoke(player, y);
            player.getClass().getMethod("setZ", float.class).invoke(player, z);
            player.getClass().getMethod("setLastX", float.class).invoke(player, x);
            player.getClass().getMethod("setLastY", float.class).invoke(player, y);
            player.getClass().getMethod("setLastZ", float.class).invoke(player, z);
        } catch (ReflectiveOperationException ignored) {
            // fail closed without crashing the tick
        }
    }

    public static boolean forceLoad(FloorRecord record) {
        IsoWorld world = IsoWorld.instance;
        if (world == null || world.getCell() == null || record == null) {
            return false;
        }
        var meta = world.getMetaGrid();
        int cellX = Math.floorDiv(record.originX, 256), cellY = Math.floorDiv(record.originY, 256);
        if (meta == null || cellX < meta.getMinX() || cellY < meta.getMinY()
                || cellX > meta.getMaxX() || cellY > meta.getMaxY()) {
            throw new IllegalStateException("instance lies outside supported native world bounds");
        }
        int cx0 = Math.floorDiv(record.originX, 8);
        int cy0 = Math.floorDiv(record.originY, 8);
        int cx1 = Math.floorDiv(record.originX + record.width, 8);
        int cy1 = Math.floorDiv(record.originY + record.height, 8);
        if (GameServer.server) {
            var server = zombie.network.ServerMap.instance;
            if (server == null) return false;
            for (int sx = Math.floorDiv(record.originX, 64); sx <= Math.floorDiv(record.originX + record.width, 64); sx++)
                for (int sy = Math.floorDiv(record.originY, 64); sy <= Math.floorDiv(record.originY + record.height, 64); sy++)
                    server.importantAreaIn(sx, sy);
        } else {
            var map = world.getCell().getChunkMap(0);
            if (map == null) return false;
            // Chunk-map indexes are local to the player's streaming window.
            int centerX = Math.floorDiv(record.originX + record.width / 2, 8);
            int centerY = Math.floorDiv(record.originY + record.height / 2, 8);
            if (cx1 - cx0 + 1 > zombie.iso.IsoChunkMap.chunkGridWidth || cy1 - cy0 + 1 > zombie.iso.IsoChunkMap.chunkGridWidth)
                throw new IllegalStateException("native streaming window is too small for this saved floor");
            if (map.worldX != centerX || map.worldY != centerY) {
                map.Unload();
                map.setInitialPos(centerX, centerY);
            }
            for (int cx = cx0; cx <= cx1; cx++) for (int cy = cy0; cy <= cy1; cy++) {
                int lx = cx - map.getWorldXMin(), ly = cy - map.getWorldYMin();
                if (lx >= 0 && ly >= 0 && lx < zombie.iso.IsoChunkMap.chunkGridWidth && ly < zombie.iso.IsoChunkMap.chunkGridWidth) {
                    var present = map.getChunkCurrent(lx, ly);
                    if (present == null || present.wx != cx || present.wy != cy || !present.loaded) {
                        var requested = map.LoadChunkForLater(cx, cy, lx, ly);
                        if (requested != null && requested.loaded) map.setChunkDirect(requested, true);
                    }
                }
            }
        }
        for (int cx = cx0; cx <= cx1; cx++) {
            for (int cy = cy0; cy <= cy1; cy++) {
                var chunk = world.getCell().getChunkForGridSquare(cx * 8, cy * 8, 0);
                if (chunk == null || chunk.wx != cx || chunk.wy != cy || !chunk.loaded) return false;
            }
        }
        return true;
    }

    private static IsoGridSquare getOrCreateSquare(IsoCell cell, int x, int y, int z) {
        IsoGridSquare square = cell.getGridSquare(x, y, z);
        if (square != null) {
            return square;
        }
        // This native API attaches the square to the loaded server/SP chunk,
        // including negative-level storage, navigation and save ownership.
        return cell.createNewGridSquare(x, y, z, false);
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
            if (op.kind != null && op.kind.optional()) {
                try {
                    square.addTileObject(op.sprite);
                } catch (RuntimeException ignored) {
                    return;
                }
                return;
            }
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
            if (op.kind == TileKind.STAIR) {
                var plugin = com.fadedmods.fadeddepths.FadedDepthsPlugin.instance();
                var record = plugin == null ? null : plugin.runtime().registry.floorAtWorld(op.x, op.y);
                if (record != null && record.plan != null) for (var mark : record.plan.transitions) {
                    if (mark.id.equals(op.name)) {
                        modData.rawset("FadedDepths.delta", (double)mark.targetDepthDelta);
                        modData.rawset("FadedDepths.floorId", record.floorId);
                    }
                }
            }
        }
        square.AddTileObject(object);
        object.addToWorld();
    }

    private static IsoObject lastObject(IsoGridSquare square) {
        var objects = SquareObjects.of(square);
        if (objects == null || objects.isEmpty()) {
            return null;
        }
        return objects.get(objects.size() - 1);
    }
}
