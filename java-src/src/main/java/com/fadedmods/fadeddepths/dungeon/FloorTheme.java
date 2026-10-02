package com.fadedmods.fadeddepths.dungeon;

import java.util.List;

/**
 * Biome for a logical dungeon floor. Wall families stay on proven vanilla sets;
 * plants and animals are layered on top so a missing foliage sprite cannot
 * destroy committed geometry.
 */
public enum FloorTheme {
    SEWER("sewer", "Dripping Sewers", "industrial", false, false, 1, 3,
            List.of("rat", "mouse"), "utility", "storage"),
    ROOT_CELLAR("root_cellar", "Root Cellar", "grey", false, false, 4, 2,
            List.of("rabbit", "rat"), "storage", "garden"),
    PLATFORM("platform", "Abandoned Platform", "commercial", false, false, 1, 1,
            List.of("rat"), "platform", "utility"),
    FUNGAL("fungal", "Fungal Grotto", "grey", false, false, 5, 2,
            List.of("rat", "mouse"), "garden", "medical"),
    FLOODED_MARKET("flooded_market", "Flooded Market", "commercial", false, false, 2, 1,
            List.of("rat"), "storage", "office"),
    CRYPT("crypt", "Candle Crypt", "grey", false, false, 2, 1,
            List.of("rat"), "shrine", "office"),
    OVERGROWN("overgrown", "Overgrown Arcade", "commercial", false, false, 5, 2,
            List.of("rabbit", "chicken"), "garden", "workshop"),
    WARREN("warren", "Nesting Warren", "industrial", false, false, 3, 4,
            List.of("rabbit", "rat", "chicken"), "nest", "barracks"),
    CONSERVATORY("conservatory", "Glass Conservatory", "commercial", false, false, 6, 2,
            List.of("chicken", "rabbit"), "greenhouse", "garden"),
    COLLAPSE("collapse", "Collapse Shaft", "industrial", true, false, 1, 1,
            List.of("rat"), "utility", "boss"),
    UNDERTOWN("undertown", "Undertown", "commercial", false, false, 2, 1,
            List.of("rat", "mouse"), "office", "barracks"),
    GROVE("grove", "Moonlit Grove", "grey", false, false, 6, 3,
            List.of("rabbit", "deer", "chicken"), "grove", "garden"),
    ARMORY("armory", "Buried Armory", "industrial", false, false, 1, 1,
            List.of("rat"), "armory", "workshop"),
    CATACOMB("catacomb", "Catacomb", "grey", false, false, 2, 1,
            List.of("rat"), "shrine", "storage"),
    ARENA("arena", "Trial Arena", "industrial", true, false, 1, 2,
            List.of("pig", "chicken"), "boss", "barracks"),
    SANCTUARY("sanctuary", "Quiet Sanctuary", "grey", false, true, 5, 2,
            List.of("rabbit", "chicken"), "shrine", "garden");

    public final String id;
    public final String title;
    public final String spriteSetId;
    public final boolean alwaysDanger;
    public final boolean alwaysRest;
    public final int plantWeight;
    public final int animalWeight;
    public final List<String> animals;
    public final String primaryRole;
    public final String secondaryRole;

    FloorTheme(String id, String title, String spriteSetId, boolean alwaysDanger, boolean alwaysRest,
            int plantWeight, int animalWeight, List<String> animals, String primaryRole, String secondaryRole) {
        this.id = id;
        this.title = title;
        this.spriteSetId = spriteSetId;
        this.alwaysDanger = alwaysDanger;
        this.alwaysRest = alwaysRest;
        this.plantWeight = plantWeight;
        this.animalWeight = animalWeight;
        this.animals = animals;
        this.primaryRole = primaryRole;
        this.secondaryRole = secondaryRole;
    }

    public static FloorTheme from(String raw) {
        if (raw == null || raw.isBlank()) {
            return SEWER;
        }
        for (FloorTheme theme : values()) {
            if (theme.id.equalsIgnoreCase(raw) || theme.name().equalsIgnoreCase(raw)) {
                return theme;
            }
        }
        return SEWER;
    }
}
