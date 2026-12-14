package com.canoestudio.retrofuturecore.shape;

import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.Entity;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.IBlockAccess;

import javax.annotation.Nullable;

public interface ShapedBlock {

    Shape getShape(IBlockState state, IBlockAccess world, BlockPos pos);

    default Shape getCollisionShape(IBlockState state, IBlockAccess world, BlockPos pos, @Nullable Entity entity) {
        return getShape(state, world, pos);
    }

    default Shape getRaytraceShape(IBlockState state, IBlockAccess world, BlockPos pos) {
        return getShape(state, world, pos);
    }
}
