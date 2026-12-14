package com.canoestudio.retrofuturecore.loot;

import net.minecraft.item.ItemStack;

import java.util.List;

@FunctionalInterface
public interface LootModifier {

    List<ItemStack> apply(List<ItemStack> generated, LootModifierContext context);
}
