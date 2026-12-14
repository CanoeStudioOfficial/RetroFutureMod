package com.canoestudio.retrofuturetrickytrials.common.building;

import com.canoestudio.retrofuturecore.waterlog.Waterloggable;

import net.minecraft.block.BlockStairs;
import net.minecraft.block.state.IBlockState;

public class BlockShapedStairs extends BlockStairs implements Waterloggable {

    public BlockShapedStairs(IBlockState base) {
        super(base);
        this.useNeighborBrightness = true;
        String tool = base.getBlock().getHarvestTool(base);
        if (tool != null) {
            setHarvestLevel(tool, base.getBlock().getHarvestLevel(base));
        }
    }
}
