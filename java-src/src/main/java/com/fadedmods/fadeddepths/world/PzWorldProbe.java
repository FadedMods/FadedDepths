package com.fadedmods.fadeddepths.world;

import com.fadedmods.fadeddepths.place.WorldProbe;

import zombie.characters.IsoPlayer;
import zombie.iso.IsoChunk;
import zombie.iso.IsoGridSquare;
import zombie.iso.IsoMetaGrid;
import zombie.iso.IsoWorld;
import zombie.iso.areas.IsoRoom;
import zombie.network.GameClient;
import zombie.vehicles.BaseVehicle;

public final class PzWorldProbe implements WorldProbe {
    @Override
    public boolean chunkExplored(int chunkX, int chunkY) {
        IsoWorld world = IsoWorld.instance;
        if (world == null || world.getMetaGrid() == null) {
            return false;
        }
        IsoMetaGrid meta = world.getMetaGrid();
        var room = meta.getRoomAt(chunkX * 8, chunkY * 8, 0);
        if (room != null && room.isExplored()) {
            return true;
        }
        var building = meta.getBuildingAt(chunkX * 8, chunkY * 8);
        return building != null && building.isHasBeenVisited();
    }

    @Override
    public boolean chunkLoaded(int chunkX, int chunkY) {
        IsoWorld world = IsoWorld.instance;
        if (world == null || world.getCell() == null) {
            return false;
        }
        IsoChunk chunk = world.getCell().getChunk(chunkX, chunkY);
        return chunk != null && chunk.loaded;
    }

    @Override
    public boolean occupiedByPlayer(int x, int y, int z, int w, int h) {
        var players = IsoPlayer.players;
        if (players == null) {
            return false;
        }
        for (IsoPlayer player : players) {
            if (player == null) {
                continue;
            }
            int px = (int) player.getX();
            int py = (int) player.getY();
            if (px >= x && px < x + w && py >= y && py < y + h) {
                return true;
            }
        }
        return false;
    }

    @Override
    public boolean occupiedByVehicle(int x, int y, int z, int w, int h) {
        IsoWorld world = IsoWorld.instance;
        if (world == null || world.getCell() == null) {
            return false;
        }
        int cx0 = Math.floorDiv(x, 8);
        int cy0 = Math.floorDiv(y, 8);
        int cx1 = Math.floorDiv(x + w - 1, 8);
        int cy1 = Math.floorDiv(y + h - 1, 8);
        for (int cx = cx0; cx <= cx1; cx++) {
            for (int cy = cy0; cy <= cy1; cy++) {
                IsoChunk chunk = world.getCell().getChunk(cx, cy);
                if (chunk == null || chunk.vehicles == null) {
                    continue;
                }
                for (BaseVehicle vehicle : chunk.vehicles) {
                    if (vehicle == null) {
                        continue;
                    }
                    int vx = (int) vehicle.getX();
                    int vy = (int) vehicle.getY();
                    if (vx >= x && vx < x + w && vy >= y && vy < y + h) {
                        return true;
                    }
                }
            }
        }
        return false;
    }

    @Override
    public boolean hasConstruction(int x, int y, int z, int w, int h) {
        IsoWorld world = IsoWorld.instance;
        if (world == null || world.getCell() == null) {
            return false;
        }
        for (int ix = x; ix < x + w; ix += 4) {
            for (int iy = y; iy < y + h; iy += 4) {
                IsoGridSquare square = world.getCell().getGridSquare(ix, iy, 0);
                if (square == null) {
                    continue;
                }
                IsoRoom room = square.getRoom();
                if (room != null && room.def != null && room.def.isUserDefined()) {
                    continue;
                }
                var objects = SquareObjects.of(square);
                if (objects != null && objects.size() > 4) {
                    return true;
                }
            }
        }
        return false;
    }

    @Override
    public boolean claimed(int x, int y, int z, int w, int h) {
        return false;
    }

    @Override
    public boolean mapConflict(int cellX, int cellY) {
        return cellHasMapData(cellX, cellY);
    }

    @Override
    public boolean cellHasMapData(int cellX, int cellY) {
        if (MapOccupancy.isReservedByKnownMaps(cellX, cellY)) {
            return true;
        }
        IsoWorld world = IsoWorld.instance;
        if (world == null || world.getMetaGrid() == null) {
            return false;
        }
        IsoMetaGrid meta = world.getMetaGrid();
        if (cellX < meta.getMinX() || cellY < meta.getMinY()
                || cellX > meta.getMaxX() || cellY > meta.getMaxY()) return true;
        try {
            Object presence = meta.hasCellData(cellX, cellY);
            return MapOccupancy.presenceOwnsCell(String.valueOf(presence));
        } catch (RuntimeException ignored) {
            return true; // Unknown native occupancy is unsafe for a new allocation.
        }
    }

    @Override
    public boolean unsafeWorldState(int x, int y, int z, int w, int h) {
        return GameClient.client;
    }
}
