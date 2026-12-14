package com.canoestudio.retrofuturecore.terrain;

import com.canoestudio.retrofuturecore.RetroFutureCore;

import net.minecraft.block.state.IBlockState;
import net.minecraft.world.gen.IChunkGenerator;

import java.lang.reflect.Field;
import java.lang.reflect.Method;

public final class FfdTerrain implements ColumnTerrain {

    static final String GENERATOR = "xy177.farmersfuturedelight.common.world.ChunkGeneratorExtended";

    private static final int MAX_WATER_DEPTH = 96;

    private final Object generator;
    private Method terrainSample;
    private Object surfaceRules;
    private Method surfaceY;
    private Method baseStateAt;
    private Method estimate;
    private boolean exact;

    public static boolean handles(IChunkGenerator generator) {
        return generator != null && GENERATOR.equals(generator.getClass().getName());
    }

    FfdTerrain(IChunkGenerator generator) {
        this.generator = generator;
        Class<?> type = generator.getClass();
        try {
            this.estimate = type.getMethod("estimateModernSurfaceHeight", int.class, int.class);
        } catch (Exception e) {
            this.estimate = null;
        }
        try {
            this.terrainSample = type.getDeclaredMethod("terrainSample", int.class, int.class);
            this.terrainSample.setAccessible(true);
            Field rules = type.getDeclaredField("surfaceRules");
            rules.setAccessible(true);
            this.surfaceRules = rules.get(generator);
            Class<?> sample = this.terrainSample.getReturnType();
            this.surfaceY = sample.getDeclaredMethod("surfaceY", int.class, int.class, rules.getType());
            this.surfaceY.setAccessible(true);
            this.baseStateAt = sample.getDeclaredMethod("baseStateAt", int.class, int.class, int.class, int.class,
                    int.class, rules.getType());
            this.baseStateAt.setAccessible(true);
            this.exact = true;
            RetroFutureCore.LOGGER.info("Planning 1.14 structures on Farmer's Future Delight's terrain.");
        } catch (Exception e) {
            this.exact = false;
            RetroFutureCore.LOGGER.warn("Farmer's Future Delight's terrain sample could not be read, so 1.14 structures "
                    + "use its surface estimate instead. Buildings may sit a little off the ground.", e);
        }
    }

    boolean usable() {
        return this.exact || this.estimate != null;
    }

    @Override
    public int floor(int x, int z) {
        if (this.exact) {
            try {
                Object sample = this.terrainSample.invoke(this.generator, x >> 4, z >> 4);
                return (Integer) this.surfaceY.invoke(sample, x & 15, z & 15, this.surfaceRules) + 1;
            } catch (Exception e) {
                this.exact = false;
                RetroFutureCore.LOGGER.warn("Reading Farmer's Future Delight's terrain failed; using its surface estimate.", e);
            }
        }
        try {
            return (Integer) this.estimate.invoke(this.generator, x, z) + 1;
        } catch (Exception e) {
            return 64;
        }
    }

    @Override
    public int height(int x, int z) {
        if (this.exact) {
            try {
                Object sample = this.terrainSample.invoke(this.generator, x >> 4, z >> 4);
                int top = (Integer) this.surfaceY.invoke(sample, x & 15, z & 15, this.surfaceRules);
                int y = top + 1;
                for (int i = 0; i < MAX_WATER_DEPTH; i++) {
                    IBlockState state = (IBlockState) this.baseStateAt.invoke(sample, x & 15, y, z & 15, x, z,
                            this.surfaceRules);
                    if (state == null || !state.getMaterial().isLiquid()) {
                        break;
                    }
                    y++;
                }
                return y;
            } catch (Exception e) {
                this.exact = false;
                RetroFutureCore.LOGGER.warn("Reading Farmer's Future Delight's terrain failed; using its surface estimate.", e);
            }
        }
        try {
            return Math.max((Integer) this.estimate.invoke(this.generator, x, z) + 1, 63);
        } catch (Exception e) {
            return 64;
        }
    }
}
