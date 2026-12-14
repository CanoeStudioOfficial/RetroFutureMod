package com.canoestudio.retrofuturetrickytrials.copper;

import com.canoestudio.retrofuturecore.wood.WoodBlocks;

import net.minecraft.block.Block;
import net.minecraft.block.state.IBlockState;

public final class DoorWater {

    private DoorWater() {
    }

    public static boolean displaced(IBlockState state) {
        Block block = state.getBlock();
        return !(block instanceof CopperBlocks.Door || block instanceof WoodBlocks.Door);
    }
}
