package com.canoestudio.retrofuturevillageandpillage.block;

import net.minecraft.block.Block;
import net.minecraft.item.ItemBlock;
import net.minecraft.item.ItemStack;

public class ItemBlockWorkstation extends ItemBlock {

    private final String fallbackName;

    public ItemBlockWorkstation(Block block) {
        super(block);
        this.fallbackName = Names.titleCase(block.getRegistryName());
    }

    @Override
    public String getItemStackDisplayName(ItemStack stack) {
        return Names.translateOr(getTranslationKey(stack) + ".name", this.fallbackName);
    }
}
