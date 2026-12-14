package com.canoestudio.retrofuturelushcave.common;

import com.canoestudio.retrofuturecore.waterlog.Waterloggable;
import net.minecraft.block.BlockStairs;
import net.minecraft.block.state.IBlockState;

public class BlockCCStairs extends BlockStairs implements Waterloggable {

    public BlockCCStairs(IBlockState model) {
        super(model);
        this.useNeighborBrightness = true;
    }
}
