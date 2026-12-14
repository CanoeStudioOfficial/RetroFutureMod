package com.canoestudio.retrofuturelushcave.height.compat;

import com.canoestudio.retrofuturelushcave.height.Heights;
import com.canoestudio.retrofuturelushcave.terrain.ModernGenerator;
import net.minecraft.block.Block;
import net.minecraft.block.material.Material;
import net.minecraft.block.state.IBlockState;
import net.minecraft.init.Blocks;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import net.minecraft.world.WorldServer;
import net.minecraft.world.biome.Biome;
import net.minecraft.world.gen.ChunkProviderServer;

public final class MowzieHooks {

    private static final int SHIPPED_HEIGHT_MAX = 100;

    private MowzieHooks() {
    }

    public static int findGenHeight(World world, BlockPos pos, int heightMax, int heightMin) {
        if (!modern(world)) {
            return legacy(world, pos, heightMax, heightMin);
        }
        if (heightMax == SHIPPED_HEIGHT_MAX) {
            heightMax = Heights.maxY(world) - 1;
        }
        Biome biome = world.getBiome(pos);
        IBlockState top = biome.topBlock;
        IBlockState filler = biome.fillerBlock;
        int x = pos.getX();
        int z = pos.getZ();
        // A few attempts per 20 x 20 chunks: the whole column is cheap, and needs no height map.
        BlockPos.MutableBlockPos at = new BlockPos.MutableBlockPos();
        for (int y = Heights.maxY(world) - 1; y > heightMin; y--) {
            IBlockState state = world.getBlockState(at.setPos(x, y, z));
            // 1.18's trees are already there when Mowzie's pre-populate placement runs (1.12's grow later, in the
            // decoration): its search would stop at their leaves. A trunk still fails, as any other block.
            if (!state.isFullBlock() || state.getMaterial() == Material.LEAVES) {
                continue;
            }
            if (y > heightMax) {
                return -1;
            }
            if (state != top && state != filler && !ground(state)) {
                return -1;
            }
            return y - pos.getY();
        }
        return -1;
    }

    private static int legacy(World world, BlockPos pos, int heightMax, int heightMin) {
        IBlockState topBlock = world.getBiome(pos).topBlock;
        IBlockState fillerBlock = world.getBiome(pos).fillerBlock;
        IBlockState stone = Blocks.STONE.getDefaultState();
        for (int y = heightMax - pos.getY(); y > heightMin - pos.getY(); --y) {
            if (!world.getBlockState(pos.add(0, y, 0)).isFullBlock()) {
                continue;
            }
            IBlockState firstFullBlock = world.getBlockState(pos.add(0, y, 0));
            if (firstFullBlock != topBlock && firstFullBlock != fillerBlock && firstFullBlock != stone) {
                break;
            }
            return y;
        }
        return -1;
    }

    private static boolean ground(IBlockState state) {
        Block b = state.getBlock();
        return b == Blocks.GRASS || b == Blocks.DIRT || b == Blocks.STONE || b == Blocks.SNOW || b == Blocks.PACKED_ICE
                || b == Blocks.ICE || b == Blocks.GRAVEL || b == Blocks.SAND || b == Blocks.MYCELIUM
                || b == Blocks.HARDENED_CLAY || b == Blocks.STAINED_HARDENED_CLAY || b == Blocks.CLAY;
    }

    private static boolean modern(World world) {
        if (!(world instanceof WorldServer)) {
            return false;
        }
        ChunkProviderServer provider = ((WorldServer) world).getChunkProvider();
        return provider != null && provider.chunkGenerator instanceof ModernGenerator;
    }
}
