package com.fadedmods.fadeddepths.entrance;

import com.fadedmods.fadeddepths.FadedDepths;
import com.fadedmods.fadeddepths.rng.DepthsRng;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;

/**
 * Knox Country surface hatches, cellars, grates, and caves. Coordinates are
 * vanilla-world tiles. The catalog never writes squares; Lua only offers a
 * context option when the player is already standing nearby.
 */
public final class HiddenEntranceCatalog {
    private static final List<HiddenEntrance> ALL = List.copyOf(build());
    private static final Map<String, HiddenEntrance> BY_ID = index(ALL);
    private static final Map<String, List<HiddenEntrance>> NEARBY = spatialIndex(ALL);

    private HiddenEntranceCatalog() {}

    public static List<HiddenEntrance> all() {
        return ALL;
    }

    public static HiddenEntrance official() {
        return BY_ID.get("louisville_station");
    }

    public static HiddenEntrance byId(String id) {
        if (id == null || id.isBlank()) {
            return official();
        }
        HiddenEntrance found = BY_ID.get(id);
        return found == null ? official() : found;
    }

    public static HiddenEntrance nearest(int x, int y, int z) {
        HiddenEntrance best = null;
        int bestDist = Integer.MAX_VALUE;
        List<HiddenEntrance> candidates = new ArrayList<>();
        int bx = Math.floorDiv(x, 64), by = Math.floorDiv(y, 64);
        for (int dx = -1; dx <= 1; dx++) for (int dy = -1; dy <= 1; dy++) {
            candidates.addAll(NEARBY.getOrDefault((bx + dx) + ":" + (by + dy), List.of()));
        }
        for (HiddenEntrance entrance : candidates) {
            if (!entrance.contains(x, y, z)) {
                continue;
            }
            int dist = entrance.distanceChebyshev(x, y);
            if (dist < bestDist) {
                best = entrance;
                bestDist = dist;
            }
        }
        return best;
    }

    public static HiddenEntrance nearestOrNull(int x, int y, int z) {
        return nearest(x, y, z);
    }

    public static HiddenEntrance pickExit(DepthsRng rng, String excludeId) {
        List<HiddenEntrance> pool = new ArrayList<>();
        for (HiddenEntrance entrance : ALL) {
            if (excludeId != null && excludeId.equals(entrance.id)) {
                continue;
            }
            pool.add(entrance);
        }
        HiddenEntrance picked = rng == null ? null : rng.pick(pool);
        return picked == null ? official() : picked;
    }

    public static boolean knownId(String id) {
        return id != null && BY_ID.containsKey(id);
    }

    private static Map<String, HiddenEntrance> index(List<HiddenEntrance> list) {
        Map<String, HiddenEntrance> map = new LinkedHashMap<>();
        for (HiddenEntrance entrance : list) {
            map.put(entrance.id, entrance);
        }
        return Map.copyOf(map);
    }

    private static Map<String, List<HiddenEntrance>> spatialIndex(List<HiddenEntrance> list) {
        Map<String, List<HiddenEntrance>> map = new LinkedHashMap<>();
        for (HiddenEntrance e : list) {
            map.computeIfAbsent(Math.floorDiv(e.x, 64) + ":" + Math.floorDiv(e.y, 64), k -> new ArrayList<>()).add(e);
        }
        return map;
    }

    private static void importDonorEntrances(List<HiddenEntrance> list) {
        var stream = HiddenEntranceCatalog.class.getResourceAsStream("/fadeddepths/underground-entrances.csv");
        if (stream == null) throw new IllegalStateException("FadedDepths underground entrance catalog missing");
        try (var reader = new BufferedReader(new InputStreamReader(stream, StandardCharsets.UTF_8))) {
            for (String line; (line = reader.readLine()) != null;) {
                if (line.isBlank() || line.startsWith("#")) continue;
                String[] p = line.split("\\|", -1);
                if (p.length != 8) throw new IllegalStateException("invalid donor entrance row");
                list.add(e(p[0], p[1], p[2], p[3], Integer.parseInt(p[4]), Integer.parseInt(p[5]),
                        Integer.parseInt(p[6]), Integer.parseInt(p[7]), false));
            }
        } catch (java.io.IOException failure) {
            throw new IllegalStateException("underground entrance import failed", failure);
        }
    }

