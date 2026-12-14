package com.canoestudio.retrofuturenetherupdate.netherite;

import com.canoestudio.retrofuturecore.duplicate.DuplicateBlocks;
import com.canoestudio.retrofuturenetherupdate.ModConfig;
import com.canoestudio.retrofuturenetherupdate.common.Owners;

import net.minecraft.block.Block;
import net.minecraft.init.Blocks;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.DimensionType;
import net.minecraft.world.World;
import net.minecraft.world.chunk.IChunkProvider;
import net.minecraft.world.gen.IChunkGenerator;
import net.minecraftforge.fml.common.IWorldGenerator;

import java.util.Random;

final class AncientDebrisGeneration implements IWorldGenerator {

    @Override
    public void generate(Random random, int chunkX, int chunkZ, World world, IChunkGenerator generator, IChunkProvider provider) {
        // With another mod's debris kept visible (compat.duplicates THEIRS), only that one generates.
        if (!ModConfig.netherite.generate || world.provider.getDimensionType() != DimensionType.NETHER
                || DuplicateBlocks.isHidden(NetheriteContent.ancientDebris)) {
            return;
        }
        int x = chunkX * 16 + 8;
        int z = chunkZ * 16 + 8;
        // DepthAverageConfig(16, 8): rand(8) + rand(8) + 16 - 8.
        place(world, random, new BlockPos(x + random.nextInt(16), random.nextInt(8) + random.nextInt(8) + 8, z + random.nextInt(16)), 3);
        // TopSolidRangeConfig(8, 16, 128): 8 + rand(112).
        place(world, random, new BlockPos(x + random.nextInt(16), 8 + random.nextInt(112), z + random.nextInt(16)), 2);
    }

    static void place(World world, Random random, BlockPos centre, int size) {
        int count = random.nextInt(size + 1);
        for (int i = 0; i < count; i++) {
            int spread = Math.min(i, 7);
            BlockPos p = centre.add(offset(random, spread), offset(random, spread), offset(random, spread));
            if (replaceable(world.getBlockState(p).getBlock()) && !facesAir(world, p)) {
                world.setBlockState(p, NetheriteContent.ancientDebris.getDefaultState(), 2);
            }
        }
    }

    private static int offset(Random random, int spread) {
        return Math.round((random.nextFloat() - random.nextFloat()) * spread);
    }

    private static boolean replaceable(Block block) {
        return block == Blocks.NETHERRACK || block == Owners.ourBlock("basalt") && block != null
                || block == Owners.ourBlock("blackstone") && block != null;
    }

    private static boolean facesAir(World world, BlockPos pos) {
        for (EnumFacing face : EnumFacing.values()) {
            if (world.isAirBlock(pos.offset(face))) {
                return true;
            }
        }
        return false;
    }
}
