package com.canoestudio.retrofuturecore.compat.crafttweaker;

import com.canoestudio.retrofuturecore.tweak.RecipeTweaks;
import com.canoestudio.retrofuturecore.tweak.TweakArrowRecipe;

import crafttweaker.annotations.ZenRegister;
import crafttweaker.api.item.IIngredient;
import crafttweaker.api.item.IItemStack;
import stanhebben.zenscript.annotations.Optional;
import stanhebben.zenscript.annotations.ZenClass;
import stanhebben.zenscript.annotations.ZenMethod;

import java.util.function.Predicate;

@ZenRegister
@ZenClass("mods.retrofuture.FletchingArrows")
public final class CtFletchingArrows {

    private static final String SYSTEM = RecipeTweaks.FLETCHING_ARROWS;

    private CtFletchingArrows() {
    }

    @ZenMethod
    public static void add(IItemStack output, IIngredient tip, IIngredient shaft, @Optional IIngredient feather) {
        if (output == null || tip == null || shaft == null) {
            Ct.error(SYSTEM, "add needs an output, a tip and a shaft.");
            return;
        }
        final TweakArrowRecipe recipe = new TweakArrowRecipe(
                Ct.ingredient(tip), tip.getAmount(),
                Ct.ingredient(shaft), shaft.getAmount(),
                feather == null ? null : Ct.ingredient(feather), feather == null ? 0 : feather.getAmount(),
                Ct.stack(output));
        Ct.late(SYSTEM, "add " + output.toCommandString() + " from " + tip.toCommandString() + ", "
                        + shaft.toCommandString() + (feather == null ? "" : ", " + feather.toCommandString()),
                () -> RecipeTweaks.FLETCHING_ARROW_RECIPES.add(recipe));
    }

    @ZenMethod
    public static void remove(final IIngredient output, @Optional final IIngredient tip) {
        if (output == null) {
            Ct.error(SYSTEM, "remove needs an output.");
            return;
        }
        final Predicate<TweakArrowRecipe> filter =
                recipe -> Ct.matches(output, recipe.output) && Ct.matchesAny(tip, recipe.tip);
        Ct.late(SYSTEM, "remove " + output.toCommandString() + (tip == null ? "" : " tipped with " + tip.toCommandString()),
                () -> RecipeTweaks.FLETCHING_ARROW_RECIPES.remove(filter));
    }

    @ZenMethod
    public static void removeAll() {
        Ct.late(SYSTEM, "remove all", RecipeTweaks.FLETCHING_ARROW_RECIPES::removeAll);
    }
}
