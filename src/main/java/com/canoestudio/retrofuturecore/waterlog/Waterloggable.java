package com.canoestudio.retrofuturecore.waterlog;

import net.minecraft.block.state.IBlockState;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.IBlockAccess;
import net.minecraft.world.World;

public interface Waterloggable {

    enum Need {
        OPTIONAL,
        REQUIRED
    }

    default Need waterNeed(IBlockState state) {
        return Need.OPTIONAL;
    }

    default boolean canHoldWater(IBlockState state, IBlockAccess world, BlockPos pos) {
        return true;
    }

    default boolean acceptsFlowingWater(IBlockState state) {
        return false;
    }

    @javax.annotation.Nullable
    default Boolean waterFlowsThrough(IBlockState state, IBlockAccess world, BlockPos pos, net.minecraft.util.EnumFacing side) {
        return null;
    }

    default void onWaterChanged(World world, BlockPos pos, IBlockState state, boolean hasWater) {
    }
}
