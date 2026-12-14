package com.canoestudio.retrofuturecore.tweak;

import net.minecraft.item.ItemStack;

public final class TweakRawOreRecipe {

    public final String mod;
    public final ItemStack raw;

    public TweakRawOreRecipe(String mod, ItemStack raw) {
        this.mod = mod;
        this.raw = raw;
    }
}
