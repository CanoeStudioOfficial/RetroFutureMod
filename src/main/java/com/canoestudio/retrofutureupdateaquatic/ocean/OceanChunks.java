package com.canoestudio.retrofutureupdateaquatic.ocean;

import com.canoestudio.retrofutureupdateaquatic.RetroFutureUpdateAquatic;
import com.canoestudio.retrofutureupdateaquatic.common.OceanKind;

import net.minecraft.world.World;
import net.minecraft.world.biome.BiomeProvider;
import net.minecraft.world.chunk.Chunk;
import net.minecraft.world.gen.layer.GenLayer;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.world.ChunkDataEvent;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.relauncher.ReflectionHelper;

import javax.annotation.Nullable;
import java.lang.reflect.Field;
import java.util.Collections;
import java.util.Map;
import java.util.WeakHashMap;

public final class OceanChunks {

    public static final String TAG_NAME = RetroFutureUpdateAquatic.MOD_ID + ":OceanTemperatures";

    private static final Map<Chunk, Boolean> LOADED = Collections.synchronizedMap(new WeakHashMap<Chunk, Boolean>());

    private static final Map<BiomeProvider, Boolean> LAYERED = Collections.synchronizedMap(new WeakHashMap<BiomeProvider, Boolean>());

    private static Field genBiomes;
    private static Field parent;

    private OceanChunks() {
    }

    static void install() {
        OceanKind.useRealTemperatures(new OceanKind.RealTemperatures() {
            @Override
            public boolean at(World world, int x, int z) {
                return realTemperatures(world, x, z);
            }
        });
        MinecraftForge.EVENT_BUS.register(OceanChunks.class);
    }

    public static boolean realTemperatures(World world, int x, int z) {
        if (!world.isRemote) {
            Chunk chunk = world.getChunkProvider().getLoadedChunk(x >> 4, z >> 4);
            if (chunk != null) {
                return realTemperatures(chunk);
            }
        }
        return layered(world.getBiomeProvider());
    }

    public static boolean realTemperatures(Chunk chunk) {
        Boolean fromDisk = LOADED.get(chunk);
        return fromDisk != null ? fromDisk : layered(chunk.getWorld().getBiomeProvider());
    }

    @Nullable
    public static Boolean loadedFlag(Chunk chunk) {
        return LOADED.get(chunk);
    }

    public static boolean layered(BiomeProvider provider) {
        Boolean known = LAYERED.get(provider);
        if (known == null) {
            known = findMix(provider);
            LAYERED.put(provider, known);
        }
        return known;
    }

    private static boolean findMix(BiomeProvider provider) {
        try {
            if (genBiomes == null) {
                genBiomes = ReflectionHelper.findField(BiomeProvider.class, "genBiomes", "field_76944_d");
                parent = ReflectionHelper.findField(GenLayer.class, "parent", "field_75909_a");
            }
            // Another mod may have wrapped the map after this stream did: follow the chain down.
            GenLayer layer = (GenLayer) genBiomes.get(provider);
            for (int depth = 0; layer != null && depth < 64; depth++) {
                if (layer instanceof OceanLayers.Mix) {
                    return true;
                }
                layer = (GenLayer) parent.get(layer);
            }
        } catch (Exception e) {
            RetroFutureUpdateAquatic.LOGGER.warn("Could not read a biome map; its vanilla oceans keep the noise temperature.", e);
        }
        return false;
    }

    @SubscribeEvent
    public static void load(ChunkDataEvent.Load event) {
        LOADED.put(event.getChunk(), event.getData().getBoolean(TAG_NAME));
    }

    @SubscribeEvent
    public static void save(ChunkDataEvent.Save event) {
        if (realTemperatures(event.getChunk())) {
            event.getData().setBoolean(TAG_NAME, true);
        }
    }
}
