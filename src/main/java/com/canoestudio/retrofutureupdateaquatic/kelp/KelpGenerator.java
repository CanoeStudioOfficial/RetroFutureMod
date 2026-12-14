package com.canoestudio.retrofutureupdateaquatic.kelp;

import com.canoestudio.retrofutureupdateaquatic.ModConfig;
import com.canoestudio.retrofutureupdateaquatic.common.ModernWorlds;
import com.canoestudio.retrofutureupdateaquatic.common.OceanKind;

import com.canoestudio.retrofuturecore.waterlog.Waterlogging;
import com.canoestudio.retrofuturecore.worldgen.FlatWorlds;

import net.minecraft.block.state.IBlockState;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import net.minecraft.world.biome.Biome;
import net.minecraft.world.chunk.IChunkProvider;
import net.minecraft.world.gen.IChunkGenerator;
import net.minecraft.world.gen.NoiseGeneratorPerlin;
import net.minecraftforge.common.BiomeDictionary;
import net.minecraftforge.fml.common.IWorldGenerator;

import java.util.Random;

public final class KelpGenerator implements IWorldGenerator {

    private static final NoiseGeneratorPerlin INFO_NOISE = new NoiseGeneratorPerlin(new Random(2345L), 1);

    @Override
    public void generate(Random random, int chunkX, int chunkZ, World world, IChunkGenerator generator, IChunkProvider provider) {
        if (!KelpContent.enabled() || !ModConfig.kelp.generate || !world.provider.isSurfaceWorld()
                || ModernWorlds.placesFeatures(world, generator) || !FlatWorlds.decoration(world)) {
            // Caves & Cliffs' 1.18 generator places 1.18.2's own kelp and seagrass in its oceans, rivers and swamps;
            // a superflat world without decoration gets no features.
            return;
        }
        BlockPos center = new BlockPos(chunkX * 16 + 8, 0, chunkZ * 16 + 8);
        Biome biome = world.getBiome(center.add(8, 0, 8));
        OceanKind kind = OceanKind.at(world, center.add(8, 0, 8));
        boolean deep = biome.getBaseHeight() < -1.5F;

        int kelpRatio = 0;
        int seagrass = 0;
        double tall = 0.3;
        switch (kind) {
            case WARM:
                seagrass = 80;
                break;
            case LUKEWARM:
                kelpRatio = 80;
                seagrass = 80;
                tall = deep ? 0.8 : 0.3;
                break;
            case NORMAL:
                kelpRatio = 80;
                seagrass = 48;
                tall = deep ? 0.8 : 0.3;
                break;
            case COLD:
                kelpRatio = 120;
                seagrass = deep ? 40 : 32;
                tall = deep ? 0.8 : 0.3;
                break;
            case FROZEN:
                break;
            default:
                if (BiomeDictionary.hasType(biome, BiomeDictionary.Type.RIVER)) {
                    seagrass = 48;
                    tall = 0.4;
                } else if (BiomeDictionary.hasType(biome, BiomeDictionary.Type.SWAMP)) {
                    seagrass = 64;
                    tall = 0.6;
                }
                break;
        }

        if (kelpRatio > 0) {
            int tries = (int) Math.ceil(INFO_NOISE.getValue(center.getX() / 80.0, center.getZ() / 80.0) * kelpRatio);
            for (int i = 0; i < tries; i++) {
                BlockPos floor = oceanFloor(world, center.getX() + random.nextInt(16), center.getZ() + random.nextInt(16));
                OceanKind here = OceanKind.at(world, floor);
                if (here != OceanKind.WARM && here != OceanKind.FROZEN && here.isOcean()) {
                    kelpColumn(world, floor, random);
                }
            }
        }
        for (int i = 0; i < seagrass; i++) {
            int x = center.getX() + random.nextInt(16);
            int z = center.getZ() + random.nextInt(16);
            seagrassAt(world, oceanFloor(world, x, z), random, tall);
        }
    }

    public static BlockPos oceanFloor(World world, int x, int z) {
        int y = world.getHeight(x, z);
        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos(x, y, z);
        while (pos.getY() > 0) {
            pos.setY(pos.getY() - 1);
            if (world.getBlockState(pos).getMaterial().blocksMovement()) {
                return pos.up();
            }
        }
        return new BlockPos(x, 0, z);
    }

    public static boolean kelpColumn(World world, BlockPos floor, Random random) {
        BlockKelp top = KelpContent.kelp();
        BlockKelp plant = KelpContent.kelpPlant();
        if (!BlockKelp.isVanillaWaterSource(world, floor)) {
            return false;
        }
        int height = 1 + random.nextInt(10);
        BlockPos pos = floor;
        boolean placed = false;
        for (int l = 0; l <= height; l++) {
            if (BlockKelp.isVanillaWaterSource(world, pos) && BlockKelp.isVanillaWaterSource(world, pos.up()) && plant.hasSupport(world, pos)) {
                if (l == height) {
                    // 1.14.4 gives a generated top age 0-22; here 0-13 of 16.
                    Waterlogging.placeKeepingWater(world, pos, top.getDefaultState().withProperty(BlockKelp.AGE, random.nextInt(14)), 2);
                } else {
                    Waterlogging.placeKeepingWater(world, pos, plant.getDefaultState(), 2);
                }
                placed = true;
            } else {
                if (l > 0) {
                    BlockPos below = pos.down();
                    if (top.hasSupport(world, below) && world.getBlockState(below.down()).getBlock() != top) {
                        Waterlogging.placeKeepingWater(world, below, top.getDefaultState().withProperty(BlockKelp.AGE, random.nextInt(14)), 2);
                    }
                }
                break;
            }
            pos = pos.up();
        }
        return placed;
    }

    public static boolean seagrassAt(World world, BlockPos floor, Random random, double tallChance) {
        BlockSeagrass shortForm = KelpContent.seagrass();
        BlockSeagrass tallForm = KelpContent.tallSeagrass();
        if (!BlockKelp.isVanillaWaterSource(world, floor) || !BlockSeagrass.solidGround(world, floor.down())) {
            return false;
        }
        if (random.nextDouble() < tallChance) {
            if (BlockKelp.isVanillaWaterSource(world, floor.up())) {
                IBlockState lower = tallForm.getDefaultState().withProperty(BlockSeagrass.HALF, BlockSeagrass.Half.LOWER);
                Waterlogging.placeKeepingWater(world, floor, lower, 2);
                Waterlogging.placeKeepingWater(world, floor.up(), lower.withProperty(BlockSeagrass.HALF, BlockSeagrass.Half.UPPER), 2);
                return true;
            }
            return false;
        }
        Waterlogging.placeKeepingWater(world, floor, shortForm.getDefaultState(), 2);
        return true;
    }
}
