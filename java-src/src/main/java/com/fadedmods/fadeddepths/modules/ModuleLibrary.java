package com.fadedmods.fadeddepths.modules;

import com.fadedmods.fadeddepths.FadedDepths;
import com.fadedmods.fadeddepths.plan.Dir;
import com.fadedmods.fadeddepths.plan.FloorKind;
import com.fadedmods.fadeddepths.rng.DepthsRng;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;

public final class ModuleLibrary {
    private final List<ModuleTemplate> templates = new ArrayList<>();
    private String digest = "";

    public ModuleLibrary() {
        loadBuiltin();
        digest = computeDigest();
    }

    public String digest() {
        return digest;
    }

    public List<ModuleTemplate> all() {
        return List.copyOf(templates);
    }

    public List<ModuleTemplate> forKind(FloorKind kind) {
        String want = kind == FloorKind.STATION ? "station" : "dungeon";
        List<ModuleTemplate> out = new ArrayList<>();
        for (ModuleTemplate template : templates) {
            if (want.equals(template.kind) || "any".equals(template.kind)) {
                out.add(template);
            }
        }
        out.sort(Comparator.comparing(template -> template.id));
        return out;
    }

    public ModuleTemplate pick(FloorKind kind, DepthsRng rng, int depth) {
        List<ModuleTemplate> pool = new ArrayList<>();
        List<DepthsRng.Weighted<ModuleTemplate>> weighted = new ArrayList<>();
        for (ModuleTemplate template : forKind(kind)) {
            if (template.minDepth <= depth) {
                pool.add(template);
                weighted.add(new DepthsRng.Weighted<>(template, template.weight));
            }
        }
        ModuleTemplate picked = rng.pickWeighted(weighted);
        return picked == null ? rng.pick(pool) : picked;
    }

    public void loadOverrideDirectory(Path directory) {
        if (directory == null || !Files.isDirectory(directory)) {
            return;
        }
        try (var stream = Files.list(directory)) {
            stream.filter(path -> path.getFileName().toString().toLowerCase(Locale.ROOT).endsWith(".json"))
                    .sorted()
                    .forEach(this::loadJsonFile);
        } catch (Exception ignored) {
            // Override loading is best-effort; builtin catalog remains valid.
        }
        digest = computeDigest();
    }

    private void loadJsonFile(Path path) {
        try {
            String text = Files.readString(path, StandardCharsets.UTF_8);
            ModuleTemplate parsed = parseSimpleJson(text);
            if (parsed != null && !parsed.id.isBlank()) {
                templates.removeIf(existing -> existing.id.equals(parsed.id));
                templates.add(parsed);
            }
        } catch (Exception ignored) {
            // skip malformed authored files
        }
    }

    public static ModuleTemplate parseSimpleJson(String text) {
        ModuleTemplate template = new ModuleTemplate();
        template.id = jsonString(text, "id");
        template.kind = or(jsonString(text, "kind"), "dungeon");
        template.role = or(jsonString(text, "role"), "storage");
        template.loot = or(jsonString(text, "loot"), "storage");
        template.roomDefName = or(jsonString(text, "roomDefName"), "warehouse");
        template.width = jsonInt(text, "width", 8);
        template.height = jsonInt(text, "height", 8);
        template.minDepth = jsonInt(text, "minDepth", 0);
        template.weight = jsonInt(text, "weight", 10);
        template.lockedBranch = jsonBool(text, "lockedBranch");
        template.mandatoryObjective = jsonBool(text, "mandatoryObjective");
        template.stationTrack = jsonBool(text, "stationTrack");
        String dirs = jsonString(text, "connectors");
        if (!dirs.isBlank()) {
            for (String token : dirs.split("[,|]")) {
                if (!token.isBlank()) {
                    Dir dir = Dir.from(token.trim());
                    template.connectors.add(new com.fadedmods.fadeddepths.plan.Connector(
                            template.id + "_" + dir.name(), dir, "door", 0, 0, 1, -1));
                }
            }
        }
        if (template.connectors.isEmpty()) {
            template.connectors.add(new com.fadedmods.fadeddepths.plan.Connector(
                    template.id + "_N", Dir.N, "door", 0, 0, 1, -1));
        }
        return template.id.isBlank() ? null : template;
    }

