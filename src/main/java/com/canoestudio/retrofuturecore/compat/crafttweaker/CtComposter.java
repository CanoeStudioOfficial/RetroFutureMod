package com.canoestudio.retrofuturecore.compat.crafttweaker;

import com.canoestudio.retrofuturecore.tweak.RecipeTweaks;
import com.canoestudio.retrofuturecore.tweak.TweakRecipe;

import crafttweaker.annotations.ZenRegister;
import crafttweaker.api.item.IIngredient;
import net.minecraft.item.ItemStack;
import stanhebben.zenscript.annotations.ZenClass;
import stanhebben.zenscript.annotations.ZenMethod;

import java.util.function.Predicate;

@ZenRegister
@ZenClass("mods.retrofuture.Composter")
public final class CtComposter {

    private static final String SYSTEM = RecipeTweaks.COMPOSTER;

    private CtComposter() {
    }

    @ZenMethod
    public static void add(IIngredient input, float chance) {
        if (input == null || chance <= 0.0F || chance > 1.0F) {
            Ct.error(SYSTEM, "add needs an item and a chance above 0, up to 1.");
            return;
        }
        final TweakRecipe entry = new TweakRecipe(Ct.ingredient(input), ItemStack.EMPTY, null, chance);
        Ct.late(SYSTEM, "add " + input.toCommandString() + " at " + chance, () -> RecipeTweaks.COMPOSTABLES.add(entry));
    }

    @ZenMethod
    public static void remove(final IIngredient input) {
        if (input == null) {
            Ct.error(SYSTEM, "remove needs an item.");
            return;
        }
        final Predicate<TweakRecipe> filter = entry -> Ct.matchesAny(input, entry.input);
        Ct.late(SYSTEM, "remove " + input.toCommandString(), () -> RecipeTweaks.COMPOSTABLES.remove(filter));
    }

    @ZenMethod
    public static void removeAll() {
        Ct.removeAll(SYSTEM, RecipeTweaks.COMPOSTABLES);
    }
}
