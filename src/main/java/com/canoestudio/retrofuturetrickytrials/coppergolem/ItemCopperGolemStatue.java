package com.canoestudio.retrofuturetrickytrials.coppergolem;

import net.minecraft.item.ItemBlock;

public class ItemCopperGolemStatue extends ItemBlock {

    public ItemCopperGolemStatue(BlockCopperGolemStatue block) {
        super(block);
        setHasSubtypes(true);
        setMaxDamage(0);
    }

    @Override
    public int getMetadata(int damage) {
        return BlockCopperGolemStatue.Pose.byId(damage).ordinal();
    }
}
