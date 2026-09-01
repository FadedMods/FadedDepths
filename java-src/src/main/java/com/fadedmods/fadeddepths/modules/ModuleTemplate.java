package com.fadedmods.fadeddepths.modules;

import com.fadedmods.fadeddepths.plan.Connector;
import com.fadedmods.fadeddepths.plan.Dir;

import java.util.ArrayList;
import java.util.List;

/** Authored modular room with connector metadata. */
public final class ModuleTemplate {
    public String id = "";
    public String kind = "dungeon";
    public String role = "storage";
    public String loot = "storage";
    public String roomDefName = "warehouse";
    public int width = 8;
    public int height = 8;
    public int minDepth;
    public int weight = 10;
    public boolean lockedBranch;
    public boolean mandatoryObjective;
    public boolean stationTrack;
    public final List<Connector> connectors = new ArrayList<>();

    public static ModuleTemplate of(String id, String kind, String role, String loot, String roomDef,
            int width, int height, int weight, Dir... dirs) {
        ModuleTemplate template = new ModuleTemplate();
        template.id = id;
        template.kind = kind;
        template.role = role;
        template.loot = loot;
        template.roomDefName = roomDef;
        template.width = width;
        template.height = height;
        template.weight = weight;
        int index = 0;
        for (Dir dir : dirs) {
            Connector connector = new Connector(id + "_" + dir.name(), dir, "door", 0, 0, 1, -1);
            template.connectors.add(connector);
            index++;
        }
        if (index == 0) {
            template.connectors.add(new Connector(id + "_N", Dir.N, "door", 0, 0, 1, -1));
        }
        return template;
    }
}
