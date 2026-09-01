package com.fadedmods.fadeddepths.plan;

import java.util.List;
import java.util.Map;

/** Vanilla B42 sprites harvested from engine-documented wall/floor families. */
public final class SpriteSet {
    public final String id;
    public final String wallW;
    public final String wallN;
    public final String corner;
    public final String doorW;
    public final String doorN;
    public final String windowW;
    public final String windowN;
    public final List<String> floors;
    public final String stair;
    public final String container;
    public final String light;
    public final String track;
    public final String underground;

    public SpriteSet(String id, String wallW, String wallN, String corner, String doorW, String doorN,
            String windowW, String windowN, List<String> floors, String stair, String container,
            String light, String track, String underground) {
        this.id = id;
        this.wallW = wallW;
        this.wallN = wallN;
        this.corner = corner;
        this.doorW = doorW;
        this.doorN = doorN;
        this.windowW = windowW;
        this.windowN = windowN;
        this.floors = floors;
        this.stair = stair;
        this.container = container;
        this.light = light;
        this.track = track;
        this.underground = underground;
    }

    public static final SpriteSet GREY_INTERIOR = new SpriteSet(
            "grey",
            "walls_interior_house_04_64",
            "walls_interior_house_04_65",
            "walls_interior_house_04_66",
            "walls_interior_house_04_74",
            "walls_interior_house_04_75",
            "walls_interior_house_04_72",
            "walls_interior_house_04_73",
            List.of("floors_interior_tilesandwood_01_0", "floors_interior_tilesandwood_01_1",
                    "floors_interior_tilesandwood_01_2"),
            "fixtures_stairs_01_16",
            "carpentry_01_16",
            "lighting_indoor_01_0",
            "industry_railroad_01_0",
            "floors_interior_tilesandwood_01_14"
    );

    public static final SpriteSet COMMERCIAL = new SpriteSet(
            "commercial",
            "walls_commercial_01_0",
            "walls_commercial_01_1",
            "walls_commercial_01_2",
            "walls_commercial_01_10",
            "walls_commercial_01_11",
            "walls_commercial_01_8",
            "walls_commercial_01_9",
            List.of("floors_interior_tilesandwood_01_14", "floors_interior_tilesandwood_01_15"),
            "fixtures_stairs_01_16",
            "location_shop_generic_01_16",
            "lighting_indoor_01_0",
            "industry_railroad_01_0",
            "floors_interior_tilesandwood_01_14"
    );

    public static final SpriteSet INDUSTRIAL = new SpriteSet(
            "industrial",
            "walls_interior_bathroom_01_0",
            "walls_interior_bathroom_01_1",
            "walls_interior_bathroom_01_2",
            "walls_interior_bathroom_01_10",
            "walls_interior_bathroom_01_11",
            "walls_interior_bathroom_01_8",
            "walls_interior_bathroom_01_9",
            List.of("industry_01_0", "industry_01_1", "floors_interior_tilesandwood_01_16"),
            "fixtures_stairs_01_16",
            "industry_01_32",
            "lighting_indoor_01_0",
            "industry_railroad_01_0",
            "floors_interior_tilesandwood_01_16"
    );

    public static final Map<String, SpriteSet> BY_ID = Map.of(
            GREY_INTERIOR.id, GREY_INTERIOR,
            COMMERCIAL.id, COMMERCIAL,
            INDUSTRIAL.id, INDUSTRIAL
    );

    public static SpriteSet forKind(FloorKind kind) {
        return kind == FloorKind.STATION ? COMMERCIAL : GREY_INTERIOR;
    }

    public static SpriteSet byId(String id) {
        SpriteSet set = BY_ID.get(id);
        return set == null ? GREY_INTERIOR : set;
    }
}
