package com.canoestudio.retrofuturevillageandpillage.fox;

import com.canoestudio.retrofuturevillageandpillage.ModConfig;

import net.minecraft.block.state.IBlockState;
import net.minecraft.init.Biomes;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import net.minecraft.world.biome.Biome;
import net.minecraft.world.chunk.IChunkProvider;
import net.minecraft.world.gen.IChunkGenerator;
import net.minecraftforge.common.BiomeDictionary;
import net.minecraftforge.fml.common.IWorldGenerator;

import java.util.Arrays;
import java.util.HashSet;
import java.util.Random;
import java.util.Set;

public class BerryBushGenerator implements IWorldGenerator {

    private static final int ATTEMPTS = 64;

    @Override
    public void generate(Random random, int chunkX, int chunkZ, World world, IChunkGenerator generator,
                         IChunkProvider provider) {
        if (!ModConfig.foxes.generateBushes || FoxContent.bush == null || !world.provider.isSurfaceWorld()) {
            return;
        }
        // Superflat decorates only with its preset's "decoration", as 1.12.2's flat generator.
        if (!com.canoestudio.retrofuturecore.worldgen.FlatWorlds.decoration(world)) {
            return;
        }
        // A world generator that places 1.18's features (Caves & Cliffs Backport's) places these bushes itself.
        if (com.canoestudio.retrofuturecore.worldgen.FeatureSource.places(world, "1.14")) {
            return;
        }
        int baseX = chunkX * 16 + 8;
        int baseZ = chunkZ * 16 + 8;
        Biome biome = world.getBiome(new BlockPos(baseX, 0, baseZ));
        if (!BiomeDictionary.hasType(biome, BiomeDictionary.Type.CONIFEROUS) || blacklisted(biome)) {
            return;
        }

        if (rare(biome)) {
            int chance = ModConfig.foxes.rarePatchChance;
            if (chance > 0 && random.nextInt(chance) == 0) {
                patch(world, random, baseX, baseZ);
            }
        } else {
            for (int i = 0; i < ModConfig.foxes.taigaPatchesPerChunk; i++) {
                patch(world, random, baseX, baseZ);
            }
        }
    }

    static boolean rare(Biome biome) {
        return FoxContent.isSnowy(biome) || biome == Biomes.REDWOOD_TAIGA || biome == Biomes.REDWOOD_TAIGA_HILLS
                || biome == Biomes.MUTATED_REDWOOD_TAIGA || biome == Biomes.MUTATED_REDWOOD_TAIGA_HILLS;
    }

    private static boolean blacklisted(Biome biome) {
        String[] list = ModConfig.foxes.bushBiomeBlacklist;
        if (list.length == 0) {
            return false;
        }
        Set<String> set = new HashSet<String>(Arrays.asList(list));
        return set.contains(String.valueOf(biome.getRegistryName()));
    }

    static int patch(World world, Random random, int baseX, int baseZ) {
        // A column in the 16x16 square population decorates, which starts 8 blocks into this chunk;
        // the 7-block spread around it then stays inside the 2x2 chunks that are loaded.
        int x = baseX + random.nextInt(16);
        int z = baseZ + random.nextInt(16);
        int surface = world.getHeight(x, z);
        if (surface <= 0) {
            return 0;
        }
        BlockPos center = new BlockPos(x, random.nextInt(surface * 2), z);
        IBlockState ripe = FoxContent.bush.getDefaultState().withProperty(BlockSweetBerryBush.AGE, BlockSweetBerryBush.MAX_AGE);

        int placed = 0;
        for (int i = 0; i < ATTEMPTS; i++) {
            BlockPos at = center.add(random.nextInt(8) - random.nextInt(8), random.nextInt(4) - random.nextInt(4),
                    random.nextInt(8) - random.nextInt(8));
            if (at.getY() > 0 && at.getY() < 255 && world.isAirBlock(at)
                    && FoxContent.bush.canGrowOn(world.getBlockState(at.down()))) {
                world.setBlockState(at, ripe, 2);
                placed++;
            }
        }
        return placed;
    }
}
