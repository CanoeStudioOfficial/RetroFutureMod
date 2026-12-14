package com.canoestudio.retrofuturecore.terrain;

import com.canoestudio.retrofuturecore.RetroFutureCore;

import net.minecraft.util.math.ChunkPos;
import net.minecraft.world.World;
import net.minecraft.world.biome.BiomeProvider;
import net.minecraft.world.gen.IChunkGenerator;

import javax.annotation.Nullable;
import java.lang.reflect.Field;
import java.lang.reflect.Method;

public final class RtgTerrain implements ColumnTerrain {

    private static final String GENERATOR = "rtg.world.gen.ChunkGeneratorRTG";

    private final World world;
    private final Object generator;
    private final Method landscape;
    private final Field noise;
    private final int seaLevel;

    private float[] lastNoise;
    private long lastKey = Long.MIN_VALUE;

    private RtgTerrain(World world, Object generator, Method landscape, Field noise) {
        this.world = world;
        this.generator = generator;
        this.landscape = landscape;
        this.noise = noise;
        this.seaLevel = world.getSeaLevel();
    }

    public static boolean handles(@Nullable IChunkGenerator generator) {
        return generator != null && GENERATOR.equals(generator.getClass().getName());
    }

    @Nullable
    public static RtgTerrain of(World world, IChunkGenerator generator) {
        try {
            Method landscape = generator.getClass().getMethod("getLandscape", BiomeProvider.class, ChunkPos.class);
            Field noise = landscape.getReturnType().getField("noise");
            RetroFutureCore.LOGGER.info("Planning 1.14 structures on Realistic Terrain Generation's terrain.");
            return new RtgTerrain(world, generator, landscape, noise);
        } catch (Exception e) {
            RetroFutureCore.LOGGER.warn("Realistic Terrain Generation's landscape could not be read, so structures "
                    + "planned ahead in its worlds stay 1.12.2's.", e);
            return null;
        }
    }

    private int ground(int x, int z) throws Exception {
        long key = ((long) (x >> 4) << 32) ^ ((z >> 4) & 0xFFFFFFFFL);
        if (key != this.lastKey) {
            Object chunk = this.landscape.invoke(this.generator, this.world.getBiomeProvider(),
                    new ChunkPos(x >> 4, z >> 4));
            this.lastNoise = (float[]) this.noise.get(chunk);
            this.lastKey = key;
        }
        return (int) this.lastNoise[(x & 15) * 16 + (z & 15)];
    }

    @Override
    public int height(int x, int z) {
        try {
            // Water fills everything below sea level that the ground does not.
            return Math.max(ground(x, z), this.seaLevel - 1) + 1;
        } catch (Exception e) {
            RetroFutureCore.LOGGER.warn("Reading Realistic Terrain Generation's landscape failed at {}, {}.", x, z, e);
            return this.seaLevel;
        }
    }

    @Override
    public int floor(int x, int z) {
        try {
            return ground(x, z) + 1;
        } catch (Exception e) {
            RetroFutureCore.LOGGER.warn("Reading Realistic Terrain Generation's landscape failed at {}, {}.", x, z, e);
            return this.seaLevel;
        }
    }

    @Override
    public boolean wet(int x, int z) {
        try {
            return ground(x, z) < this.seaLevel - 1;
        } catch (Exception e) {
            return false;
        }
    }
}
