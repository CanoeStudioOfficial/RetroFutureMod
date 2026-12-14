package com.canoestudio.retrofuturegamedrops.iceblocks;

import com.canoestudio.retrofuturecore.waterlog.Waterloggable;

import net.minecraft.block.BlockStairs;
import net.minecraft.block.state.IBlockState;

public class BlockShapedStairs extends BlockStairs implements Waterloggable {

    private final boolean toolRequired;

    public BlockShapedStairs(IBlockState base, boolean toolRequired) {
        super(base);
        this.toolRequired = toolRequired;
        this.useNeighborBrightness = true;
        String tool = base.getBlock().getHarvestTool(base);
        if (tool != null) {
            setHarvestLevel(tool, base.getBlock().getHarvestLevel(base));
        }
    }

    @Override
    public boolean canHarvestBlock(net.minecraft.world.IBlockAccess world, net.minecraft.util.math.BlockPos pos,
                                   net.minecraft.entity.player.EntityPlayer player) {
        return BlockIceStone.toolRequired(this, this.toolRequired, world, pos, player);
    }
}
