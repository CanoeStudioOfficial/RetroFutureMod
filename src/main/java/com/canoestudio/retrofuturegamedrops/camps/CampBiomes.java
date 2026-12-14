package com.canoestudio.retrofuturegamedrops.camps;

import com.canoestudio.retrofuturecore.locate.BiomeLocate;
import com.canoestudio.retrofuturegamedrops.RetroFutureGameDrops;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import net.minecraft.world.WorldServer;
import net.minecraft.world.biome.Biome;

import javax.annotation.Nullable;
import java.lang.reflect.Field;
import java.lang.reflect.Method;

final class CampBiomes {

    private CampBiomes() {
    }

    @Nullable
    static String at(World world, BlockPos pos) {
        String noise = noiseBiome(world, pos.getX() >> 2, pos.getY() >> 2, pos.getZ() >> 2);
        if (noise != null) {
            return noise;
        }
        Biome biome = world.getBiomeProvider().getBiome(pos, null);
        return biome == null ? null : BiomeLocate.id(biome);
    }

    static boolean column(World world, int x, int z, java.util.Set<String> biomes) {
        if (noiseBiome(world, x >> 2, 0, z >> 2) != null) {
            for (int qy = -16; qy <= 80; qy++) {
                if (biomes.contains(noiseBiome(world, x >> 2, qy, z >> 2))) {
                    return true;
                }
            }
            return false;
        }
        String here = at(world, new BlockPos(x, 64, z));
        return here != null && biomes.contains(here);
    }

    private static boolean noiseLooked;
    private static Field biomes3d, source;
    private static Method sourceBiome, biomeName;

    @Nullable
    static String noiseBiome(World world, int qx, int qy, int qz) {
        if (!(world instanceof WorldServer)) {
            return null;
        }
        Object generator = ((WorldServer) world).getChunkProvider().chunkGenerator;
        if (generator == null || !generator.getClass().getName().equals("com.canoestudio.retrofuturelushcave.terrain.ModernGenerator")) {
            return null;
        }
        try {
            synchronized (CampBiomes.class) {
                if (!noiseLooked) {
                    noiseLooked = true;
                    biomes3d = generator.getClass().getDeclaredField("biomes3d");
                    biomes3d.setAccessible(true);
                    source = biomes3d.getType().getDeclaredField("source");
                    source.setAccessible(true);
                    sourceBiome = source.getType().getMethod("biome", int.class, int.class, int.class);
                    biomeName = Class.forName(source.getType().getPackage().getName() + ".Biomes").getMethod("name", int.class);
                }
            }
            if (sourceBiome == null) {
                return null;
            }
            Object chunks = biomes3d.get(generator);
            synchronized (chunks) {
                Object src = source.get(chunks);
                int id = (Integer) sourceBiome.invoke(src, qx, qy, qz);
                return "minecraft:" + biomeName.invoke(null, id);
            }
        } catch (ReflectiveOperationException | RuntimeException | LinkageError e) {
            synchronized (CampBiomes.class) {
                if (sourceBiome != null) {
                    RetroFutureGameDrops.LOGGER.warn("Caves & Cliffs' noise biome is out of reach; abandoned camps check the column's biome.", e);
                }
                sourceBiome = null;
            }
            return null;
        }
    }
}
