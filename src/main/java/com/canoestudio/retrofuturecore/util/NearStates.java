package com.canoestudio.retrofuturecore.util;

import net.minecraft.block.state.IBlockState;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import net.minecraft.world.chunk.Chunk;

public final class NearStates {

    private NearStates() {
    }

    public static Chunk chunk(World world, BlockPos pos) {
        return world.getChunk(pos);
    }

    public static IBlockState state(World world, Chunk chunk, BlockPos pos) {
        if (pos.getX() >> 4 == chunk.x && pos.getZ() >> 4 == chunk.z && !world.isOutsideBuildHeight(pos)) {
            return chunk.getBlockState(pos);
        }
        return world.getBlockState(pos);
    }
}
