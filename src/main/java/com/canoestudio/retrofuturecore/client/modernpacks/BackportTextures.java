package com.canoestudio.retrofuturecore.client.modernpacks;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import com.canoestudio.retrofuturecore.RetroFutureCore;

import net.minecraftforge.fml.common.Loader;
import net.minecraftforge.fml.common.ModContainer;
import net.minecraftforge.fml.common.versioning.ArtifactVersion;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;

@SideOnly(Side.CLIENT)
final class BackportTextures {

    private static final Map<String, String> ALIASES = new HashMap<>();

    static {
        ALIASES.put("block/chain", "block/iron_chain");
        ALIASES.put("item/chain", "item/iron_chain");
        ALIASES.put("item/scute", "item/turtle_scute");
        ALIASES.put("block/grass", "block/short_grass");
    }

    private static final Map<String, String> ENTITY_ALIASES = new HashMap<>();

    static {
        // Village & Pillage names 1.14's rank badges level/, vanilla profession_level/.
        ENTITY_ALIASES.put("entity/villager/level/stone", "entity/villager/profession_level/stone");
        ENTITY_ALIASES.put("entity/villager/level/iron", "entity/villager/profession_level/iron");
        ENTITY_ALIASES.put("entity/villager/level/gold", "entity/villager/profession_level/gold");
        ENTITY_ALIASES.put("entity/villager/level/emerald", "entity/villager/profession_level/emerald");
        ENTITY_ALIASES.put("entity/villager/level/diamond", "entity/villager/profession_level/diamond");
        ENTITY_ALIASES.put("entity/armadillo", "entity/armadillo/armadillo");
        ENTITY_ALIASES.put("entity/bat", "entity/bat/bat");
        ENTITY_ALIASES.put("entity/cat/all_black", "entity/cat/cat_all_black");
        ENTITY_ALIASES.put("entity/cat/black", "entity/cat/cat_black");
        ENTITY_ALIASES.put("entity/cat/british_shorthair", "entity/cat/cat_british_shorthair");
        ENTITY_ALIASES.put("entity/cat/calico", "entity/cat/cat_calico");
        ENTITY_ALIASES.put("entity/cat/jellie", "entity/cat/cat_jellie");
        ENTITY_ALIASES.put("entity/cat/persian", "entity/cat/cat_persian");
        ENTITY_ALIASES.put("entity/cat/ragdoll", "entity/cat/cat_ragdoll");
        ENTITY_ALIASES.put("entity/cat/red", "entity/cat/cat_red");
        ENTITY_ALIASES.put("entity/cat/siamese", "entity/cat/cat_siamese");
        ENTITY_ALIASES.put("entity/cat/tabby", "entity/cat/cat_tabby");
        ENTITY_ALIASES.put("entity/cat/white", "entity/cat/cat_white");
        ENTITY_ALIASES.put("entity/chicken/cold_chicken", "entity/chicken/chicken_cold");
        ENTITY_ALIASES.put("entity/chicken/temperate_chicken", "entity/chicken/chicken_temperate");
        ENTITY_ALIASES.put("entity/chicken/warm_chicken", "entity/chicken/chicken_warm");
        ENTITY_ALIASES.put("entity/copper_golem/exposed_copper_golem", "entity/copper_golem/copper_golem_exposed");
        ENTITY_ALIASES.put("entity/copper_golem/exposed_copper_golem_eyes", "entity/copper_golem/copper_golem_eyes_exposed");
        ENTITY_ALIASES.put("entity/copper_golem/oxidized_copper_golem", "entity/copper_golem/copper_golem_oxidized");
        ENTITY_ALIASES.put("entity/copper_golem/oxidized_copper_golem_eyes", "entity/copper_golem/copper_golem_eyes_oxidized");
        ENTITY_ALIASES.put("entity/copper_golem/weathered_copper_golem", "entity/copper_golem/copper_golem_weathered");
        ENTITY_ALIASES.put("entity/copper_golem/weathered_copper_golem_eyes", "entity/copper_golem/copper_golem_eyes_weathered");
        ENTITY_ALIASES.put("entity/cow/brown_mooshroom", "entity/cow/mooshroom_brown");
        ENTITY_ALIASES.put("entity/cow/cold_cow", "entity/cow/cow_cold");
        ENTITY_ALIASES.put("entity/cow/temperate_cow", "entity/cow/cow_temperate");
        ENTITY_ALIASES.put("entity/cow/warm_cow", "entity/cow/cow_warm");
        ENTITY_ALIASES.put("entity/dolphin", "entity/dolphin/dolphin");
        ENTITY_ALIASES.put("entity/enchanting_table_book", "entity/enchantment/enchanting_table_book");
        ENTITY_ALIASES.put("entity/fox/snow_fox", "entity/fox/fox_snow");
        ENTITY_ALIASES.put("entity/fox/snow_fox_sleep", "entity/fox/fox_snow_sleep");
        ENTITY_ALIASES.put("entity/frog/cold_frog", "entity/frog/frog_cold");
        ENTITY_ALIASES.put("entity/frog/temperate_frog", "entity/frog/frog_temperate");
        ENTITY_ALIASES.put("entity/frog/warm_frog", "entity/frog/frog_warm");
        ENTITY_ALIASES.put("entity/panda/aggressive_panda", "entity/panda/panda_aggressive");
        ENTITY_ALIASES.put("entity/panda/brown_panda", "entity/panda/panda_brown");
        ENTITY_ALIASES.put("entity/panda/lazy_panda", "entity/panda/panda_lazy");
        ENTITY_ALIASES.put("entity/panda/playful_panda", "entity/panda/panda_playful");
        ENTITY_ALIASES.put("entity/panda/weak_panda", "entity/panda/panda_weak");
        ENTITY_ALIASES.put("entity/panda/worried_panda", "entity/panda/panda_worried");
        ENTITY_ALIASES.put("entity/phantom", "entity/phantom/phantom");
        ENTITY_ALIASES.put("entity/phantom_eyes", "entity/phantom/phantom_eyes");
        ENTITY_ALIASES.put("entity/pig/cold_pig", "entity/pig/pig_cold");
        ENTITY_ALIASES.put("entity/pig/temperate_pig", "entity/pig/pig_temperate");
        ENTITY_ALIASES.put("entity/pig/warm_pig", "entity/pig/pig_warm");
        ENTITY_ALIASES.put("entity/trident", "entity/trident/trident");
        ENTITY_ALIASES.put("entity/trident_riptide", "entity/trident/trident_riptide");
        ENTITY_ALIASES.put("entity/turtle/big_sea_turtle", "entity/turtle/turtle");
        ENTITY_ALIASES.put("entity/wandering_trader", "entity/wandering_trader/wandering_trader");
    }

