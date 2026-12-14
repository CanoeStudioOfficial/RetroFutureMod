package com.canoestudio.retrofuturetrickytrials.palegarden;

import net.minecraft.block.state.IBlockState;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.IBlockAccess;

public interface CreakingHeartHost {

    BlockCreakingHeart.State heartState(IBlockState state);

    IBlockState withHeartState(IBlockState state, BlockCreakingHeart.State heart);

    boolean hasRequiredLogs(IBlockState state, IBlockAccess world, BlockPos pos);

    default int heartLight(IBlockState state) {
        return BlockCreakingHeart.glowLight(heartState(state));
    }

    default boolean resinWood(IBlockAccess world, BlockPos pos, IBlockState state) {
        return false;
    }

    default boolean resinFace(IBlockAccess world, BlockPos wood, EnumFacing side) {
        BlockPos clump = wood.offset(side);
        return com.canoestudio.retrofuturetrickytrials.resin.BlockResinClump.supported(world, clump, side.getOpposite());
    }

    default int resinDepth() {
        return 2;
    }
}
