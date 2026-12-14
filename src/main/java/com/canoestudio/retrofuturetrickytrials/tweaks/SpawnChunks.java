package com.canoestudio.retrofuturetrickytrials.tweaks;

import com.canoestudio.retrofuturetrickytrials.ModConfig;
import com.canoestudio.retrofuturetrickytrials.RetroFutureTrickyTrials;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import net.minecraftforge.fml.common.Loader;

import java.lang.reflect.Field;

public final class SpawnChunks {

    static final String TT_MOD = "retrofuturetrailsandtales";
    static final String TT_CLASS = "com.canoestudio.retrofuturetrailsandtales.mechanics.SpawnChunks";

    private SpawnChunks() {
    }

    static boolean on() {
        return Tweaks.on(ModConfig.tweaks.noSpawnChunks);
    }

    public static void postInit() {
        if (!Loader.isModLoaded(TT_MOD)) {
            return;
        }
        try {
            Field radius = Class.forName(TT_CLASS).getField("radius");
            radius.setInt(null, on() ? 0 : 2);
            RetroFutureTrickyTrials.LOGGER.info("Spawn chunks: Trails & Tales' radius set to {}", radius.getInt(null));
        } catch (ReflectiveOperationException | RuntimeException e) {
            RetroFutureTrickyTrials.LOGGER.warn("Spawn chunks: could not set Trails & Tales' radius", e);
        }
    }

    public static boolean isSpawnChunk(World world, int x, int z) {
        if (on()) {
            return false;
        }
        BlockPos spawn = world.getSpawnPoint();
        int dx = x * 16 + 8 - spawn.getX();
        int dz = z * 16 + 8 - spawn.getZ();
        return dx >= -128 && dx <= 128 && dz >= -128 && dz <= 128;
    }

    public static int prepareBlocks() {
        return on() ? -16 : 192;
    }

    public static int prepareStart() {
        return -prepareBlocks();
    }

    public static int prepareCount() {
        return on() ? 1 : 625;
    }
}
