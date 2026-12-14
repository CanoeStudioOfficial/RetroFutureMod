package com.canoestudio.retrofuturecore.compat.crafttweaker;

import com.canoestudio.retrofuturecore.tweak.RecipeTweaks;
import com.canoestudio.retrofuturecore.tweak.TweakRecipe;

import crafttweaker.annotations.ZenRegister;
import crafttweaker.api.item.IIngredient;
import crafttweaker.api.item.IItemStack;
import stanhebben.zenscript.annotations.Optional;
import stanhebben.zenscript.annotations.ZenClass;
import stanhebben.zenscript.annotations.ZenMethod;

@ZenRegister
@ZenClass("mods.retrofuture.Smithing")
public final class CtSmithing {

    private static final String SYSTEM = RecipeTweaks.SMITHING;

    private CtSmithing() {
    }

    @ZenMethod
    public static void add(IItemStack output, IIngredient base, @Optional IIngredient addition) {
        if (output == null || base == null) {
            Ct.error(SYSTEM, "add needs an output and a base item.");
            return;
        }
        final TweakRecipe recipe = new TweakRecipe(Ct.ingredient(base), Ct.stack(output),
                addition == null ? null : Ct.ingredient(addition), 0.0F);
        Ct.late(SYSTEM, "add " + output.toCommandString() + " from " + base.toCommandString() + " + "
                        + (addition == null ? "a netherite ingot" : addition.toCommandString()),
                () -> RecipeTweaks.SMITHING_UPGRADES.add(recipe));
    }

    @ZenMethod
    public static void remove(IIngredient output, @Optional IIngredient base) {
        Ct.remove(SYSTEM, RecipeTweaks.SMITHING_UPGRADES, output, base);
    }

    @ZenMethod
    public static void removeAll() {
        Ct.removeAll(SYSTEM, RecipeTweaks.SMITHING_UPGRADES);
    }
}
