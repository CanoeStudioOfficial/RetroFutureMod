package com.canoestudio.retrofuturecore.terrain;

import net.minecraft.world.World;
import net.minecraft.world.WorldServer;
import net.minecraft.world.gen.IChunkGenerator;

import javax.annotation.Nullable;

public interface DecorationSource {

    boolean placesFeature(World world, String feature);

    static boolean places(World world, String feature) {
        IChunkGenerator generator = generator(world);
        return generator instanceof DecorationSource && ((DecorationSource) generator).placesFeature(world, feature);
    }

    static boolean places(World world, @Nullable IChunkGenerator generator, String feature) {
        return generator instanceof DecorationSource && ((DecorationSource) generator).placesFeature(world, feature);
    }

    @Nullable
    static IChunkGenerator generator(World world) {
        if (!(world instanceof WorldServer)) {
            return null;
        }
        return ((WorldServer) world).getChunkProvider().chunkGenerator;
    }
}
