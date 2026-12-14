package com.canoestudio.retrofuturethewildupdate.changes;

import com.canoestudio.retrofuturecore.creative.CreativePlacement;
import com.canoestudio.retrofuturethewildupdate.ModConfig;
import com.canoestudio.retrofuturethewildupdate.RetroFutureWildUpdate;
import net.minecraft.entity.EntityList;
import net.minecraft.potion.Potion;
import net.minecraft.util.ResourceLocation;
import net.minecraftforge.fml.common.ObfuscationReflectionHelper;
import net.minecraftforge.fml.common.registry.EntityEntry;
import net.minecraftforge.fml.common.registry.ForgeRegistries;

public final class ChangesContent {

    static final Object[][] GOLEM_EGGS = {
            {"villager_golem", 14405058, 7643954, "minecraft:iron_golem_spawn_egg"},
            {"snowman", 14283506, 8496292, "minecraft:snow_golem_spawn_egg"},
    };

    static final Object[][] POTION_COLORS = {
            {"speed", 3402751}, {"slowness", 9154528}, {"strength", 16762624}, {"instant_damage", 11101546},
            {"jump_boost", 16646020}, {"resistance", 9520880}, {"fire_resistance", 16750848}, {"water_breathing", 10017472},
            {"invisibility", 16185078}, {"night_vision", 12779366}, {"poison", 8889187}, {"luck", 5882118},
    };

    private ChangesContent() {
    }

    public static void preInit() {
        if (ChangesHooks.on(ModConfig.changes.golemSpawnEggs)) {
            for (Object[] egg : GOLEM_EGGS) {
                CreativePlacement.placeSpawnEgg(new ResourceLocation("minecraft", (String) egg[0]), (String) egg[3]);
            }
            // In the egg list before the client builds its textures, so Core's per-mob egg textures see them.
            golemEggs();
        }
    }

    public static void init() {
        if (ChangesHooks.on(ModConfig.changes.golemSpawnEggs)) {
            golemEggs();
        }
        if (ChangesHooks.on(ModConfig.changes.potionColors)) {
            potionColors();
        }
        if (ChangesHooks.on(ModConfig.changes.polarBearEgg)) {
            polarBearEgg();
        }
        RulesEvents.init();
    }

    static void golemEggs() {
        for (Object[] egg : GOLEM_EGGS) {
            ResourceLocation id = new ResourceLocation("minecraft", (String) egg[0]);
            EntityEntry entry = ForgeRegistries.ENTITIES.getValue(id);
            // Another mod may have given the golems eggs already; one is enough (a second would register its stats twice).
            if (entry == null || entry.getEgg() != null || EntityList.ENTITY_EGGS.containsKey(id)) {
                continue;
            }
            EntityList.EntityEggInfo info = new EntityList.EntityEggInfo(id, (Integer) egg[1], (Integer) egg[2]);
            entry.setEgg(info);
            // Forge copies an entry's egg into ENTITY_EGGS only when the entry is registered, long before init; the
            // egg list (colors, Core's per-mob egg textures, creative listing) reads ENTITY_EGGS.
            EntityList.ENTITY_EGGS.put(id, info);
        }
    }

    static final int[] POLAR_BEAR_EGG = {15658718, 14014157};

    static void polarBearEgg() {
        EntityList.EntityEggInfo info = EntityList.ENTITY_EGGS.get(new ResourceLocation("minecraft", "polar_bear"));
        if (info == null) {
            return;
        }
        try {
            ObfuscationReflectionHelper.setPrivateValue(EntityList.EntityEggInfo.class, info, POLAR_BEAR_EGG[0], "field_75611_b");
            ObfuscationReflectionHelper.setPrivateValue(EntityList.EntityEggInfo.class, info, POLAR_BEAR_EGG[1], "field_75612_c");
        } catch (RuntimeException e) {
            RetroFutureWildUpdate.LOGGER.warn("Could not recolor the polar bear spawn egg; it keeps 1.12.2's colors.", e);
        }
    }

    static void potionColors() {
        for (Object[] c : POTION_COLORS) {
            Potion potion = Potion.REGISTRY.getObject(new ResourceLocation("minecraft", (String) c[0]));
            if (potion == null) {
                continue;
            }
            try {
                ObfuscationReflectionHelper.setPrivateValue(Potion.class, potion, c[1], "field_76414_N");
            } catch (RuntimeException e) {
                RetroFutureWildUpdate.LOGGER.warn("Could not set {}'s color; it keeps 1.12.2's.", c[0], e);
            }
        }
    }
}
