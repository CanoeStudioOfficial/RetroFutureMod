package com.canoestudio.retrofuturecore.compat.crafttweaker;

import com.canoestudio.retrofuturecore.tweak.RecipeTweaks;
import com.canoestudio.retrofuturecore.tweak.TweakRawOreRecipe;

import crafttweaker.annotations.ZenRegister;
import crafttweaker.api.item.IIngredient;
import stanhebben.zenscript.annotations.Optional;
import stanhebben.zenscript.annotations.ZenClass;
import stanhebben.zenscript.annotations.ZenMethod;

import java.util.function.Predicate;

@ZenRegister
@ZenClass("mods.retrofuture.RawOreMachines")
public final class CtRawOreMachines {

    private static final String SYSTEM = RecipeTweaks.RAW_ORE_MACHINES;

    private CtRawOreMachines() {
    }

    @ZenMethod
    public static void remove(final IIngredient raw, @Optional final String mod) {
        if (raw == null) {
            Ct.error(SYSTEM, "remove needs a raw ore.");
            return;
        }
        final Predicate<TweakRawOreRecipe> filter = entry -> (mod == null || mod.equals(entry.mod)) && Ct.matches(raw, entry.raw);
        Ct.now(SYSTEM, "remove " + raw.toCommandString() + (mod == null ? "" : " in " + mod),
                () -> RecipeTweaks.RAW_ORE_MACHINE_RECIPES.remove(filter));
    }

    @ZenMethod
    public static void removeAll(@Optional final String mod) {
        if (mod == null) {
            Ct.now(SYSTEM, "remove all", RecipeTweaks.RAW_ORE_MACHINE_RECIPES::removeAll);
        } else {
            Ct.now(SYSTEM, "remove all in " + mod, () -> RecipeTweaks.RAW_ORE_MACHINE_RECIPES.remove(entry -> mod.equals(entry.mod)));
        }
    }
}
