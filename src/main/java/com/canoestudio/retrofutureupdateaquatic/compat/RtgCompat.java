package com.canoestudio.retrofutureupdateaquatic.compat;

import com.canoestudio.retrofutureupdateaquatic.RetroFutureUpdateAquatic;
import com.canoestudio.retrofutureupdateaquatic.ocean.OceanContent;

import net.minecraft.util.math.ChunkPos;
import net.minecraft.world.World;
import net.minecraft.world.WorldServer;
import net.minecraft.world.biome.Biome;
import net.minecraft.world.biome.BiomeProvider;
import net.minecraft.world.gen.ChunkProviderServer;
import net.minecraft.world.gen.IChunkGenerator;
import net.minecraftforge.fml.common.Loader;

import javax.annotation.Nullable;
import java.lang.reflect.Array;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.List;

public final class RtgCompat {

    public static final String MODID = "rtg";
    private static final String GENERATOR = "rtg.world.gen.ChunkGeneratorRTG";

    private static boolean failed;
    private static Method landscape;
    private static Field biomes;
    private static Method baseBiome;

    private RtgCompat() {
    }

    public static void postInit() {
        if (!Loader.isModLoaded(MODID) || !OceanContent.enabled()) {
            return;
        }
        try {
            int count = RtgOceans.register(OceanContent.biomes());
            RetroFutureUpdateAquatic.LOGGER.info("Registered {} oceans with Realistic Terrain Generation.", count);
        } catch (Exception | LinkageError e) {
            RetroFutureUpdateAquatic.LOGGER.warn("Could not register the oceans with Realistic Terrain Generation; "
                    + "in its worlds they generate as its patch biome.", e);
        }
    }

    @Nullable
    private static IChunkGenerator generator(World world) {
        if (!(world instanceof WorldServer)) {
            return null;
        }
        ChunkProviderServer provider = ((WorldServer) world).getChunkProvider();
        IChunkGenerator generator = provider == null ? null : provider.chunkGenerator;
        return generator != null && GENERATOR.equals(generator.getClass().getName()) ? generator : null;
    }

    public static boolean handles(World world) {
        return generator(world) != null;
    }

    @Nullable
    public static Biome biomeAt(World world, int x, int z) {
        IChunkGenerator generator = failed ? null : generator(world);
        if (generator == null) {
            return null;
        }
        try {
            if (landscape == null) {
                landscape = generator.getClass().getMethod("getLandscape", BiomeProvider.class, ChunkPos.class);
                biomes = landscape.getReturnType().getField("biome");
                baseBiome = Class.forName("rtg.api.world.biome.IRealisticBiome").getMethod("baseBiome");
            }
            Object chunk = landscape.invoke(generator, world.getBiomeProvider(), new ChunkPos(x >> 4, z >> 4));
            // Indexed like the landscape's heights, x * 16 + z: an array in RTG 6, a list in the Unofficial fork.
            Object all = biomes.get(chunk);
            int index = (x & 15) * 16 + (z & 15);
            Object realistic = all instanceof List ? ((List<?>) all).get(index) : Array.get(all, index);
            return realistic == null ? null : (Biome) baseBiome.invoke(realistic);
        } catch (Exception | LinkageError e) {
            failed = true;
            RetroFutureUpdateAquatic.LOGGER.warn("Could not read Realistic Terrain Generation's biomes; ocean structures "
                    + "in its worlds read the unrepaired biome map.", e);
            return null;
        }
    }
}
