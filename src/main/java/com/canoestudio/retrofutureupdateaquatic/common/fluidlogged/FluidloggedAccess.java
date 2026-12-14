package com.canoestudio.retrofutureupdateaquatic.common.fluidlogged;

import git.jbredwards.fluidlogged_api.api.util.FluidloggedUtils;

import net.minecraft.block.state.IBlockState;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;

public final class FluidloggedAccess {

    private FluidloggedAccess() {
    }

    public static IBlockState fluidOrReal(World world, BlockPos pos) {
        return FluidloggedUtils.getFluidOrReal(world, pos);
    }

    public static IBlockState fluidState(World world, BlockPos pos, IBlockState here) {
        return FluidloggedUtils.getFluidState(world, pos, here).getState();
    }
}
