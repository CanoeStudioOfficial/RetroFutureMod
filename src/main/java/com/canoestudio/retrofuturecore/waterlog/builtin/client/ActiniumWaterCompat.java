package com.canoestudio.retrofuturecore.waterlog.builtin.client;

import com.canoestudio.retrofuturecore.waterlog.builtin.BuiltinWater;
import com.canoestudio.retrofuturecore.waterlog.builtin.Holders;
import com.canoestudio.retrofuturecore.waterlog.builtin.WaterHooks;
import com.canoestudio.retrofuturecore.waterlog.builtin.WaterStore;

import net.minecraft.block.Block;
import net.minecraft.block.material.Material;
import net.minecraft.block.state.IBlockState;
import net.minecraft.util.BlockRenderLayer;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.IBlockAccess;

public final class ActiniumWaterCompat {

    private ActiniumWaterCompat() {
    }

    public static boolean forceVanilla(Block block) {
        return block != null && BuiltinWater.activeClient() && Holders.holds(block);
    }

    public static IBlockState waterIdentity(IBlockAccess access, BlockPos pos, IBlockState state,
                                            BlockRenderLayer layer) {
        if (access == null || state == null || layer != BlockRenderLayer.TRANSLUCENT
                || !BuiltinWater.activeClient() || state.getMaterial() == Material.WATER
                || !Holders.holds(state.getBlock()) || WaterHooks.ownTranslucent(state)) {
            return state;
        }
        return WaterStore.has(access, pos) ? WaterHooks.WATER : state;
    }
}
