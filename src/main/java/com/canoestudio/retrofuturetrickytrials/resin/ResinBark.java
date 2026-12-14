package com.canoestudio.retrofuturetrickytrials.resin;

import net.minecraft.block.state.IBlockState;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.IBlockAccess;

import javax.annotation.Nullable;

@FunctionalInterface
public interface ResinBark {

    @Nullable
    Integer inset(IBlockAccess world, BlockPos wood, IBlockState state, EnumFacing side);
}
