package com.canoestudio.retrofuturecore.tweak;

import net.minecraft.item.ItemStack;
import net.minecraft.item.crafting.Ingredient;

import javax.annotation.Nullable;
import java.util.Locale;

public final class TweakLoomPattern {

    public final String pattern;
    @Nullable
    private final String alias;
    @Nullable
    public final Ingredient item;

    public TweakLoomPattern(String pattern, @Nullable Ingredient item) {
        this(pattern, null, item);
    }

    public TweakLoomPattern(String pattern, @Nullable String alias, @Nullable Ingredient item) {
        this.pattern = pattern.toLowerCase(Locale.ROOT);
        this.alias = alias == null ? null : alias.toLowerCase(Locale.ROOT);
        this.item = item;
    }

    public boolean named(String name) {
        String n = name.toLowerCase(Locale.ROOT);
        return this.pattern.equals(n) || n.equals(this.alias);
    }

    public boolean takes(ItemStack stack) {
        return this.item != null && !stack.isEmpty() && this.item.apply(stack);
    }
}
