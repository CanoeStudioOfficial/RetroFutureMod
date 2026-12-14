package com.canoestudio.retrofuturecore.shared.campfire;

import com.canoestudio.retrofuturecore.RetroFutureCore;

import net.minecraft.item.Item;
import net.minecraft.item.ItemFood;
import net.minecraft.item.ItemStack;
import net.minecraft.item.crafting.FurnaceRecipes;
import net.minecraft.util.ResourceLocation;
import net.minecraftforge.fml.common.registry.ForgeRegistries;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.List;

public final class CampfireRecipes {

    private static final class Extra {
        final Item input;
        final int inputMeta;
        @Nullable
        final ItemStack result;

        Extra(Item input, int inputMeta, @Nullable ItemStack result) {
            this.input = input;
            this.inputMeta = inputMeta;
            this.result = result;
        }

        boolean matches(ItemStack stack) {
            return stack.getItem() == this.input && (this.inputMeta < 0 || stack.getMetadata() == this.inputMeta);
        }
    }

    private static final class Key {
        final Item item;
        final int meta;

        Key(Item item, int meta) {
            this.item = item;
            this.meta = meta;
        }

        boolean matches(ItemStack stack) {
            return stack.getItem() == this.item && (this.meta < 0 || stack.getMetadata() == this.meta);
        }
    }

    @Nullable
    private static List<Extra> extras;
    @Nullable
    private static List<Key> excluded;

    private CampfireRecipes() {
    }

    public static ItemStack result(ItemStack input) {
        if (input.isEmpty()) {
            return ItemStack.EMPTY;
        }
        // Scripts' changes (mods.retrofuture.Campfire, kept by RetroFutureCore) go over the rule and the config.
        ItemStack out = com.canoestudio.retrofuturecore.tweak.RecipeTweaks.result(
                com.canoestudio.retrofuturecore.tweak.RecipeTweaks.CAMPFIRE_RECIPES, input, ownResult(input));
        return out.isEmpty() ? ItemStack.EMPTY : sized(out);
    }

    private static ItemStack ownResult(ItemStack input) {
        load();
        for (Key key : excluded) {
            if (key.matches(input)) {
                return ItemStack.EMPTY;
            }
        }
        for (Extra extra : extras) {
            if (extra.matches(input)) {
                ItemStack out = extra.result != null ? extra.result
                        : FurnaceRecipes.instance().getSmeltingResult(input);
                return out.isEmpty() ? ItemStack.EMPTY : sized(out);
            }
        }
        if (!(input.getItem() instanceof ItemFood)) {
            return ItemStack.EMPTY;
        }
        ItemStack out = FurnaceRecipes.instance().getSmeltingResult(input);
        if (out.isEmpty() || !(out.getItem() instanceof ItemFood)) {
            return ItemStack.EMPTY;
        }
        return sized(out);
    }

    public static java.util.Map<ItemStack, ItemStack> recipes() {
        load();
        java.util.Map<ItemStack, ItemStack> out = new java.util.LinkedHashMap<ItemStack, ItemStack>();
        for (java.util.Map.Entry<ItemStack, ItemStack> e : FurnaceRecipes.instance().getSmeltingList().entrySet()) {
            ItemStack r = result(e.getKey());
            if (!r.isEmpty()) {
                out.put(e.getKey(), r);
            }
        }
        for (Extra extra : extras) {
            ItemStack in = new ItemStack(extra.input, 1, extra.inputMeta < 0 ? 0 : extra.inputMeta);
            ItemStack r = result(in);
            if (!r.isEmpty()) {
                out.put(in, r);
            }
        }
        for (com.canoestudio.retrofuturecore.tweak.TweakRecipe recipe
                : com.canoestudio.retrofuturecore.tweak.RecipeTweaks.CAMPFIRE_RECIPES.added()) {
            for (ItemStack in : recipe.input.getMatchingStacks()) {
                ItemStack r = result(in);
                if (!in.isEmpty() && !r.isEmpty()) {
                    out.put(in, r);
                }
            }
        }
        return out;
    }

    public static java.util.List<String> probe(String[] args) {
        java.util.List<String> out = new java.util.ArrayList<String>();
        java.util.Map<ItemStack, ItemStack> all = new java.util.LinkedHashMap<ItemStack, ItemStack>();
        if (args.length > 0) {
            ItemStack in = com.canoestudio.retrofuturecore.tweak.RecipeTweaks.stack(args[0]);
            all.put(in, result(in));
        } else {
            all.putAll(recipes());
        }
        for (java.util.Map.Entry<ItemStack, ItemStack> e : all.entrySet()) {
            if (!e.getValue().isEmpty()) {
                out.add(com.canoestudio.retrofuturecore.tweak.RecipeTweaks.describe(e.getKey()) + " -> "
                        + com.canoestudio.retrofuturecore.tweak.RecipeTweaks.describe(e.getValue()));
            }
        }
        return out;
    }

    public static boolean cooks(ItemStack input) {
        return !result(input).isEmpty();
    }

    private static ItemStack sized(ItemStack out) {
        return out.copy();
    }

    private static synchronized void load() {
        if (extras != null) {
            return;
        }
        List<Extra> extraList = new ArrayList<Extra>();
        for (String line : CampfireContent.extraFoods()) {
            String entry = line.trim();
            if (entry.isEmpty()) {
                continue;
            }
            String[] halves = entry.split("=", 2);
            Key in = parse(halves[0].trim());
            if (in == null) {
                RetroFutureCore.LOGGER.warn("campfire.extraFoods: no item '{}'; skipped.", halves[0].trim());
                continue;
            }
            ItemStack result = null;
            if (halves.length == 2) {
                Key out = parse(halves[1].trim());
                if (out == null) {
                    RetroFutureCore.LOGGER.warn("campfire.extraFoods: no item '{}'; skipped.", halves[1].trim());
                    continue;
                }
                result = new ItemStack(out.item, 1, Math.max(0, out.meta));
            }
            extraList.add(new Extra(in.item, in.meta, result));
        }
        List<Key> excludedList = new ArrayList<Key>();
        for (String line : CampfireContent.excludedFoods()) {
            String entry = line.trim();
            if (entry.isEmpty()) {
                continue;
            }
            Key key = parse(entry);
            if (key == null) {
                RetroFutureCore.LOGGER.warn("campfire.excludedFoods: no item '{}'; skipped.", entry);
                continue;
            }
            excludedList.add(key);
        }
        excluded = excludedList;
        extras = extraList;
    }

    @Nullable
    private static Key parse(String text) {
        String name = text;
        int meta = -1;
        int last = text.lastIndexOf(':');
        if (last > 0 && text.indexOf(':') != last) {
            try {
                meta = Integer.parseInt(text.substring(last + 1));
                name = text.substring(0, last);
            } catch (NumberFormatException ignored) {
                // Not a number: the whole thing is the name.
            }
        }
        Item item = ForgeRegistries.ITEMS.getValue(new ResourceLocation(name));
        if (item == null || item == net.minecraft.init.Items.AIR) {
            return null;
        }
        return new Key(item, meta);
    }
}
