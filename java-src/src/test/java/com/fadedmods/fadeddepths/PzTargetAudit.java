package com.fadedmods.fadeddepths;

import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.lang.reflect.Modifier;

/** Read-only game surface audit for every PZ API Faded Depths compiles against. */
public final class PzTargetAudit {
    public static void main(String[] args) throws Exception {
        require("1.1.3".equals(FadedDepths.VERSION), "plugin version");
        require(FadedDepths.SUPPORTED_BUILDS.contains("42.20.4"), "supported build 42.20.4");
        require(FadedDepths.SUPPORTED_BUILDS.contains("42.21.0"), "supported build 42.21.0");
        require(FadedDepths.SUPPORTED_BUILDS.contains("42.22.0"), "supported build 42.22.0");
        require(FadedDepths.SUPPORTED_BUILDS.contains("42.22.2"), "supported build 42.22.2");
        require(FadedDepths.SUPPORTED_BUILDS.contains("42.23.0"), "supported build 42.23.0 RC1");
        require(FadedDepths.PLUGIN_ID.equals("faded.fadeddepths"), "plugin id");

        Class<?> core = Class.forName("zombie.core.Core");
        Method version = core.getMethod("getVersionNumber");
        require(Modifier.isPublic(version.getModifiers()), "Core.getVersionNumber");

        Class<?> luaManager = Class.forName("zombie.Lua.LuaManager");
        publicStaticField(luaManager, "env");
        publicStaticField(luaManager, "caller");
        publicStaticField(luaManager, "thread");
        exact(luaManager, "RunLuaInternal", String.class, boolean.class);

        Class.forName("se.krka.kahlua.vm.KahluaTable").getMethod("rawget", Object.class);
        Class.forName("se.krka.kahlua.vm.KahluaTable").getMethod("rawset", Object.class, Object.class);
        Class.forName("se.krka.kahlua.vm.JavaFunction");
        Class.forName("se.krka.kahlua.vm.LuaCallFrame").getMethod("get", int.class);
        Class.forName("se.krka.kahlua.vm.LuaCallFrame").getMethod("push", Object.class);

        Class<?> basements = Class.forName("zombie.basements.Basements");
        exact(basements, "getInstance");
        exact(basements, "getAPIv1");
        exact(basements, "beforeLoadMetaGrid");
        exact(basements, "afterLoadMetaGrid");
        exact(basements, "parseBasementDefinitions");
        exact(basements, "onNewChunkLoaded", Class.forName("zombie.iso.IsoChunk"));
        Class.forName("zombie.basements.BasementDefinition");
        Class.forName("zombie.basements.BasementPlacement");
        Class.forName("zombie.basements.BasementSpawnLocation");
        Class<?> api = Class.forName("zombie.basements.BasementsV1");
        exact(api, "addBasementDefinitions", String.class, Class.forName("se.krka.kahlua.vm.KahluaTable"));
        exact(api, "addAccessDefinitions", String.class, Class.forName("se.krka.kahlua.vm.KahluaTable"));
        exact(api, "addSpawnLocations", String.class, Class.forName("se.krka.kahlua.vm.KahluaTable"));

        Class<?> mapFile = Class.forName("zombie.iso.NewMapBinaryFile");
        exact(mapFile, "loadHeader", String.class);
        exact(mapFile, "SpawnBasement", String.class, int.class, int.class);
        exact(mapFile, "SpawnBasementInChunk", Class.forName("zombie.iso.IsoChunk"),
                String.class, int.class, int.class, int.class);

        Class<?> chunk = Class.forName("zombie.iso.IsoChunk");
        exact(chunk, "loadInMainThread");
        publicField(chunk, "wx");
        publicField(chunk, "wy");
        exact(chunk, "checkLightingLater_AllPlayers_AllLevels");

        Class<?> square = Class.forName("zombie.iso.IsoGridSquare");
        exact(square, "addFloor", String.class);
        exact(square, "addUndergroundBlock", String.class);
        exact(square, "AddTileObject", Class.forName("zombie.iso.IsoObject"));
        exact(square, "RecalcAllWithNeighbours", boolean.class);
        exact(square, "setHaveElectricity", boolean.class);

        Class<?> object = Class.forName("zombie.iso.IsoObject");
        exact(object, "getNew", Class.forName("zombie.iso.IsoGridSquare"),
                String.class, String.class, boolean.class);
        exact(object, "transmitCompleteItemToClients");
        exact(object, "getModData");

        Class<?> cell = Class.forName("zombie.iso.IsoCell");
        exact(cell, "ConnectNewSquare", Class.forName("zombie.iso.IsoGridSquare"), boolean.class);
        exact(cell, "getGridSquare", int.class, int.class, int.class);
        exact(cell, "getChunkMap", int.class);
        exact(cell, "createNewGridSquare", int.class, int.class, int.class, boolean.class);
        Class<?> chunkMap = Class.forName("zombie.iso.IsoChunkMap");
        exact(chunkMap, "ProcessChunkPos", Class.forName("zombie.characters.IsoGameCharacter"));
        exact(chunkMap, "LoadChunkForLater", int.class, int.class, int.class, int.class);
        exact(chunkMap, "setChunkDirect", Class.forName("zombie.iso.IsoChunk"), boolean.class);
        exact(chunkMap, "setInitialPos", int.class, int.class);
        exact(Class.forName("zombie.network.ServerMap", false, PzTargetAudit.class.getClassLoader()), "importantAreaIn", int.class, int.class);

        Class<?> meta = Class.forName("zombie.iso.IsoMetaGrid");
        exact(meta, "getCellOrCreate", int.class, int.class);
        exact(meta, "addZone", Class.forName("zombie.iso.zones.Zone"));
        Class<?> metaCell = Class.forName("zombie.iso.IsoMetaCell");
        exact(metaCell, "addRoom", Class.forName("zombie.iso.RoomDef"), int.class, int.class);

        Class.forName("zombie.iso.RoomDef");
        Class.forName("zombie.iso.BuildingDef");
        Class.forName("zombie.iso.LotHeader");
        Class.forName("zombie.iso.RoomDef$RoomRect");

        Class<?> zombies = Class.forName("zombie.VirtualZombieManager");
        publicStaticField(zombies, "instance");
        exact(zombies, "addZombiesToMap", int.class, Class.forName("zombie.iso.RoomDef"), boolean.class);

        Class<?> server = Class.forName("zombie.network.GameServer");
        exact(server, "sendTeleport", Class.forName("zombie.characters.IsoPlayer"),
                float.class, float.class, float.class);
        exact(server, "sendServerCommand", String.class, String.class,
                Class.forName("se.krka.kahlua.vm.KahluaTable"));

        Class<?> moving = Class.forName("zombie.iso.IsoMovingObject");
        exact(moving, "setX", float.class);
        exact(moving, "setY", float.class);
        exact(moving, "setZ", float.class);
        exact(moving, "setLastX", float.class);

        Class<?> character = Class.forName("zombie.characters.IsoGameCharacter");
        exact(character, "die");
        exact(character, "Kill", character);
        exact(character, "setHealth", float.class);
        exact(character, "isDead");
        exact(character, "getBodyDamage");
        exact(character, "isProtectedFromToxic", boolean.class);
        exact(character, "getPrimaryHandItem");
        Class<?> stats = Class.forName("zombie.characters.Stats");
        Class<?> stat = Class.forName("zombie.characters.CharacterStat");
        exact(stats, "get", stat);
        exact(stats, "set", stat, float.class);
        publicStaticField(stat, "FATIGUE");
        publicStaticField(stat, "POISON");
        exact(Class.forName("zombie.ZomboidFileSystem"), "getCurrentSaveDir");

        Class<?> player = Class.forName("zombie.characters.IsoPlayer");
        exact(player, "getUsername");
        exact(player, "getPlayers");
        exact(player, "getInstance");

        exact(server, "getPlayerByUserName", String.class);
        exact(server, "sendAddItemToContainer", Class.forName("zombie.inventory.ItemContainer"),
                Class.forName("zombie.inventory.InventoryItem"));

        Class.forName("zombie.inventory.InventoryItemFactory").getMethod("CreateItem", String.class);
        Class.forName("zombie.inventory.ItemContainer").getMethod("AddItem",
                Class.forName("zombie.inventory.InventoryItem"));
        exact(square, "AddWorldInventoryItem", String.class, float.class, float.class, float.class);

        Class.forName("zombie.characters.animals.IsoAnimal");
        Class.forName("zombie.characters.animals.AnimalDefinitions").getMethod("getDef", String.class);
        Class.forName("zombie.characters.BodyDamage.BodyDamage").getMethod("setOverallBodyHealth", float.class);

        System.out.println("FADED_DEPTHS_PZ_TARGET_AUDIT_OK plugin="
                + FadedDepths.VERSION + " pluginId=" + FadedDepths.PLUGIN_ID);
    }

    private static void exact(Class<?> type, String name, Class<?>... parameters) throws Exception {
        Method method;
        try {
            method = type.getMethod(name, parameters);
        } catch (NoSuchMethodException missing) {
            method = type.getDeclaredMethod(name, parameters);
        }
        require(method != null, type.getName() + "." + name);
    }

    private static void publicStaticField(Class<?> type, String name) throws Exception {
        Field field = type.getField(name);
        require(Modifier.isStatic(field.getModifiers()), type.getName() + "." + name + " static");
    }

    private static void publicField(Class<?> type, String name) throws Exception {
        Field field = type.getField(name);
        require(field != null, type.getName() + "." + name);
    }

    private static void require(boolean condition, String message) {
        if (!condition) {
            throw new IllegalStateException(message);
        }
    }
}