    private static List<HiddenEntrance> build() {
        List<HiddenEntrance> list = new ArrayList<>();
        list.add(e("louisville_station", "Louisville", "elevator", "Louisville Train Station service elevator",
                FadedDepths.LOUISVILLE_STATION_X, FadedDepths.LOUISVILLE_STATION_Y, 0, 6, true));
        list.add(e("louisville_hospital", "Louisville", "hatch", "hospital basement hatch", 13258, 2234, 0, 12, false));
        list.add(e("louisville_south", "Louisville", "manhole", "south Louisville manhole", 12990, 3075, 0, 12, false));
        list.add(e("louisville_west", "Louisville", "grate", "west Louisville storm grate", 12340, 2450, 0, 12, false));
        list.add(e("louisville_east", "Louisville", "warehouse_pit", "east warehouse pit", 13620, 1274, 0, 12, false));
        list.add(e("louisville_north", "Louisville", "subway", "north maintenance tunnel", 12650, 1200, 0, 12, false));
        list.add(e("louisville_river", "Louisville", "outfall", "Ohio river outfall", 13480, 2800, 0, 12, false));
        list.add(e("louisville_gun", "Louisville", "vault", "south-end gun-store cellar", 12588, 1630, 0, 12, false));
        list.add(e("westpoint_downtown", "West Point", "manhole", "West Point downtown manhole", 11916, 6896, 0, 12, false));
        list.add(e("westpoint_school", "West Point", "hatch", "West Point school boiler hatch", 11348, 6769, 0, 12, false));
        list.add(e("westpoint_twiggys", "West Point", "cellar", "Twiggy's cellar door", 12066, 7372, 0, 12, false));
        list.add(e("westpoint_hardware", "West Point", "hatch", "hardware-store hatch", 11664, 7050, 0, 12, false));
        list.add(e("muldraugh_cross", "Muldraugh", "manhole", "Muldraugh crossroads grate", 10611, 9654, 0, 12, false));
        list.add(e("muldraugh_genfac", "Muldraugh", "factory_vault", "Mass Genfac service pit", 10840, 9840, 0, 12, false));
        list.add(e("muldraugh_sunstar", "Muldraugh", "cellar", "Sunstar Motel cellar", 10626, 9324, 0, 12, false));
        list.add(e("muldraugh_storage", "Muldraugh", "warehouse_pit", "storage-lot pit", 10745, 10120, 0, 12, false));
        list.add(e("rosewood_fire", "Rosewood", "hatch", "Rosewood firehouse hatch", 8135, 11522, 0, 12, false));
        list.add(e("rosewood_police", "Rosewood", "cellar", "Rosewood police lockup cellar", 8065, 11628, 0, 12, false));
        list.add(e("rosewood_prison", "Rosewood", "shaft", "prison utility shaft", 7684, 11890, 0, 12, false));
        list.add(e("rosewood_school", "Rosewood", "hatch", "Rosewood school hatch", 8324, 11590, 0, 12, false));
        list.add(e("riverside_downtown", "Riverside", "manhole", "Riverside downtown manhole", 6472, 5264, 0, 12, false));
        list.add(e("riverside_factory", "Riverside", "factory_vault", "riverside factory vault", 6108, 5290, 0, 12, false));
        list.add(e("riverside_east", "Riverside", "well", "east Riverside well", 6780, 5360, 0, 12, false));
        list.add(e("march_ridge", "March Ridge", "hatch", "March Ridge community hatch", 10020, 12736, 0, 12, false));
        list.add(e("march_ridge_east", "March Ridge", "cellar", "March Ridge east cellar", 10310, 12680, 0, 12, false));
        list.add(e("valley_station", "Valley Station", "grate", "Valley Station grate", 12742, 5540, 0, 12, false));
        list.add(e("crossroads_mall", "Valley Station", "elevator", "mall service elevator", 13636, 5694, 0, 12, false));
        list.add(e("scenic_grove", "Scenic Grove", "root_cellar", "Scenic Grove root cellar", 12520, 6588, 0, 12, false));
        list.add(e("fallas_lake", "Fallas Lake", "cave", "Fallas Lake cave mouth", 7220, 8280, 0, 14, false));
        list.add(e("ekron", "Ekron", "well", "Ekron well", 7240, 8110, 0, 12, false));
        list.add(e("echo_creek", "Echo Creek", "cave", "Echo Creek creek cave", 4120, 7220, 0, 14, false));
        list.add(e("echo_creek_south", "Echo Creek", "root_cellar", "Echo Creek root cellar", 3680, 7680, 0, 14, false));
        list.add(e("brandenburg", "Brandenburg", "manhole", "Brandenburg manhole", 2030, 5880, 0, 14, false));
        list.add(e("brandenburg_yard", "Brandenburg", "warehouse_pit", "Brandenburg yard pit", 2460, 6120, 0, 14, false));
        list.add(e("irvington", "Irvington", "hatch", "Irvington hatch", 2150, 14100, 0, 14, false));
        list.add(e("irvington_west", "Irvington", "cellar", "Irvington west cellar", 1870, 13640, 0, 14, false));
        list.add(e("doe_forest", "Doe Valley", "cave", "Doe Valley cave", 9000, 8000, 0, 16, false));
        list.add(e("west_woods", "Wilderness", "well", "west-woods well", 5000, 9000, 0, 16, false));
        list.add(e("north_quarry", "Wilderness", "shaft", "north quarry shaft", 11000, 4000, 0, 16, false));
        importDonorEntrances(list);
        return list;
    }

    private static HiddenEntrance e(String id, String town, String kind, String label,
            int x, int y, int z, int radius, boolean official) {
        return new HiddenEntrance(id, town, kind, label, x, y, z, radius, official);
    }
}
