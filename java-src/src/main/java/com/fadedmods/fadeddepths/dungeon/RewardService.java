package com.fadedmods.fadeddepths.dungeon;

import com.fadedmods.fadeddepths.persist.FloorRecord;
import com.fadedmods.fadeddepths.persist.PlayerProgress;
import com.fadedmods.fadeddepths.rng.DepthsRng;
import com.fadedmods.fadeddepths.world.PlayerLookup;

import java.util.ArrayList;
import java.util.List;

/**
 * Floor-clear rewards. Vanilla item types only — this mod does not add script
 * items. Claims are once per player per floor per expedition.
 */
public final class RewardService {
    private static final List<String> FOOD = List.of(
            "Base.CannedChili", "Base.CannedTuna", "Base.CannedCornedBeef", "Base.CannedSoup",
            "Base.BeefJerky", "Base.Chocolate", "Base.Crisps", "Base.PeanutButter"
    );
    private static final List<String> MEDICAL = List.of(
            "Base.Bandage", "Base.AlcoholWipes", "Base.Pills", "Base.PillsBeta",
            "Base.Disinfectant", "Base.CottonBalls"
    );
    private static final List<String> TOOLS = List.of(
            "Base.Crowbar", "Base.Hammer", "Base.HandAxe", "Base.Wrench",
            "Base.Screwdriver", "Base.Saw", "Base.HuntingKnife"
    );
    private static final List<String> LIGHT = List.of(
            "Base.Flashlight", "Base.Battery", "Base.Lighter", "Base.Matches"
    );
    private static final List<String> WEAPONS = List.of(
            "Base.Axe", "Base.Machete", "Base.BaseballBat", "Base.Nightstick",
            "Base.Pistol", "Base.Shotgun", "Base.HuntingRifle"
    );
    private static final List<String> AMMO = List.of(
            "Base.Bullets9mm", "Base.ShotgunShells", "Base.308Bullets", "Base.Bullets44"
    );
    private static final List<String> TREASURE = List.of(
            "Base.Necklace_Gold", "Base.WristWatch_Right_ClassicGold", "Base.Money",
            "Base.CreditCard", "Base.SilverWatch"
    );
    private static final List<String> RARE = List.of(
            "Base.Sledgehammer", "Base.Katana", "Base.Generator", "Base.PetrolCan",
            "Base.FirstAidKit", "Base.Vest_BulletCivilian"
    );

    private RewardService() {}

    public static List<String> pick(FloorRecord floor, int difficulty, long worldSeed, int runId) {
        List<String> items = new ArrayList<>();
        if (floor == null) {
            return items;
        }
        FloorTheme theme = FloorCatalog.themeFor(floor.depth, floor.kind);
        DepthsRng rng = DepthsRng.stream(worldSeed, "reward", floor.floorId, floor.depth, runId);
        int depth = Math.max(0, floor.depth);
        int extra = Math.max(0, difficulty);

        items.add(rng.pick(FOOD));
        items.add(rng.pick(MEDICAL));
        if (depth >= 1) {
            items.add(rng.pick(LIGHT));
        }
        if (depth >= 2 || extra >= 1) {
            items.add(rng.pick(TOOLS));
        }
        if (depth >= 4) {
            items.add(rng.pick(WEAPONS));
        }
        if (depth >= 5) {
            items.add(rng.pick(AMMO));
            items.add(rng.pick(AMMO));
        }
        if (depth >= 6 || "armory".equals(theme.id)) {
            items.add(rng.pick(TREASURE));
        }
        if (FloorCatalog.isDanger(depth) || depth >= 10) {
            items.add(rng.pick(RARE));
        }
        if (FloorCatalog.isRest(depth)) {
            items.add(rng.pick(FOOD));
            items.add(rng.pick(MEDICAL));
        }
        if ("grove".equals(theme.id) || "conservatory".equals(theme.id)) {
            items.add("Base.CannedMushroomSoup");
            items.add(rng.pick(FOOD));
        }
        items.removeIf(item -> item == null || item.isBlank());
        return items;
    }

    public static List<String> grant(PlayerProgress progress, FloorRecord floor, int difficulty, long worldSeed,
            String username) {
        List<String> items = new ArrayList<>();
        if (progress == null || floor == null || progress.hasClaimed(floor.floorId)) {
            return items;
        }
        items.addAll(pick(floor, difficulty, worldSeed, progress.runId));
        progress.claim(floor.floorId);
        progress.floorsCompleted++;
        if (floor.depth > progress.deepestFloor) {
            progress.deepestFloor = floor.depth;
        }
        deliver(username, items);
        return items;
    }

    public static int deliver(String username, List<String> itemTypes) {
        if (itemTypes == null || itemTypes.isEmpty()) {
            return 0;
        }
        Object player = PlayerLookup.byUsername(username);
        int given = 0;
        for (String type : itemTypes) {
            if (giveOne(player, type)) {
                given++;
            }
        }
        return given;
    }

    private static boolean giveOne(Object player, String type) {
        if (type == null || type.isBlank()) {
            return false;
        }
        try {
            Class<?> factory = Class.forName("zombie.inventory.InventoryItemFactory");
            Object item = factory.getMethod("CreateItem", String.class).invoke(null, type);
            if (item == null) {
                return false;
            }
            if (player != null) {
                Object inventory = player.getClass().getMethod("getInventory").invoke(player);
                if (inventory != null) {
                    inventory.getClass().getMethod("AddItem", Class.forName("zombie.inventory.InventoryItem"))
                            .invoke(inventory, item);
                    try {
                        Class<?> server = Class.forName("zombie.network.GameServer");
                        if (server.getField("server").getBoolean(null)) {
                            server.getMethod("sendAddItemToContainer",
                                    Class.forName("zombie.inventory.ItemContainer"),
                                    Class.forName("zombie.inventory.InventoryItem"))
                                    .invoke(null, inventory, item);
                        }
                    } catch (ReflectiveOperationException ignored) {
                        // SP or older packet path; inventory add still happened.
                    }
                    return true;
                }
            }
            return false;
        } catch (ReflectiveOperationException failure) {
            return false;
        }
    }
}
