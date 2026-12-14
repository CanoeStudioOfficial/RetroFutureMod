package com.canoestudio.retrofuturegamedrops.poplar;

import com.canoestudio.retrofuturecore.worldgen.BiomeWeights;
import com.canoestudio.retrofuturegamedrops.RetroFutureGameDrops;

import net.minecraft.init.Biomes;
import net.minecraft.world.biome.Biome;
import net.minecraft.world.gen.ChunkGeneratorSettings;
import net.minecraft.world.gen.layer.GenLayer;
import net.minecraft.world.gen.layer.GenLayerBiome;
import net.minecraft.world.gen.layer.GenLayerRiverMix;
import net.minecraft.world.gen.layer.IntCache;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.terraingen.WorldTypeEvent;
import net.minecraftforge.fml.common.ObfuscationReflectionHelper;
import net.minecraftforge.fml.common.eventhandler.EventPriority;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;

import javax.annotation.Nullable;
import java.lang.reflect.Field;
import java.util.IdentityHashMap;
import java.util.Map;

public final class DappledForestLayer {

    static final int CHANCE = 3;
    static final int COOL = 3;

    private static Field parent;
    private static Field settings;

    private DappledForestLayer() {
    }

    public static void register() {
        MinecraftForge.TERRAIN_GEN_BUS.register(DappledForestLayer.class);
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onInitBiomeGens(WorldTypeEvent.InitBiomeGens event) {
        BiomeDappledForest dappled = PoplarContent.biome;
        GenLayer[] layers = event.getNewBiomeGens();
        if (dappled == null || layers == null || layers.length == 0) {
            return;
        }
        try {
            if (parent == null) {
                parent = ObfuscationReflectionHelper.findField(GenLayer.class, "field_75909_a");
                settings = ObfuscationReflectionHelper.findField(GenLayerBiome.class, "field_175973_g");
            }
            if (insert(layers, dappled, event.getSeed())) {
                return;
            }
        } catch (RuntimeException | IllegalAccessException e) {
            RetroFutureGameDrops.LOGGER.warn("Could not add the dappled forest to this world's biome layers.", e);
            return;
        }
        RetroFutureGameDrops.LOGGER.debug("No GenLayerBiome in {}'s biome layers: no dappled forest.", event.getWorldType().getName());
    }

    static boolean insert(GenLayer[] tops, BiomeDappledForest dappled, long seed) throws IllegalAccessException {
        Map<GenLayer, Boolean> seen = new IdentityHashMap<GenLayer, Boolean>();
        java.util.ArrayDeque<GenLayer> todo = new java.util.ArrayDeque<GenLayer>();
        for (GenLayer top : tops) {
            if (top != null) {
                todo.add(top);
            }
        }
        GenLayerBiome target = null;
        while (!todo.isEmpty()) {
            GenLayer at = todo.poll();
            if (seen.put(at, Boolean.TRUE) != null) {
                continue;
            }
            if (at instanceof Dappled) {
                return true;
            }
            if (at instanceof GenLayerBiome && target == null) {
                target = (GenLayerBiome) at;
            }
            for (Field f : layerFields(at.getClass())) {
                Object below = f.get(at);
                if (below instanceof GenLayer) {
                    todo.add((GenLayer) below);
                }
            }
        }
        if (target == null) {
            return false;
        }
        ChunkGeneratorSettings s = (ChunkGeneratorSettings) settings.get(target);
        if (s != null && s.fixedBiome >= 0) {
            return false;
        }
        if (RetroFutureGameDrops.BIOME_WEIGHTS.get("dappled_forest") <= 0.0D) {
            return true;
        }
        Dappled layer = new Dappled(target, (GenLayer) parent.get(target), Biome.getIdForBiome(dappled),
                RetroFutureGameDrops.BIOME_WEIGHTS.get("dappled_forest"));
        layer.initWorldGenSeed(seed);
        for (GenLayer at : seen.keySet()) {
            for (Field f : layerFields(at.getClass())) {
                if (f.get(at) == target) {
                    f.set(at, layer);
                }
            }
        }
        return true;
    }

    private static final Map<Class<?>, java.util.List<Field>> FIELDS = new java.util.HashMap<Class<?>, java.util.List<Field>>();

    private static synchronized java.util.List<Field> layerFields(Class<?> cls) {
        java.util.List<Field> list = FIELDS.get(cls);
        if (list == null) {
            list = new java.util.ArrayList<Field>();
            for (Class<?> c = cls; c != null && c != Object.class; c = c.getSuperclass()) {
                for (Field f : c.getDeclaredFields()) {
                    if (!java.lang.reflect.Modifier.isStatic(f.getModifiers()) && GenLayer.class.isAssignableFrom(f.getType())) {
                        f.setAccessible(true);
                        list.add(f);
                    }
                }
            }
            FIELDS.put(cls, list);
        }
        return list;
    }

    static final class Dappled extends GenLayer {
        private final GenLayer biomes;
        @Nullable
        private final GenLayer climate;
        private final int plains;
        private final int dappled;
        private final double weight;

        Dappled(GenLayer biomes, @Nullable GenLayer climate, int dappled, double weight) {
            super(26300L);
            this.biomes = biomes;
            this.climate = climate;
            this.parent = biomes;
            this.plains = Biome.getIdForBiome(Biomes.PLAINS);
            this.dappled = dappled;
            this.weight = weight;
        }

        private boolean roll() {
            boolean rolled = nextInt(CHANCE) == 0;
            if (this.weight == 1.0D) {
                return rolled;
            }
            return BiomeWeights.hit(rolled, CHANCE, this.weight, nextInt(1 << 24) / (double) (1 << 24));
        }

        @Override
        public int[] getInts(int x, int z, int width, int depth) {
            int[] in = this.biomes.getInts(x, z, width, depth);
            if (this.climate == null) {
                return in;
            }
            int[] cl = this.climate.getInts(x, z, width, depth);
            int[] out = IntCache.getIntCache(width * depth);
            for (int dz = 0; dz < depth; dz++) {
                for (int dx = 0; dx < width; dx++) {
                    int i = dx + dz * width;
                    out[i] = in[i];
                    if (in[i] == this.plains && (cl[i] & -3841) == COOL) {
                        initChunkSeed(x + dx, z + dz);
                        if (roll()) {
                            out[i] = this.dappled;
                        }
                    }
                }
            }
            return out;
        }
    }
}
