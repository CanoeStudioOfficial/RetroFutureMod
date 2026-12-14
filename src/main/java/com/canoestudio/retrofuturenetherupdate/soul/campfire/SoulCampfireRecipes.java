package com.canoestudio.retrofuturenetherupdate.soul.campfire;

import com.canoestudio.retrofuturenetherupdate.ModConfig;
import com.canoestudio.retrofuturenetherupdate.RetroFutureNetherUpdate;

import net.minecraft.item.Item;
import net.minecraft.item.ItemFood;
import net.minecraft.item.ItemStack;
import net.minecraft.item.crafting.FurnaceRecipes;
import net.minecraft.util.ResourceLocation;
import net.minecraftforge.fml.common.registry.ForgeRegistries;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.List;

public final class SoulCampfireRecipes {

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

    private SoulCampfireRecipes() {
    }

    public static ItemStack result(ItemStack input) {
        if (input.isEmpty()) {
            return ItemStack.EMPTY;
        }
        // Scripts' changes (mods.retrofuture.Campfire, kept by Backport Core) go over the rule and the config.
        ItemStack out = com.canoestudio.retrofuturecore.tweak.RecipeTweaks.result(
                com.canoestudio.retrofuturecore.tweak.RecipeTweaks.CAMPFIRE_RECIPES, input, ownResult(input));
        return out.isEmpty() ? ItemStack.EMPTY : out.copy();
    }

    public static java.util.List<String> probe(String[] args) {
        java.util.List<String> out = new java.util.ArrayList<String>();
        if (args.length == 0) {
            out.add("Name an item, such as minecraft:beef.");
            return out;
        }
        ItemStack in = com.canoestudio.retrofuturecore.tweak.RecipeTweaks.stack(args[0]);
        ItemStack result = result(in);
        if (!result.isEmpty()) {
            out.add(com.canoestudio.retrofuturecore.tweak.RecipeTweaks.describe(in) + " -> "
                    + com.canoestudio.retrofuturecore.tweak.RecipeTweaks.describe(result));
        }
        return out;
    }

    private static ItemStack ownResult(ItemStack input) {
        // The campfire's owner installed: cook exactly what its campfire cooks (its list and config).
        ItemStack owners = fromOwner(input);
        if (owners != null) {
            return owners;
        }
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

    private static java.lang.reflect.Method ownerResult;
    private static boolean ownerLooked;

    @Nullable
    private static ItemStack fromOwner(ItemStack input) {
        if (!ownerLooked) {
            ownerLooked = true;
            if (net.minecraftforge.fml.common.Loader.isModLoaded("retrofuturevillageandpillage")) {
                try {
                    ownerResult = Class.forName("com.canoestudio.retrofuturevillageandpillage.campfire.CampfireRecipes").getMethod("result", ItemStack.class);
                } catch (ReflectiveOperationException | RuntimeException e) {
                    RetroFutureNetherUpdate.LOGGER.warn("Could not read the campfire's recipes; the soul campfire uses its own list.", e);
                }
            }
        }
        if (ownerResult == null) {
            return null;
        }
        try {
            return (ItemStack) ownerResult.invoke(null, input);
        } catch (ReflectiveOperationException | RuntimeException e) {
            ownerResult = null;
            return null;
        }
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
        for (String line : ModConfig.soul.campfireExtraFoods) {
            String entry = line.trim();
            if (entry.isEmpty()) {
                continue;
            }
            String[] halves = entry.split("=", 2);
            Key in = parse(halves[0].trim());
            if (in == null) {
                RetroFutureNetherUpdate.LOGGER.warn("campfire.extraFoods: no item '{}'; skipped.", halves[0].trim());
                continue;
            }
            ItemStack result = null;
            if (halves.length == 2) {
                Key out = parse(halves[1].trim());
                if (out == null) {
                    RetroFutureNetherUpdate.LOGGER.warn("campfire.extraFoods: no item '{}'; skipped.", halves[1].trim());
                    continue;
                }
                result = new ItemStack(out.item, 1, Math.max(0, out.meta));
            }
            extraList.add(new Extra(in.item, in.meta, result));
        }
        List<Key> excludedList = new ArrayList<Key>();
        for (String line : ModConfig.soul.campfireExcludedFoods) {
            String entry = line.trim();
            if (entry.isEmpty()) {
                continue;
            }
            Key key = parse(entry);
            if (key == null) {
                RetroFutureNetherUpdate.LOGGER.warn("campfire.excludedFoods: no item '{}'; skipped.", entry);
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
