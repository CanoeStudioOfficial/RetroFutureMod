package com.canoestudio.retrofuturecore.light.client;

import com.canoestudio.retrofuturecore.light.LightEngine;
import net.minecraft.block.Block;
import net.minecraft.block.BlockFarmland;
import net.minecraft.block.BlockGrassPath;
import net.minecraft.block.BlockSlab;
import net.minecraft.block.BlockStairs;
import net.minecraft.block.state.IBlockState;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.ChunkCache;
import net.minecraft.world.EnumSkyBlock;
import net.minecraft.world.World;

public final class LightShapes {

    private static final EnumFacing[] FACES = EnumFacing.values();

    private LightShapes() {
    }

    public static int cache(ChunkCache cache, EnumSkyBlock type, BlockPos pos) {
        if (!LightEngine.active()) {
            return -1;
        }
        net.minecraft.client.multiplayer.WorldClient w = net.minecraft.client.Minecraft.getMinecraft().world;
        if (type == EnumSkyBlock.SKY && (w == null || !w.provider.hasSkyLight())) {
            return -1;
        }
        IBlockState state = cache.getBlockState(pos);
        return state.useNeighborBrightness() ? rule(cache, state, type, pos) : -1;
    }

    public static int world(World world, EnumSkyBlock type, BlockPos pos) {
        if (!LightEngine.active() || type == EnumSkyBlock.SKY && !world.provider.hasSkyLight()
                || !world.isBlockLoaded(pos)) {
            return -1;
        }
        IBlockState state = world.getBlockState(pos);
        return state.useNeighborBrightness() ? rule(world, state, type, pos) : -1;
    }

    private static int rule(Object access, IBlockState state, EnumSkyBlock type, BlockPos pos) {
        int light = raw(access, type, pos);
        Block block = state.getBlock();
        for (int i = 0; i < FACES.length && light < 15; i++) {
            EnumFacing face = FACES[i];
            if (!open(state, block, face)) {
                continue;
            }
            int n = raw(access, type, pos.offset(face));
            light = Math.max(light, type == EnumSkyBlock.SKY && face == EnumFacing.UP && n == 15 ? 15 : n - 1);
        }
        return light;
    }

    private static int raw(Object access, EnumSkyBlock type, BlockPos pos) {
        return access instanceof ChunkCache ? ((ChunkCache) access).getLightFor(type, pos)
                : ((World) access).getLightFor(type, pos);
    }

    private static boolean open(IBlockState state, Block block, EnumFacing face) {
        if (block instanceof BlockSlab) {
            if (((BlockSlab) block).isDouble() || !state.getPropertyKeys().contains(BlockSlab.HALF)) {
                return face.getAxis() != EnumFacing.Axis.Y;
            }
            return face.getAxis() != EnumFacing.Axis.Y
                    || face == (state.getValue(BlockSlab.HALF) == BlockSlab.EnumBlockHalf.TOP ? EnumFacing.DOWN : EnumFacing.UP);
        }
        if (block instanceof BlockStairs) {
            if (!state.getPropertyKeys().contains(BlockStairs.HALF)) {
                return face.getAxis() != EnumFacing.Axis.Y;
            }
            return face.getAxis() != EnumFacing.Axis.Y
                    || face == (state.getValue(BlockStairs.HALF) == BlockStairs.EnumHalf.TOP ? EnumFacing.DOWN : EnumFacing.UP);
        }
        if (block instanceof BlockFarmland || block instanceof BlockGrassPath) {
            return face != EnumFacing.DOWN;
        }
        // Other blocks marked this way let light through (glass, leaves, modded shapes): every side.
        return true;
    }
}
