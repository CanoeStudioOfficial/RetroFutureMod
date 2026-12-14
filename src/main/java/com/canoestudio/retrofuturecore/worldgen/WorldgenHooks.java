package com.canoestudio.retrofuturecore.worldgen;

import net.minecraft.init.Biomes;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.biome.Biome;
import net.minecraft.world.biome.BiomeProvider;
import net.minecraft.world.gen.layer.GenLayer;
import net.minecraft.world.gen.layer.IntCache;
import net.minecraftforge.fml.relauncher.ReflectionHelper;

import javax.annotation.Nullable;
import java.lang.reflect.Field;
import java.util.List;
import java.util.Random;

public final class WorldgenHooks {

    private static final Field GEN_BIOMES = ReflectionHelper.findField(BiomeProvider.class, "genBiomes", "field_76944_d");

    static volatile boolean layers116;

    private WorldgenHooks() {
    }

    public static boolean similarBiomes(int a, int b) {
        if (a == b) {
            return true;
        }
        Biome x = Biome.getBiome(a);
        Biome y = Biome.getBiome(b);
        if (x == null || y == null) {
            return false;
        }
        boolean px = x == Biomes.MESA_ROCK || x == Biomes.MESA_CLEAR_ROCK;
        boolean py = y == Biomes.MESA_ROCK || y == Biomes.MESA_CLEAR_ROCK;
        if (layers116) {
            return px || py ? px && py : x.getBiomeClass() == y.getBiomeClass();
        }
        // 1.12.2's own.
        if (!px) {
            return x == y || x.getBiomeClass() == y.getBiomeClass();
        }
        return py;
    }

    public static boolean canBeNeighbors(int a, int b) {
        if (layers116 || similarBiomes(a, b)) {
            return true;
        }
        // 1.12.2's own.
        Biome x = Biome.getBiome(a);
        Biome y = Biome.getBiome(b);
        if (x != null && y != null) {
            Biome.TempCategory tx = x.getTempCategory();
            Biome.TempCategory ty = y.getTempCategory();
            return tx == ty || tx == Biome.TempCategory.MEDIUM || ty == Biome.TempCategory.MEDIUM;
        }
        return false;
    }

    @Nullable
    public static BlockPos findBiomePosition(BiomeProvider provider, int x, int z, int range, List<Biome> biomes, Random random) {
        if (!StructurePlacements.isAtLeast("1.13")) {
            return findBiomePosition112(provider, x, z, range, biomes, random);
        }
        int x0 = x - range >> 2;
        int z0 = z - range >> 2;
        int w = (x + range >> 2) - x0 + 1;
        int h = (z + range >> 2) - z0 + 1;
        Biome[] cells = provider.getBiomesForGeneration(null, x0, z0, w, h);
        BlockPos found = null;
        int count = 0;
        for (int i = 0; i < w * h; i++) {
            if (biomes.contains(cells[i])) {
                if (found == null || random.nextInt(count + 1) == 0) {
                    found = new BlockPos(x0 + i % w << 2, 0, z0 + i / w << 2);
                }
                count++;
            }
        }
        return found;
    }

    @Nullable
    static BlockPos findBiomePosition112(BiomeProvider provider, int x, int z, int range, List<Biome> biomes, Random random) {
        IntCache.resetIntCache();
        int i = x - range >> 2;
        int j = z - range >> 2;
        int k = x + range >> 2;
        int l = z + range >> 2;
        int i1 = k - i + 1;
        int j1 = l - j + 1;
        GenLayer genBiomes;
        try {
            genBiomes = (GenLayer) GEN_BIOMES.get(provider);
        } catch (IllegalAccessException e) {
            throw new IllegalStateException(e);
        }
        int[] aint = genBiomes.getInts(i, j, i1, j1);
        BlockPos blockpos = null;
        int k1 = 0;
        for (int l1 = 0; l1 < i1 * j1; ++l1) {
            int i2 = i + l1 % i1 << 2;
            int j2 = j + l1 / i1 << 2;
            Biome biome = Biome.getBiome(aint[l1]);
            if (biomes.contains(biome) && (blockpos == null || random.nextInt(k1 + 1) == 0)) {
                blockpos = new BlockPos(i2, 0, j2);
                ++k1;
            }
        }
        return blockpos;
    }

    public static boolean villageBiomes(BiomeProvider provider, int x, int z, int radius, List<Biome> allowed) {
        if (radius != 0 || !StructurePlacements.isAtLeast("1.13")) {
            return provider.areBiomesViable(x, z, radius, allowed);
        }
        Biome biome = StructurePlacements.biomeAt(provider, x >> 4, z >> 4);
        return biome != null && allowed.contains(biome);
    }
}
