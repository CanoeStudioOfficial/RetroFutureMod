package com.canoestudio.retrofuturevillageandpillage.mechanics;

import com.canoestudio.retrofuturecore.map.MapIcons;

import net.minecraft.world.storage.MapDecoration;

public final class Cartography {

    private static final String[] ICONS = {"plains_village", "desert_village", "savanna_village", "snowy_village",
            "taiga_village", "swamp_hut", "jungle_temple", "trial_chambers"};

    private Cartography() {
    }

    static void preInit() {
        for (String name : ICONS) {
            MapIcons.get(name, "trial_chambers".equals(name) ? MapIcons.TRIAL_CHAMBERS_COLOR : MapIcons.LIGHT_GRAY);
        }
    }

    public static MapDecoration.Type icon(String name) {
        MapDecoration.Type type = MapIcons.find(name);
        return type != null ? type : MapDecoration.Type.RED_MARKER;
    }
}
