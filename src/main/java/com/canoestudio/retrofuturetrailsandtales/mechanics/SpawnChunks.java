package com.canoestudio.retrofuturetrailsandtales.mechanics;

import com.canoestudio.retrofuturetrailsandtales.ModConfig;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;

public final class SpawnChunks {

    public static volatile int radius = 2;

    private SpawnChunks() {
    }

    public static boolean enabled() {
        return ModConfig.mechanics.spawnChunks;
    }

    public static int effectiveRadius() {
        int r = radius;
        return r > 0 ? NewGameRules.spawnChunkRadius(r) : r;
    }

    public static boolean isSpawnChunk(World world, int x, int z) {
        BlockPos spawn = world.getSpawnPoint();
        if (!enabled()) {
            int dx = x * 16 + 8 - spawn.getX();
            int dz = z * 16 + 8 - spawn.getZ();
            return dx >= -128 && dx <= 128 && dz >= -128 && dz <= 128;
        }
        int r = effectiveRadius();
        return r > 0 && Math.abs(x - (spawn.getX() >> 4)) <= r && Math.abs(z - (spawn.getZ() >> 4)) <= r;
    }

    public static int prepareBlocks() {
        if (!enabled()) {
            return 192;
        }
        int r = effectiveRadius();
        return r > 0 ? r * 16 : -16;
    }

    public static int prepareStart() {
        return -prepareBlocks();
    }

    public static int prepareCount() {
        if (!enabled()) {
            return 625;
        }
        int side = 2 * Math.max(effectiveRadius(), 0) + 1;
        return side * side;
    }
}
