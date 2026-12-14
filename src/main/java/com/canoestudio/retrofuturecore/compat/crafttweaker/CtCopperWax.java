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
@ZenClass("mods.retrofuture.CopperWax")
public final class CtCopperWax {

    private static final String SYSTEM = RecipeTweaks.COPPER_WAX;

    private CtCopperWax() {
    }

    @ZenMethod
    public static void add(IIngredient item) {
        if (item == null) {
            Ct.error(SYSTEM, "add needs an item.");
            return;
        }
        final TweakRecipe entry = new TweakRecipe(Ct.ingredient(item), ItemStack.EMPTY, null, 0.0F);
        Ct.now(SYSTEM, "add " + item.toCommandString(), () -> RecipeTweaks.COPPER_WAX_ITEMS.add(entry));
    }

    @ZenMethod
    public static void remove(final IIngredient item) {
        if (item == null) {
            Ct.error(SYSTEM, "remove needs an item.");
            return;
        }
        final Predicate<TweakRecipe> filter = entry -> Ct.matchesAny(item, entry.input);
        Ct.now(SYSTEM, "remove " + item.toCommandString(), () -> RecipeTweaks.COPPER_WAX_ITEMS.remove(filter));
    }

    @ZenMethod
    public static void removeAll() {
        Ct.now(SYSTEM, "remove all", RecipeTweaks.COPPER_WAX_ITEMS::removeAll);
    }
}
