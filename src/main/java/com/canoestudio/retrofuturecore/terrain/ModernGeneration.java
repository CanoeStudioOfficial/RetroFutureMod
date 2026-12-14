package com.canoestudio.retrofuturecore.terrain;

import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import net.minecraft.world.WorldServer;
import net.minecraft.world.gen.ChunkProviderServer;
import net.minecraft.world.gen.IChunkGenerator;

import javax.annotation.Nullable;

public interface ModernGeneration {

    String generationVersion();

    @Nullable
    String biomeId(int x, int y, int z);

    default boolean generates(String biomeId) {
        return true;
    }

    @Nullable
    static ModernGeneration of(World world) {
        if (!(world instanceof WorldServer)) {
            return null;
        }
        ChunkProviderServer provider = ((WorldServer) world).getChunkProvider();
        return provider == null ? null : of(provider.chunkGenerator);
    }

    @Nullable
    static ModernGeneration of(@Nullable IChunkGenerator generator) {
        return generator instanceof ModernGeneration ? (ModernGeneration) generator : null;
    }

    @Nullable
    static String biomeId(World world, BlockPos pos) {
        ModernGeneration generation = of(world);
        return generation == null ? null : generation.biomeId(pos.getX(), pos.getY(), pos.getZ());
    }
}
