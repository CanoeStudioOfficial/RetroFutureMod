package com.canoestudio.retrofuturevillageandpillage.building;

import net.minecraft.block.BlockStairs;
import net.minecraft.block.state.IBlockState;

public final class BlockBuildingStairs extends BlockStairs implements com.canoestudio.retrofuturecore.waterlog.Waterloggable {

    BlockBuildingStairs(IBlockState base) {
        super(base);
        this.useNeighborBrightness = true;
    }
}
