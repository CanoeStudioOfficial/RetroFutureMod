package com.canoestudio.retrofuturecore.compat;

import com.canoestudio.retrofuturecore.waterlog.Waterlogging;

import net.minecraft.block.Block;
import net.minecraft.block.material.Material;
import net.minecraft.block.state.IBlockState;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;

public final class SeaSerpentWater {

    private SeaSerpentWater() {
    }

    public static boolean isWater(World world, BlockPos pos) {
        IBlockState state = world.getBlockState(pos);
        if (state.getMaterial() == Material.WATER) {
            return true;
        }
        if (state.getMaterial() == Material.AIR || !Waterlogging.isAvailable()) {
            return false;
        }
        return state.getCollisionBoundingBox(world, pos) == Block.NULL_AABB && Waterlogging.hasWater(world, pos);
    }
}
