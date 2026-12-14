package com.canoestudio.retrofuturecore.block;

import net.minecraft.block.Block;
import net.minecraft.item.ItemStack;

public class ItemTestBlock extends ItemJigsaw {

    public ItemTestBlock(Block block) {
        super(block);
        setHasSubtypes(true);
        setMaxDamage(0);
    }

    @Override
    public int getMetadata(int damage) {
        return TestBlockMode.byId(damage).ordinal();
    }

    public static ItemStack stack(TestBlockMode mode) {
        return new ItemStack(CoreBlocks.testBlockItem, 1, mode.ordinal());
    }
}
