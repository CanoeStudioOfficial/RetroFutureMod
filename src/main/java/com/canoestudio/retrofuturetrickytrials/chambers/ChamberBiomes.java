package com.canoestudio.retrofuturetrickytrials.chambers;

import com.canoestudio.retrofuturetrickytrials.RetroFutureTrickyTrials;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import net.minecraft.world.WorldServer;
import net.minecraft.world.biome.Biome;
import net.minecraftforge.common.BiomeDictionary;

import javax.annotation.Nullable;
import java.lang.reflect.Field;
import java.lang.reflect.Method;

final class ChamberBiomes {

    private ChamberBiomes() {
    }

    static boolean valid(World world, BlockPos pos) {
        String noise = noiseBiome(world, pos.getX() >> 2, pos.getY() >> 2, pos.getZ() >> 2);
        if (noise != null) {
            return ChamberSettings.get().biomes.contains(noise);
        }
        Biome biome = world.getBiomeProvider().getBiome(pos, null);
        if (biome == null || BiomeDictionary.hasType(biome, BiomeDictionary.Type.NETHER)
                || BiomeDictionary.hasType(biome, BiomeDictionary.Type.END) || BiomeDictionary.hasType(biome, BiomeDictionary.Type.VOID)) {
            return false;
        }
        return !deepDark(world, pos);
    }

    private static boolean deepDarkLooked;
    @Nullable
    private static Method deepDarkAt;

    static boolean deepDark(World world, BlockPos pos) {
        synchronized (ChamberBiomes.class) {
            if (!deepDarkLooked) {
                deepDarkLooked = true;
                try {
                    deepDarkAt = Class.forName("com.canoestudio.retrofuturethewildupdate.deepdark.DeepDark", false, ChamberBiomes.class.getClassLoader())
                            .getMethod("at", World.class, BlockPos.class);
                } catch (ReflectiveOperationException | LinkageError e) {
                    deepDarkAt = null;
                }
            }
        }
        if (deepDarkAt == null) {
            return false;
        }
        try {
            return Boolean.TRUE.equals(deepDarkAt.invoke(null, world, pos));
        } catch (ReflectiveOperationException | RuntimeException e) {
            return false;
        }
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
            synchronized (ChamberBiomes.class) {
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
            synchronized (ChamberBiomes.class) {
                if (sourceBiome != null) {
                    RetroFutureTrickyTrials.LOGGER.warn("Caves & Cliffs' noise biome is out of reach; trial chambers check the column's biome.", e);
                }
                sourceBiome = null;
            }
            return null;
        }
    }
}
