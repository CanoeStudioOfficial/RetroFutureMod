package com.canoestudio.retrofuturevillageandpillage.block;

import com.canoestudio.retrofuturecore.tweak.RecipeTweaks;
import com.canoestudio.retrofuturecore.tweak.TweakList;
import com.canoestudio.retrofuturecore.tweak.TweakRecipe;

import net.minecraft.item.ItemFood;
import net.minecraft.item.ItemStack;
import net.minecraft.item.crafting.FurnaceRecipes;
import net.minecraftforge.oredict.OreDictionary;

public enum FurnaceKind {

    SMOKER {
        @Override
        boolean takesByRule(ItemStack stack) {
            return smeltResultOf(stack).getItem() instanceof ItemFood;
        }

        @Override
        public TweakList<TweakRecipe> tweaks() {
            return RecipeTweaks.SMOKER_RECIPES;
        }
    },

    BLAST_FURNACE {
        @Override
        public TweakList<TweakRecipe> tweaks() {
            return RecipeTweaks.BLAST_FURNACE_RECIPES;
        }

        @Override
        boolean takesByRule(ItemStack stack) {
            if (hasOrePrefix(stack, "ore")) {
                return true;
            }

            // Some things smelt into metal without being ores - raw chunks and crushed dusts, which
            // several mods add. Judging by the result catches those without naming any of them.
            ItemStack result = smeltResultOf(stack);
            return !result.isEmpty() && (hasOrePrefix(result, "ingot") || hasOrePrefix(result, "gem")
                    || hasOrePrefix(result, "nugget"));
        }
    };

    public static final int COOK_TIME = 100;

    public boolean accepts(ItemStack stack) {
        return !result(stack).isEmpty();
    }

    public ItemStack result(ItemStack stack) {
        if (stack.isEmpty()) {
            return ItemStack.EMPTY;
        }
        ItemStack own = takesByRule(stack) ? smeltResultOf(stack) : ItemStack.EMPTY;
        return RecipeTweaks.result(tweaks(), stack, own);
    }

    abstract boolean takesByRule(ItemStack stack);

    public abstract TweakList<TweakRecipe> tweaks();

    static ItemStack smeltResultOf(ItemStack stack) {
        return stack.isEmpty() ? ItemStack.EMPTY : FurnaceRecipes.instance().getSmeltingResult(stack);
    }

    static boolean hasOrePrefix(ItemStack stack, String prefix) {
        // Forge throws on an empty stack, and some mods register furnace recipes with an air input.
        if (stack == null || stack.isEmpty()) {
            return false;
        }
        for (int id : OreDictionary.getOreIDs(stack)) {
            if (OreDictionary.getOreName(id).startsWith(prefix)) {
                return true;
            }
        }
        return false;
    }
}
