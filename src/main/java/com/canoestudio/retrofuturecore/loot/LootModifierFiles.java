package com.canoestudio.retrofuturecore.loot;

import com.canoestudio.retrofuturecore.structure.DataPacks;

import com.google.gson.JsonElement;

import net.minecraft.util.ResourceLocation;

import java.util.Comparator;
import java.util.Iterator;
import java.util.Map;
import java.util.TreeMap;

final class LootModifierFiles {

    static final String DROP_IN = "retrofuturecore/loot_modifiers";
    static final String FOLDER = "loot_modifiers";

    private LootModifierFiles() {
    }

    static Map<ResourceLocation, JsonElement> read() {
        Map<ResourceLocation, JsonElement> files = DataPacks.listJson(FOLDER, LootModifiers.dropInFolder(), "Loot modifier pack");
        for (Iterator<ResourceLocation> it = files.keySet().iterator(); it.hasNext(); ) {
            if ("global_loot_modifiers".equals(it.next().getPath())) {
                it.remove();
            }
        }
        // By id, so the order does not depend on the class path.
        Map<ResourceLocation, JsonElement> sorted = new TreeMap<ResourceLocation, JsonElement>(Comparator.comparing(ResourceLocation::toString));
        sorted.putAll(files);
        return sorted;
    }
}