    private void loadBuiltin() {
        templates.add(ModuleTemplate.of("dungeon_foyer", "dungeon", "foyer", "junk", "foyer", 10, 8, 20, Dir.N, Dir.S));
        templates.add(ModuleTemplate.of("dungeon_corridor", "dungeon", "corridor", "junk", "hallway", 12, 4, 30, Dir.W, Dir.E));
        templates.add(ModuleTemplate.of("dungeon_barracks", "dungeon", "barracks", "clothing", "bedroom", 8, 8, 16, Dir.N));
        templates.add(ModuleTemplate.of("dungeon_storage", "dungeon", "storage", "storage", "warehouse", 6, 6, 16, Dir.W));
        templates.add(ModuleTemplate.of("dungeon_medical", "dungeon", "medical", "medical", "medical", 8, 6, 10, Dir.S));
        templates.add(ModuleTemplate.of("dungeon_armory", "dungeon", "armory", "weapons", "gunstore", 6, 6, 8, Dir.E));
        templates.add(ModuleTemplate.of("dungeon_utility", "dungeon", "utility", "tools", "boilerroom", 6, 5, 12, Dir.N));
        templates.add(ModuleTemplate.of("dungeon_objective", "dungeon", "objective", "military", "security", 8, 8, 6, Dir.S));
        templates.add(ModuleTemplate.of("dungeon_boss", "dungeon", "boss", "military", "prisoncell", 12, 10, 4, Dir.N));
        templates.add(ModuleTemplate.of("dungeon_garden", "dungeon", "garden", "food", "kitchen", 8, 8, 12, Dir.N, Dir.S));
        templates.add(ModuleTemplate.of("dungeon_grove", "dungeon", "grove", "food", "hall", 12, 10, 10, Dir.E, Dir.W));
        templates.add(ModuleTemplate.of("dungeon_greenhouse", "dungeon", "greenhouse", "food", "hall", 10, 8, 8, Dir.S));
        templates.add(ModuleTemplate.of("dungeon_nest", "dungeon", "nest", "junk", "warehouse", 8, 8, 8, Dir.W));
        templates.add(ModuleTemplate.of("dungeon_shrine", "dungeon", "shrine", "medical", "church", 8, 8, 6, Dir.N));
        ModuleTemplate locked = ModuleTemplate.of("dungeon_locked", "dungeon", "storage", "military", "security", 6, 6, 8, Dir.W);
        locked.lockedBranch = true;
        templates.add(locked);

        templates.add(ModuleTemplate.of("station_concourse", "station", "concourse", "junk", "lobby", 16, 12, 20, Dir.N, Dir.S, Dir.E, Dir.W));
        templates.add(ModuleTemplate.of("station_platform", "station", "platform", "junk", "hall", 24, 8, 18, Dir.E, Dir.W));
        templates.add(ModuleTemplate.of("station_ticket", "station", "ticket", "office", "office", 10, 8, 12, Dir.S));
        templates.add(ModuleTemplate.of("station_maintenance", "station", "maintenance", "tools", "garagestorage", 8, 8, 12, Dir.N));
        templates.add(ModuleTemplate.of("station_utility", "station", "utility", "tools", "boilerroom", 6, 6, 10, Dir.W));
        ModuleTemplate abandoned = ModuleTemplate.of("station_abandoned_train", "station", "abandoned_train", "military", "warehouse", 16, 6, 8, Dir.E, Dir.W);
        abandoned.stationTrack = true;
        abandoned.mandatoryObjective = true;
        templates.add(abandoned);
        ModuleTemplate blocked = ModuleTemplate.of("station_blocked", "station", "blocked_branch", "junk", "hallway", 8, 4, 8, Dir.E);
        blocked.lockedBranch = true;
        templates.add(blocked);
        templates.add(ModuleTemplate.of("station_service", "station", "service", "storage", "storageunit", 6, 6, 10, Dir.N));
        templates.add(ModuleTemplate.of("station_encounter", "station", "encounter", "junk", "hall", 12, 8, 8, Dir.S));
    }

    private String computeDigest() {
        StringBuilder builder = new StringBuilder();
        builder.append(FadedDepths.GENERATOR_VERSION).append('|');
        List<ModuleTemplate> ordered = new ArrayList<>(templates);
        ordered.sort(Comparator.comparing(template -> template.id));
        for (ModuleTemplate template : ordered) {
            builder.append(template.id).append(':')
                    .append(template.kind).append(':')
                    .append(template.width).append('x').append(template.height).append(':')
                    .append(template.role).append(':')
                    .append(template.connectors.size()).append(';');
        }
        return FadedDepths.sha256Hex(builder.toString());
    }

    private static String jsonString(String text, String key) {
        String needle = "\"" + key + "\"";
        int at = text.indexOf(needle);
        if (at < 0) {
            return "";
        }
        int colon = text.indexOf(':', at + needle.length());
        if (colon < 0) {
            return "";
        }
        int first = text.indexOf('"', colon + 1);
        if (first < 0) {
            return "";
        }
        int second = text.indexOf('"', first + 1);
        if (second < 0) {
            return "";
        }
        return text.substring(first + 1, second);
    }

    private static int jsonInt(String text, String key, int fallback) {
        String needle = "\"" + key + "\"";
        int at = text.indexOf(needle);
        if (at < 0) {
            return fallback;
        }
        int colon = text.indexOf(':', at + needle.length());
        if (colon < 0) {
            return fallback;
        }
        int end = colon + 1;
        while (end < text.length() && " \t\r\n".indexOf(text.charAt(end)) >= 0) {
            end++;
        }
        int start = end;
        while (end < text.length() && "+-0123456789".indexOf(text.charAt(end)) >= 0) {
            end++;
        }
        if (start == end) {
            return fallback;
        }
        try {
            return Integer.parseInt(text.substring(start, end));
        } catch (NumberFormatException failure) {
            return fallback;
        }
    }

    private static boolean jsonBool(String text, String key) {
        String needle = "\"" + key + "\"";
        int at = text.indexOf(needle);
        if (at < 0) {
            return false;
        }
        return text.indexOf("true", at) >= 0 && text.indexOf("true", at) < at + 48;
    }

    private static String or(String value, String fallback) {
        return value == null || value.isBlank() ? fallback : value;
    }
}
