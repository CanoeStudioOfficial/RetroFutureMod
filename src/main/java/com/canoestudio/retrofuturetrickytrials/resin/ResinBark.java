package com.canoestudio.retrofuturetrickytrials.resin;

import net.minecraft.block.state.IBlockState;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.IBlockAccess;

import javax.annotation.Nullable;

/**
 * Wood that holds resin without a full block face: another mod's tree whose bark stands back from the block's edge
 * (Dynamic Trees - Backport's thick pale oak trunk, whose outer blocks are partly air). A resin clump against it is held
 * as against a full face, and is drawn (and aimed at) {@code inset} pixels in, flat on the bark. Register with
 * {@link BlockResinClump#registerBark}. Since 1.3.0.
 */
@FunctionalInterface
public interface ResinBark {

    /**
     * @param wood  the block behind the clump
     * @param state its state
     * @param side  its side the clump is on
     * @return how many pixels in from the block's edge its bark is on that side (0 for a full face, at most 15), or
     * null if it holds no resin there
     */
    @Nullable
    Integer inset(IBlockAccess world, BlockPos wood, IBlockState state, EnumFacing side);
}
