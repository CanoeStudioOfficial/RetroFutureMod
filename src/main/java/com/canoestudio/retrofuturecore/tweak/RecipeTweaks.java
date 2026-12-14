package com.canoestudio.retrofuturecore.tweak;

import net.minecraft.item.ItemStack;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

public final class RecipeTweaks {

    public static final String STONECUTTER = "Stonecutter";
    public static final String FLETCHING = "Fletching";
    public static final String FLETCHING_ARROWS = "FletchingArrows";
    public static final String SMOKER = "Smoker";
    public static final String BLAST_FURNACE = "BlastFurnace";
    public static final String CAMPFIRE = "Campfire";
    public static final String COMPOSTER = "Composter";
    public static final String SMITHING = "Smithing";
    public static final String VILLAGER_TRADES = "VillagerTrades";
    public static final String WANDERING_TRADER = "WanderingTrader";
    public static final String ARMOR_TRIMS = "ArmorTrims";
    public static final String LOOM = "Loom";
    public static final String COPPER_WAX = "CopperWax";
    public static final String RAW_ORE_MACHINES = "RawOreMachines";

    public static final TweakList<TweakRecipe> STONECUTTER_RECIPES = new TweakList<TweakRecipe>();
    public static final TweakList<TweakRecipe> FLETCHING_RECIPES = new TweakList<TweakRecipe>();
    public static final TweakList<TweakArrowRecipe> FLETCHING_ARROW_RECIPES = new TweakList<TweakArrowRecipe>();
    public static final TweakList<TweakRecipe> SMOKER_RECIPES = new TweakList<TweakRecipe>();
    public static final TweakList<TweakRecipe> BLAST_FURNACE_RECIPES = new TweakList<TweakRecipe>();
    public static final TweakList<TweakRecipe> CAMPFIRE_RECIPES = new TweakList<TweakRecipe>();
    public static final TweakList<TweakRecipe> COMPOSTABLES = new TweakList<TweakRecipe>();
    public static final TweakList<TweakRecipe> SMITHING_UPGRADES = new TweakList<TweakRecipe>();
    public static final TweakList<TweakLoomPattern> LOOM_PATTERNS = new TweakList<TweakLoomPattern>();
    public static final TweakList<TweakRecipe> COPPER_WAX_ITEMS = new TweakList<TweakRecipe>();
    public static final TweakList<TweakRawOreRecipe> RAW_ORE_MACHINE_RECIPES = new TweakList<TweakRawOreRecipe>();

    public interface Probe {

        List<String> describe(String[] args);
    }

    private static final Map<String, Map<String, Probe>> HANDLERS = new LinkedHashMap<String, Map<String, Probe>>();

    private RecipeTweaks() {
    }

    public static synchronized void register(String system, String modid, @Nullable Probe probe) {
        Map<String, Probe> mods = HANDLERS.get(system);
        if (mods == null) {
            mods = new LinkedHashMap<String, Probe>();
            HANDLERS.put(system, mods);
        }
        mods.put(modid, probe);
    }

    public static synchronized List<String> handlers(String system) {
        Map<String, Probe> mods = HANDLERS.get(system);
        return mods == null ? Collections.<String>emptyList() : new ArrayList<String>(mods.keySet());
    }

    public static synchronized List<String> systems() {
        return new ArrayList<String>(HANDLERS.keySet());
    }

    @Nullable
    public static synchronized String systemNamed(String name) {
        for (String system : HANDLERS.keySet()) {
            if (system.toLowerCase(Locale.ROOT).equals(name.toLowerCase(Locale.ROOT))) {
                return system;
            }
        }
        return null;
    }

    static synchronized Map<String, Probe> probes(String system) {
        Map<String, Probe> mods = HANDLERS.get(system);
        return mods == null ? Collections.<String, Probe>emptyMap() : new LinkedHashMap<String, Probe>(mods);
    }

    // ---------------------------------------------------------------------------------------------
    // For probes
    // ---------------------------------------------------------------------------------------------

    public static ItemStack stack(String spec) {
        String[] parts = spec.split(":");
        if (parts.length < 2) {
            return ItemStack.EMPTY;
        }
        net.minecraft.item.Item item = net.minecraftforge.fml.common.registry.ForgeRegistries.ITEMS.getValue(
                new net.minecraft.util.ResourceLocation(parts[0], parts[1]));
        if (item == null || item == net.minecraft.init.Items.AIR) {
            return ItemStack.EMPTY;
        }
        int meta = 0;
        if (parts.length > 2) {
            try {
                meta = Integer.parseInt(parts[2]);
            } catch (NumberFormatException e) {
                return ItemStack.EMPTY;
            }
        }
        return new ItemStack(item, 1, meta);
    }

    public static String describe(ItemStack stack) {
        if (stack.isEmpty()) {
            return "nothing";
        }
        return (stack.getCount() != 1 ? stack.getCount() + " x " : "") + stack.getItem().getRegistryName()
                + (stack.getMetadata() != 0 ? ":" + stack.getMetadata() : "");
    }

    // ---------------------------------------------------------------------------------------------
    // Lookups for systems that answer one input at a time
    // ---------------------------------------------------------------------------------------------

    @Nullable
    public static TweakRecipe addedFor(TweakList<TweakRecipe> list, ItemStack input) {
        if (input.isEmpty() || list.isEmpty()) {
            return null;
        }
        for (TweakRecipe recipe : list.added()) {
            if (recipe.takes(input)) {
                return recipe;
            }
        }
        return null;
    }

    public static ItemStack result(TweakList<TweakRecipe> list, ItemStack input, ItemStack own) {
        if (list.isEmpty() || input.isEmpty()) {
            return own;
        }
        TweakRecipe added = addedFor(list, input);
        if (added != null) {
            return added.output.copy();
        }
        if (own.isEmpty() || !list.keeps(TweakRecipe.of(input, own))) {
            return ItemStack.EMPTY;
        }
        return own;
    }

    public static float value(TweakList<TweakRecipe> list, ItemStack input, float own) {
        if (list.isEmpty() || input.isEmpty()) {
            return own;
        }
        TweakRecipe added = addedFor(list, input);
        if (added != null) {
            return added.value;
        }
        if (own <= 0.0F || !list.keeps(TweakRecipe.ofValue(input, own))) {
            return 0.0F;
        }
        return own;
    }
}
