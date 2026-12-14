package com.canoestudio.retrofuturegamedrops.sulfurcaves;

import com.canoestudio.retrofuturecore.worldgen.FlatWorlds;
import com.canoestudio.retrofuturecore.worldgen.UndergroundBiomes;

import net.minecraft.block.state.IBlockState;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import net.minecraft.world.chunk.IChunkProvider;
import net.minecraft.world.gen.IChunkGenerator;
import net.minecraftforge.fml.common.IWorldGenerator;

import java.util.Random;

public final class SulfurCavesGen implements IWorldGenerator {

    @Override
    public void generate(Random random, int chunkX, int chunkZ, World world, IChunkGenerator generator, IChunkProvider provider) {
        if (!SulfurCaves.generates(world) || !SulfurCavesContent.blocksPresent()) {
            return;
        }
        if (FlatWorlds.isFlat(world) && !FlatWorlds.decoration(world)) {
            return;
        }
        populate(world, chunkX, chunkZ);
    }

    public static int populate(World world, int chunkX, int chunkZ) {
        int x0 = chunkX * 16 + 8, z0 = chunkZ * 16 + 8;
        boolean any = false;
        for (int x = x0; x < x0 + 16 && !any; x += 4) {
            for (int z = z0; z < z0 + 16 && !any; z += 4) {
                any = SulfurCaves.mask(world, x, z) != null || SulfurCaves.mask(world, x + 3, z + 3) != null;
            }
        }
        if (!any) {
            return 0;
        }
        // Caves & Cliffs' Game Drops edition lays the bands in its surface rules, before its ores and deepslate, and
        // names the biome itself.
        boolean terrainNames = SulfurCaves.terrainHasSulfurCaves(world);
        int changed = terrainNames ? 0 : bands(world, x0, z0);
        if (!terrainNames && !FlatWorlds.isFlat(world)) {
            registerBiome(world, x0, z0);
        }
        Random rand = new Random(LegacyRegions.mix(world.getSeed() ^ 0x26_02_5CL, chunkX, chunkZ));
        Features f = new Features(world, chunkX * 16, chunkZ * 16, rand);
        f.rootedSprings(x0, z0);
        f.pools(x0, z0);
        f.spikeClusters(x0, z0);
        f.spikes(x0, z0);
        f.settleSpikes();
        return changed;
    }

    static int bands(World world, int x0, int z0) {
        long seed = world.getSeed();
        int min = SulfurCaves.minY(world);
        IBlockState sulfur = SulfurCavesContent.block("sulfur").getDefaultState();
        IBlockState cinnabar = SulfurCavesContent.block("cinnabar").getDefaultState();
        BlockPos.MutableBlockPos m = new BlockPos.MutableBlockPos();
        int changed = 0;
        for (int x = x0; x < x0 + 16; x++) {
            for (int z = z0; z < z0 + 16; z++) {
                boolean[] mask = SulfurCaves.mask(world, x, z);
                if (mask == null) {
                    continue;
                }
                for (int i = 0; i < mask.length; i++) {
                    if (!mask[i]) {
                        continue;
                    }
                    int y = min + i;
                    IBlockState band = band(Noise.gradient(seed, x, y, z), sulfur, cinnabar);
                    if (band == null || !SulfurCaves.bandReplaceable(world.getBlockState(m.setPos(x, y, z)))) {
                        continue;
                    }
                    world.setBlockState(m, band, 2 | 16);
                    changed++;
                }
            }
        }
        return changed;
    }

    static void registerBiome(World world, int x0, int z0) {
        if (SulfurCavesContent.biome == null) {
            return;
        }
        int min = SulfurCaves.minY(world);
        for (int x = x0; x < x0 + 16; x++) {
            for (int z = z0; z < z0 + 16; z++) {
                boolean[] mask = SulfurCaves.mask(world, x, z);
                if (mask != null) {
                    UndergroundBiomes.setColumn(world, x, z, min, mask, SulfurCavesContent.biome);
                }
            }
        }
    }

    static IBlockState band(double v, IBlockState sulfur, IBlockState cinnabar) {
        if (v >= -0.4 && v <= -0.1) {
            return cinnabar;
        }
        if (v >= 0.0 && v <= 0.4) {
            return sulfur;
        }
        return v >= 0.4 ? cinnabar : null;
    }
}
