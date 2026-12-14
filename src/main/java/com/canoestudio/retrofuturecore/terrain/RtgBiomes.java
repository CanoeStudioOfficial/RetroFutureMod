package com.canoestudio.retrofuturecore.terrain;

import com.canoestudio.retrofuturecore.RetroFutureCore;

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
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

public final class RtgBiomes {

    public static final String MODID = "rtg";
    private static final String GENERATOR = "rtg.world.gen.ChunkGeneratorRTG";

    public enum Template {
        OCEAN, DEEP_OCEAN, PLAINS, FOREST, FOREST_HILLS, BIRCH_FOREST, JUNGLE, JUNGLE_HILLS, SWAMP, ROOFED_FOREST
    }

    private static final Map<Biome, Template> REQUESTED = new LinkedHashMap<Biome, Template>();
    private static boolean handedOver;
    private static boolean failed;

    private static boolean readFailed;
    private static Method landscape;
    private static Field biomes;
    private static Method baseBiome;

    private RtgBiomes() {
    }

    public static synchronized void register(@Nullable Biome biome, Template template) {
        if (biome == null || template == null || REQUESTED.containsKey(biome)) {
            return;
        }
        REQUESTED.put(biome, template);
        if (handedOver) {
            Map<Biome, Template> one = new LinkedHashMap<Biome, Template>();
            one.put(biome, template);
            handOver(one);
        }
    }

    public static void register(@Nullable Biome biome, String template) {
        try {
            register(biome, Template.valueOf(template.toUpperCase(Locale.ROOT)));
        } catch (IllegalArgumentException e) {
            RetroFutureCore.LOGGER.warn("Unknown RTG terrain template {} for {}; it stays RTG's patch biome.", template,
                    biome == null ? null : biome.getRegistryName());
        }
    }

    public static synchronized boolean isRequested(Biome biome) {
        return REQUESTED.containsKey(biome);
    }

    public static synchronized void postInit() {
        handedOver = true;
        if (!REQUESTED.isEmpty()) {
            handOver(REQUESTED);
        }
    }

    private static void handOver(Map<Biome, Template> biomes) {
        if (failed || !Loader.isModLoaded(MODID)) {
            return;
        }
        try {
            int count = com.canoestudio.retrofuturecore.terrain.rtg.RtgRealisticBiomes.register(biomes);
            RetroFutureCore.LOGGER.info("Gave Realistic Terrain Generation terrain for {} backport biomes.", count);
        } catch (Exception | LinkageError e) {
            failed = true;
            RetroFutureCore.LOGGER.warn("Could not register the backports' biomes with Realistic Terrain Generation; in "
                    + "its worlds they generate as its patch biome.", e);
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
        IChunkGenerator generator = readFailed ? null : generator(world);
        if (generator == null) {
            return null;
        }
        try {
            if (landscape == null) {
                Method method = generator.getClass().getMethod("getLandscape", BiomeProvider.class, ChunkPos.class);
                biomes = method.getReturnType().getField("biome");
                baseBiome = Class.forName("rtg.api.world.biome.IRealisticBiome").getMethod("baseBiome");
                landscape = method;
            }
            Object chunk = landscape.invoke(generator, world.getBiomeProvider(), new ChunkPos(x >> 4, z >> 4));
            // Indexed like the landscape's heights, x * 16 + z: an array in RTG 6.1, a list in the Unofficial fork.
            Object all = biomes.get(chunk);
            int index = (x & 15) * 16 + (z & 15);
            Object realistic = all instanceof List ? ((List<?>) all).get(index) : Array.get(all, index);
            return realistic == null ? null : (Biome) baseBiome.invoke(realistic);
        } catch (Exception | LinkageError e) {
            readFailed = true;
            RetroFutureCore.LOGGER.warn("Could not read Realistic Terrain Generation's biomes; structures in its worlds "
                    + "read the unrepaired biome map.", e);
            return null;
        }
    }
}
