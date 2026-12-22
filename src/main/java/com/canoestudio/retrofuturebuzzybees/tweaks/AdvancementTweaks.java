package com.canoestudio.retrofuturebuzzybees.tweaks;

import com.canoestudio.retrofuturebuzzybees.RetroFutureBuzzyBees;
import com.canoestudio.retrofuturebuzzybees.ModConfig;
import com.google.common.collect.ImmutableMap;
import com.google.gson.JsonObject;

import net.minecraft.advancements.Advancement;
import net.minecraft.advancements.CriteriaTriggers;
import net.minecraft.advancements.Criterion;
import net.minecraft.advancements.ICriterionInstance;
import net.minecraft.advancements.critereon.InventoryChangeTrigger;
import net.minecraft.advancements.critereon.ItemPredicate;
import net.minecraft.advancements.critereon.MinMaxBounds;
import net.minecraft.server.MinecraftServer;
import net.minecraft.util.ResourceLocation;
import net.minecraftforge.fml.common.FMLCommonHandler;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.gameevent.TickEvent;
import net.minecraftforge.fml.common.registry.ForgeRegistries;
import net.minecraftforge.fml.relauncher.ReflectionHelper;

import java.lang.reflect.Field;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * 1.15's additions to two vanilla advancements: <i>Two by Two</i> ({@code husbandry/bred_all_animals}) also
 * needs a bee bred ({@code bred_bee}), and <i>A Balanced Diet</i> ({@code husbandry/balanced_diet}) a honey
 * bottle eaten ({@code honey_bottle}). Each is one more criterion and one more requirement, as 1.15's files.
 *
 * <p>1.12.2 has no way to add to another namespace's advancement file, so the loaded advancement objects
 * get the criterion (their two final fields, by reflection). The server's advancement manager builds new
 * objects when it loads (server start, {@code /reload}), so each server tick checks whether the loaded
 * object is still the one changed; a new one is changed too and players listen for the new criterion,
 * with progress saved for it kept ({@link AdvancementListeners}). Another mod adding its own criteria the same way is kept.
 */
@Mod.EventBusSubscriber(modid = RetroFutureBuzzyBees.MOD_ID)
public final class AdvancementTweaks {

    public static final ResourceLocation TWO_BY_TWO = new ResourceLocation("minecraft", "husbandry/bred_all_animals");
    public static final ResourceLocation BALANCED_DIET = new ResourceLocation("minecraft", "husbandry/balanced_diet");
    public static final String BEE_CRITERION = "bred_bee";
    public static final String HONEY_CRITERION = "honey_bottle";
    private static final ResourceLocation BEE = new ResourceLocation(RetroFutureBuzzyBees.MOD_ID, "bee");
    private static final ResourceLocation HONEY_BOTTLE = new ResourceLocation(RetroFutureBuzzyBees.MOD_ID, "honey_bottle");

    private static final Field CRITERIA = ReflectionHelper.findField(Advancement.class, "criteria", "field_192080_e");
    private static final Field REQUIREMENTS = ReflectionHelper.findField(Advancement.class, "requirements", "field_192081_f");

    /** The advancement objects last changed (the manager's current ones once checked). */
    private static Advancement twoByTwo;
    private static Advancement balancedDiet;
    private static boolean failed;

    private AdvancementTweaks() {
    }

    @SubscribeEvent
    public static void tick(TickEvent.ServerTickEvent event) {
        MinecraftServer server = FMLCommonHandler.instance().getMinecraftServerInstance();
        if (server != null) {
            check(server);
            recipeUnlocks(server);
        }
    }

    // ---- storage-block recipes unlock from one item (19w46a) ----

    public static final ResourceLocation IRON_BLOCK_RECIPE = new ResourceLocation("minecraft", "recipes/building_blocks/iron_block");
    private static final Field ITEMS = ReflectionHelper.findField(InventoryChangeTrigger.Instance.class, "items", "field_192269_d");
    private static final Field COUNT = ReflectionHelper.findField(ItemPredicate.class, "count", "field_192498_d");
    private static final Field MIN = ReflectionHelper.findField(MinMaxBounds.class, "min", "field_192517_b");
    /** The iron block's recipe advancement last changed: a new object means the manager loaded again. */
    private static Advancement ironBlock;
    private static boolean recipesFailed;

    /**
     * 1.12.2 unlocks a storage block's recipe (iron, gold, hay, slime, bone...) on holding a stack of 9 of its item;
     * 1.15 (19w46a) on holding one. Every {@code minecraft:recipes/} advancement's inventory criterion that asks for
     * at least 9 of an item is changed in place to ask for any count, so its listeners need nothing new. Returns
     * how many were changed (for the self-test).
     */
    public static int recipeUnlocks(MinecraftServer server) {
        if (!Tweaks.on() || recipesFailed || server.worlds.length == 0 || server.worlds[0] == null) {
            return 0;
        }
        Advancement iron = server.getAdvancementManager().getAdvancement(IRON_BLOCK_RECIPE);
        if (iron == null || iron == ironBlock) {
            return 0;
        }
        int changed = 0;
        try {
            for (Advancement advancement : server.getAdvancementManager().getAdvancements()) {
                ResourceLocation id = advancement.getId();
                if (!"minecraft".equals(id.getNamespace()) || !id.getPath().startsWith("recipes/")) {
                    continue;
                }
                for (Criterion criterion : advancement.getCriteria().values()) {
                    if (!(criterion.getCriterionInstance() instanceof InventoryChangeTrigger.Instance)) {
                        continue;
                    }
                    for (ItemPredicate item : (ItemPredicate[]) ITEMS.get(criterion.getCriterionInstance())) {
                        Float min = (Float) MIN.get(COUNT.get(item));
                        if (min != null && min == 9.0F) {
                            COUNT.set(item, MinMaxBounds.UNBOUNDED);
                            changed++;
                        }
                    }
                }
            }
        } catch (RuntimeException | IllegalAccessException e) {
            recipesFailed = true;
            RetroFutureBuzzyBees.LOGGER.warn("Could not make storage-block recipes unlock from one item; they keep 1.12.2's 9.", e);
            return 0;
        }
        ironBlock = iron;
        return changed;
    }

    /** Changes the loaded advancements if they are new; public for the self-test. */
    public static void check(MinecraftServer server) {
        if (!Tweaks.on() || !ModConfig.tweaks.advancementBees || failed || server.worlds.length == 0 || server.worlds[0] == null) {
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
            if (two != null && two != twoByTwo && ForgeRegistries.ENTITIES.containsKey(BEE)) {
                JsonObject type = new JsonObject();
                type.addProperty("type", BEE.toString());
                JsonObject conditions = new JsonObject();
                conditions.add("parent", type);
                changed |= add(two, BEE_CRITERION, CriteriaTriggers.BRED_ANIMALS.deserializeInstance(conditions, null));
            }
            if (diet != null && diet != balancedDiet && ForgeRegistries.ITEMS.containsKey(HONEY_BOTTLE)) {
                JsonObject item = new JsonObject();
                item.addProperty("item", HONEY_BOTTLE.toString());
                JsonObject conditions = new JsonObject();
                conditions.add("item", item);
                changed |= add(diet, HONEY_CRITERION, CriteriaTriggers.CONSUME_ITEM.deserializeInstance(conditions, null));
            }
        } catch (RuntimeException | IllegalAccessException e) {
            failed = true;
            RetroFutureBuzzyBees.LOGGER.warn("Could not add bees and honey to Two by Two and A Balanced Diet; they keep 1.12.2's criteria.", e);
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

    /** @return true if the criterion was added (false if the advancement already had it) */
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
