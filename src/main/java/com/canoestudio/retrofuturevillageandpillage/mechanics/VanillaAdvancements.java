package com.canoestudio.retrofuturevillageandpillage.mechanics;

import com.canoestudio.retrofuturevillageandpillage.ModConfig;
import com.canoestudio.retrofuturevillageandpillage.RetroFutureVillageAndPillage;
import com.canoestudio.retrofuturevillageandpillage.compat.FutureMc;
import com.google.common.collect.ImmutableMap;
import com.google.gson.JsonObject;

import net.minecraft.advancements.Advancement;
import net.minecraft.advancements.CriteriaTriggers;
import net.minecraft.advancements.Criterion;
import net.minecraft.advancements.ICriterionInstance;
import net.minecraft.server.MinecraftServer;
import net.minecraft.util.ResourceLocation;
import net.minecraftforge.fml.common.FMLCommonHandler;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.gameevent.TickEvent;
import net.minecraftforge.fml.relauncher.ReflectionHelper;
import net.minecraftforge.registries.IForgeRegistry;
import net.minecraftforge.fml.common.registry.ForgeRegistries;

import javax.annotation.Nullable;
import java.lang.reflect.Field;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.Map;

@Mod.EventBusSubscriber(modid = RetroFutureVillageAndPillage.MOD_ID)
public final class VanillaAdvancements {

    public static final ResourceLocation TWO_BY_TWO = new ResourceLocation("minecraft", "husbandry/bred_all_animals");
    public static final ResourceLocation BALANCED_DIET = new ResourceLocation("minecraft", "husbandry/balanced_diet");
    public static final String FOX_CRITERION = "minecraft:fox";
    public static final String CAT_CRITERION = "minecraft:cat";
    public static final String PANDA_CRITERION = "minecraft:panda";
    public static final String SWEET_BERRIES_CRITERION = "sweet_berries";
    public static final String SUSPICIOUS_STEW_CRITERION = "suspicious_stew";

    private static final Field CRITERIA = ReflectionHelper.findField(Advancement.class, "criteria", "field_192080_e");
    private static final Field REQUIREMENTS = ReflectionHelper.findField(Advancement.class, "requirements", "field_192081_f");

    private static Advancement twoByTwo;
    private static Advancement balancedDiet;
    private static boolean failed;

    private VanillaAdvancements() {
    }

    @SubscribeEvent
    public static void serverTick(TickEvent.ServerTickEvent event) {
        if (event.phase != TickEvent.Phase.END) {
            return;
        }
        MinecraftServer server = FMLCommonHandler.instance().getMinecraftServerInstance();
        if (server != null) {
            check(server);
        }
    }

    public static void check(MinecraftServer server) {
        if (failed || server.worlds.length == 0 || server.worlds[0] == null) {
            return;
        }
        Advancement two = server.getAdvancementManager().getAdvancement(TWO_BY_TWO);
        Advancement diet = server.getAdvancementManager().getAdvancement(BALANCED_DIET);
        if (two == twoByTwo && diet == balancedDiet) {
            return;
        }
        Map<String, Criterion> twoBefore = two == null ? null : AdvancementListeners.criteria(two);
        Map<String, Criterion> dietBefore = diet == null ? null : AdvancementListeners.criteria(diet);
        boolean changed = false;
        try {
            if (two != null && two != twoByTwo) {
                changed |= bred(two, FOX_CRITERION, kept(ForgeRegistries.ENTITIES, "fox"));
                changed |= bred(two, CAT_CRITERION, kept(ForgeRegistries.ENTITIES, "cat"));
                changed |= bred(two, PANDA_CRITERION, kept(ForgeRegistries.ENTITIES, "panda"));
            }
            if (diet != null && diet != balancedDiet) {
                changed |= ate(diet, SWEET_BERRIES_CRITERION, kept(ForgeRegistries.ITEMS, "sweet_berries"));
                changed |= ate(diet, SUSPICIOUS_STEW_CRITERION, kept(ForgeRegistries.ITEMS, "suspicious_stew"));
            }
        } catch (RuntimeException | IllegalAccessException e) {
            failed = true;
            RetroFutureVillageAndPillage.LOGGER.warn("Could not add foxes, cats, pandas, sweet berries and suspicious stew to Two by Two "
                    + "and A Balanced Diet.", e);
            return;
        }
        twoByTwo = two;
        balancedDiet = diet;
        if (changed) {
            if (two != null) {
                AdvancementListeners.changed(server, two, twoBefore);
            }
            if (diet != null) {
                AdvancementListeners.changed(server, diet, dietBefore);
            }
        }
    }

    @Nullable
    public static ResourceLocation kept(IForgeRegistry<?> registry, String path) {
        ResourceLocation ours = new ResourceLocation(RetroFutureVillageAndPillage.MOD_ID, path);
        ResourceLocation theirs = new ResourceLocation(FutureMc.MOD_ID, path);
        boolean oursThere = registry.containsKey(ours);
        boolean theirsThere = FutureMc.isLoaded() && registry.containsKey(theirs);
        if (theirsThere && (!oursThere || ModConfig.compat.futureMcDuplicates == FutureMc.Duplicates.KEEP_FUTURE_MC)) {
            return theirs;
        }
        return oursThere ? ours : null;
    }

    private static boolean bred(Advancement two, String name, @Nullable ResourceLocation entity) throws IllegalAccessException {
        if (entity == null) {
            return false;
        }
        JsonObject type = new JsonObject();
        type.addProperty("type", entity.toString());
        JsonObject conditions = new JsonObject();
        conditions.add("child", type);
        return add(two, name, CriteriaTriggers.BRED_ANIMALS.deserializeInstance(conditions, null));
    }

    private static boolean ate(Advancement diet, String name, @Nullable ResourceLocation food) throws IllegalAccessException {
        if (food == null) {
            return false;
        }
        JsonObject item = new JsonObject();
        item.addProperty("item", food.toString());
        JsonObject conditions = new JsonObject();
        conditions.add("item", item);
        return add(diet, name, CriteriaTriggers.CONSUME_ITEM.deserializeInstance(conditions, null));
    }

    @SuppressWarnings("unchecked")
    private static boolean add(Advancement advancement, String name, ICriterionInstance instance) throws IllegalAccessException {
        Map<String, Criterion> criteria = (Map<String, Criterion>) CRITERIA.get(advancement);
        if (criteria.containsKey(name)) {
            return false;
        }
        Map<String, Criterion> more = new LinkedHashMap<String, Criterion>(criteria);
        more.put(name, new Criterion(instance));
        String[][] requirements = (String[][]) REQUIREMENTS.get(advancement);
        String[][] longer = Arrays.copyOf(requirements, requirements.length + 1);
        longer[requirements.length] = new String[] {name};
        CRITERIA.set(advancement, ImmutableMap.copyOf(more));
        REQUIREMENTS.set(advancement, longer);
        return true;
    }
}