    private static Set<String> namespaces;

    private BackportTextures() {
    }

    static synchronized Set<String> namespaces() {
        if (namespaces == null) {
            Set<String> out = new LinkedHashSet<>();
            out.add(RetroFutureCore.MOD_ID);
            for (ModContainer mod : Loader.instance().getModList()) {
                for (ArtifactVersion v : mod.getRequirements()) {
                    if (RetroFutureCore.MOD_ID.equals(v.getLabel())) {
                        out.add(mod.getModId());
                    }
                }
            }
            namespaces = Collections.unmodifiableSet(out);
        }
        return namespaces;
    }

    static List<String> vanillaNames(String ns, String name) {
        if (!namespaces().contains(ns)) {
            return Collections.emptyList();
        }
        String folder;
        String rest;
        if (name.startsWith("blocks/modern/")) {
            folder = "block/";
            rest = name.substring("blocks/modern/".length());
        } else if (name.startsWith("block/") || name.startsWith("blocks/")) {
            folder = "block/";
            rest = name.substring(name.indexOf('/') + 1);
        } else if (name.startsWith("item/") || name.startsWith("items/")) {
            folder = "item/";
            rest = name.substring(name.indexOf('/') + 1);
        } else if (name.startsWith("entity/")) {
            // Entities keep their folders (entity/rabbit/rabbit_brown_baby): the same path, or 26.1's for one it moved.
            String moved = ENTITY_ALIASES.get(name);
            return moved == null ? Collections.singletonList(name) : Arrays.asList(moved, name);
        } else {
            return Collections.emptyList();
        }
        if (rest.indexOf('/') >= 0) {
            return Collections.emptyList();
        }
        List<String> out = new ArrayList<>(2);
        String alias = ALIASES.get(folder + rest);
        if (alias != null) {
            out.add(alias);
        }
        out.add(folder + rest);
        return out;
    }
}
