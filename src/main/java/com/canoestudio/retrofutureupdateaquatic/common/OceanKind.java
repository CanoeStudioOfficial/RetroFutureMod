package com.canoestudio.retrofutureupdateaquatic.common;

import net.minecraft.init.Biomes;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import net.minecraft.world.biome.Biome;
import net.minecraft.world.gen.NoiseGeneratorSimplex;
import net.minecraftforge.common.BiomeDictionary;

import java.util.IdentityHashMap;
import java.util.Map;
import java.util.Random;

public enum OceanKind {
    WARM, LUKEWARM, NORMAL, COLD, FROZEN,
    NONE;

    private static final double WARM_ABOVE = 0.4, LUKEWARM_ABOVE = 0.2, COLD_BELOW = -0.2;

    private static final double SCALE = 1.0 / 768.0;

    private static final Map<Biome, OceanKind> REGISTERED = new IdentityHashMap<Biome, OceanKind>();

    private static long noiseSeed;
    private static NoiseGeneratorSimplex noise;

    private static volatile RealTemperatures realTemperatures;

    public interface RealTemperatures {
        boolean at(World world, int x, int z);
    }

    public static void register(Biome biome, OceanKind kind) {
        REGISTERED.put(biome, kind);
    }

    public static void useRealTemperatures(RealTemperatures rule) {
        realTemperatures = rule;
    }

    public static OceanKind at(World world, BlockPos pos) {
        String modern = ModernWorlds.biomeAt(world, pos);
        if (modern != null) {
            return ofModern(modern);
        }
        return of(world, world.getBiome(pos), pos.getX(), pos.getZ());
    }

    public static OceanKind of(World world, Biome biome, int x, int z) {
        if ((biome == Biomes.OCEAN || biome == Biomes.DEEP_OCEAN) && !REGISTERED.containsKey(biome)) {
            String modern = ModernWorlds.biomeAt(world, new BlockPos(x, world.getSeaLevel() - 1, z));
            if (modern != null) {
                OceanKind kind = ofModern(modern);
                return kind == NONE ? NORMAL : kind;
            }
        }
        RealTemperatures rule = realTemperatures;
        if ((biome == Biomes.OCEAN || biome == Biomes.DEEP_OCEAN) && rule != null && rule.at(world, x, z)) {
            return NORMAL;
        }
        return of(biome, world.getSeed(), x, z);
    }

    public static OceanKind of(Biome biome, long seed, int x, int z) {
        OceanKind kind = REGISTERED.get(biome);
        if (kind != null) {
            return kind;
        }
        if (biome == Biomes.FROZEN_OCEAN) {
            return FROZEN;
        }
        if (!BiomeDictionary.hasType(biome, BiomeDictionary.Type.OCEAN)) {
            return NONE;
        }
        if (BiomeDictionary.hasType(biome, BiomeDictionary.Type.SNOWY)) {
            return FROZEN;
        }
        return fromNoise(seed, x, z);
    }

    public static OceanKind ofModern(String id) {
        switch (id) {
            case "warm_ocean":
            case "deep_warm_ocean":
                return WARM;
            case "lukewarm_ocean":
            case "deep_lukewarm_ocean":
                return LUKEWARM;
            case "ocean":
            case "deep_ocean":
                return NORMAL;
            case "cold_ocean":
            case "deep_cold_ocean":
                return COLD;
            case "frozen_ocean":
            case "deep_frozen_ocean":
                return FROZEN;
            default:
                return NONE;
        }
    }

    public static OceanKind fromNoise(long seed, int x, int z) {
        double t = temperature(seed, x, z);
        if (t > WARM_ABOVE) {
            return WARM;
        }
        if (t > LUKEWARM_ABOVE) {
            return LUKEWARM;
        }
        if (t < COLD_BELOW) {
            return COLD;
        }
        return NORMAL;
    }

    public static synchronized double temperature(long seed, int x, int z) {
        if (noise == null || noiseSeed != seed) {
            // A salt keeps this independent of every other noise seeded from the world seed.
            noise = new NoiseGeneratorSimplex(new Random(seed ^ 0x0CEA7E3A9L));
            noiseSeed = seed;
        }
        return noise.getValue(x * SCALE, z * SCALE);
    }

    public boolean isWarmish() {
        return this == WARM || this == LUKEWARM;
    }

    public boolean isOcean() {
        return this != NONE;
    }
}
