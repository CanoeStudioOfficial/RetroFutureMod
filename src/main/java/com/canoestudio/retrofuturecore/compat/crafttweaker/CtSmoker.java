package com.canoestudio.retrofuturecore.compat.crafttweaker;

import com.canoestudio.retrofuturecore.tweak.RecipeTweaks;

import crafttweaker.annotations.ZenRegister;
import crafttweaker.api.item.IIngredient;
import crafttweaker.api.item.IItemStack;
import stanhebben.zenscript.annotations.Optional;
import stanhebben.zenscript.annotations.ZenClass;
import stanhebben.zenscript.annotations.ZenMethod;

@ZenRegister
@ZenClass("mods.retrofuture.Smoker")
public final class CtSmoker {

    private CtSmoker() {
    }

    @ZenMethod
    public static void add(IItemStack output, IIngredient input) {
        Ct.add(RecipeTweaks.SMOKER, RecipeTweaks.SMOKER_RECIPES, output, input);
    }

    @ZenMethod
    public static void remove(IIngredient output, @Optional IIngredient input) {
        Ct.remove(RecipeTweaks.SMOKER, RecipeTweaks.SMOKER_RECIPES, output, input);
    }

    @ZenMethod
    public static void removeAll() {
        Ct.removeAll(RecipeTweaks.SMOKER, RecipeTweaks.SMOKER_RECIPES);
    }
}
