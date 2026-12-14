package com.canoestudio.retrofutureupdateaquatic.common;

import net.minecraft.block.state.IBlockState;

import javax.annotation.Nullable;

public interface PseudoWaterBlock {

    boolean isPseudoWater();

    default boolean isWater(IBlockState state) {
        return PseudoWater.isWater(state);
    }

    @Nullable
    default IBlockState drained(IBlockState state) {
        return state.getPropertyKeys().contains(PseudoWater.WATERLOGGED) && state.getValue(PseudoWater.WATERLOGGED)
                ? state.withProperty(PseudoWater.WATERLOGGED, false) : null;
    }

    @Nullable
    default IBlockState filled(IBlockState state) {
        return state.getPropertyKeys().contains(PseudoWater.WATERLOGGED) && !state.getValue(PseudoWater.WATERLOGGED)
                ? state.withProperty(PseudoWater.WATERLOGGED, true) : null;
    }
}
