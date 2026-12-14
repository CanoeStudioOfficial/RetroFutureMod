package com.canoestudio.retrofuturecore.compat.crafttweaker;

import com.canoestudio.retrofuturecore.tweak.RecipeTweaks;
import com.canoestudio.retrofuturecore.tweak.TweakLoomPattern;

import crafttweaker.annotations.ZenRegister;
import crafttweaker.api.item.IIngredient;
import stanhebben.zenscript.annotations.Optional;
import stanhebben.zenscript.annotations.ZenClass;
import stanhebben.zenscript.annotations.ZenMethod;

import java.util.function.Predicate;

@ZenRegister
@ZenClass("mods.retrofuture.Loom")
public final class CtLoom {

    private static final String SYSTEM = RecipeTweaks.LOOM;

    private CtLoom() {
    }

    @ZenMethod
    public static void add(String pattern, @Optional IIngredient item) {
        if (pattern == null || pattern.isEmpty()) {
            Ct.error(SYSTEM, "add needs a pattern name.");
            return;
        }
        final TweakLoomPattern entry = new TweakLoomPattern(pattern, item == null ? null : Ct.ingredient(item));
        Ct.now(SYSTEM, "add " + pattern + (item == null ? "" : " for " + item.toCommandString()),
                () -> RecipeTweaks.LOOM_PATTERNS.add(entry));
    }

    @ZenMethod
    public static void remove(String pattern) {
        if (pattern == null || pattern.isEmpty()) {
            Ct.error(SYSTEM, "remove needs a pattern name.");
            return;
        }
        final String name = pattern;
        final Predicate<TweakLoomPattern> filter = entry -> entry.named(name);
        Ct.now(SYSTEM, "remove " + pattern, () -> RecipeTweaks.LOOM_PATTERNS.remove(filter));
    }

    @ZenMethod
    public static void removeAll() {
        Ct.now(SYSTEM, "remove all", RecipeTweaks.LOOM_PATTERNS::removeAll);
    }
}
