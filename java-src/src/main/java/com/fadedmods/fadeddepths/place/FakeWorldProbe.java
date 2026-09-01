package com.fadedmods.fadeddepths.place;

import java.util.HashSet;
import java.util.Set;

public final class FakeWorldProbe implements WorldProbe {
    public final Set<String> explored = new HashSet<>();
    public final Set<String> loaded = new HashSet<>();
    public boolean players;
    public boolean vehicles;
    public boolean construction;
    public boolean claimed;
    public boolean mapConflict;
    public boolean unsafe;

    @Override
    public boolean chunkExplored(int chunkX, int chunkY) {
        return explored.contains(chunkX + ":" + chunkY);
    }

    @Override
    public boolean chunkLoaded(int chunkX, int chunkY) {
        return loaded.contains(chunkX + ":" + chunkY);
    }

    @Override
    public boolean occupiedByPlayer(int x, int y, int z, int w, int h) {
        return players;
    }

    @Override
    public boolean occupiedByVehicle(int x, int y, int z, int w, int h) {
        return vehicles;
    }

    @Override
    public boolean hasConstruction(int x, int y, int z, int w, int h) {
        return construction;
    }

    @Override
    public boolean claimed(int x, int y, int z, int w, int h) {
        return claimed;
    }

    @Override
    public boolean mapConflict(int cellX, int cellY) {
        return mapConflict || cellHasMapData(cellX, cellY);
    }

    @Override
    public boolean cellHasMapData(int cellX, int cellY) {
        return com.fadedmods.fadeddepths.world.MapOccupancy.isReservedByKnownMaps(cellX, cellY);
    }

    @Override
    public boolean unsafeWorldState(int x, int y, int z, int w, int h) {
        return unsafe;
    }
}
