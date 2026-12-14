package com.canoestudio.retrofutureupdateaquatic.common;

import com.canoestudio.retrofuturecore.terrain.ModernGeneration;
import com.canoestudio.retrofutureupdateaquatic.RetroFutureUpdateAquatic;

import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import net.minecraft.world.gen.IChunkGenerator;

import javax.annotation.Nullable;

public final class ModernWorlds {

    private static boolean available = true;

    private ModernWorlds() {
    }

    public static boolean placesFeatures(World world, @Nullable IChunkGenerator generator) {
        if (!available || world.isRemote) {
            return false;
        }
        try {
            return ModernGeneration.of(generator) != null || ModernGeneration.of(world) != null;
        } catch (LinkageError e) {
            missing(e);
            return false;
        }
    }

    public static boolean placesFeatures(World world) {
        return placesFeatures(world, null);
    }

    @Nullable
    public static String biomeAt(World world, BlockPos pos) {
        if (!available || world.isRemote) {
            return null;
        }
        try {
            String id = ModernGeneration.biomeId(world, pos);
            if (id == null) {
                return null;
            }
            int colon = id.indexOf(':');
            return colon < 0 ? id : id.substring(colon + 1);
        } catch (LinkageError e) {
            missing(e);
            return null;
        }
    }

    private static void missing(LinkageError e) {
        available = false;
        RetroFutureUpdateAquatic.LOGGER.warn("This RetroFutureCore has no ModernGeneration; update it, or Update Aquatic's "
                + "reefs, kelp and seagrass also generate in Caves & Cliffs 1.18 worlds. ({})", e.toString());
    }
}
