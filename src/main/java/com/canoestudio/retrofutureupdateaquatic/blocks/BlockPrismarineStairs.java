package com.canoestudio.retrofutureupdateaquatic.blocks;

import com.canoestudio.retrofuturecore.waterlog.Waterloggable;

import net.minecraft.block.BlockStairs;
import net.minecraft.block.state.IBlockState;

public final class BlockPrismarineStairs extends BlockStairs implements Waterloggable {

    BlockPrismarineStairs(IBlockState base) {
        super(base);
        this.useNeighborBrightness = true;
    }
}
