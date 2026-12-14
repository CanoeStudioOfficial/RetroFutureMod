package com.canoestudio.retrofuturecore.compat.crafttweaker;

import com.canoestudio.retrofuturecore.tweak.RecipeTweaks;

import crafttweaker.annotations.ZenRegister;
import crafttweaker.api.item.IIngredient;
import crafttweaker.api.item.IItemStack;
import stanhebben.zenscript.annotations.Optional;
import stanhebben.zenscript.annotations.ZenClass;
import stanhebben.zenscript.annotations.ZenMethod;

@ZenRegister
@ZenClass("mods.retrofuture.BlastFurnace")
public final class CtBlastFurnace {

    private CtBlastFurnace() {
    }

    @ZenMethod
    public static void add(IItemStack output, IIngredient input) {
        Ct.add(RecipeTweaks.BLAST_FURNACE, RecipeTweaks.BLAST_FURNACE_RECIPES, output, input);
    }

    @ZenMethod
    public static void remove(IIngredient output, @Optional IIngredient input) {
        Ct.remove(RecipeTweaks.BLAST_FURNACE, RecipeTweaks.BLAST_FURNACE_RECIPES, output, input);
    }

    @ZenMethod
    public static void removeAll() {
        Ct.removeAll(RecipeTweaks.BLAST_FURNACE, RecipeTweaks.BLAST_FURNACE_RECIPES);
    }
}
