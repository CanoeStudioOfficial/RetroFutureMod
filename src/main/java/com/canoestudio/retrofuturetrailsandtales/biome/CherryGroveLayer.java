package com.canoestudio.retrofuturetrailsandtales.biome;

import com.canoestudio.retrofuturecore.worldgen.BiomeWeights;
import com.canoestudio.retrofuturetrailsandtales.RetroFutureTrailsAndTales;

import net.minecraft.init.Biomes;
import net.minecraft.world.biome.Biome;
import net.minecraft.world.gen.layer.GenLayer;
import net.minecraft.world.gen.layer.GenLayerFuzzyZoom;
import net.minecraft.world.gen.layer.GenLayerSmooth;
import net.minecraft.world.gen.layer.GenLayerVoronoiZoom;
import net.minecraft.world.gen.layer.GenLayerZoom;
import net.minecraft.world.gen.layer.IntCache;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.terraingen.WorldTypeEvent;
import net.minecraftforge.fml.common.eventhandler.EventPriority;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;

public final class CherryGroveLayer {

    public static final int CHANCE = 38;
    static final long MASK_SEED = 120230607L;

    private CherryGroveLayer() {
    }

    public static void register() {
        MinecraftForge.TERRAIN_GEN_BUS.register(CherryGroveLayer.class);
    }

    @SubscribeEvent(priority = EventPriority.LOW)
    public static void onInitBiomeGens(WorldTypeEvent.InitBiomeGens event) {
        BiomeCherryGrove grove = CherryGroveContent.biome;
        GenLayer[] layers = event.getNewBiomeGens();
        if (grove == null || !CherryGroveContent.generates() || layers == null || layers.length < 2
                || RetroFutureTrailsAndTales.BIOME_WEIGHTS.get("cherry_grove") <= 0.0D) {
            return;
        }
        event.setNewBiomeGens(wrap(layers, event.getSeed(), grove));
    }

    private static final java.lang.reflect.Field PARENT =
            net.minecraftforge.fml.relauncher.ReflectionHelper.findField(GenLayer.class, "parent", "field_75909_a");

    public static GenLayer[] wrap(GenLayer[] layers, long seed, Biome grove) {
        GenLayer[] out = layers.clone();
        GenLayer coarse = layers[0];
        Grove g = new Grove(coarse, mask(), grove);
        for (int i = 0; i < out.length; i++) {
            if (out[i] == coarse) {
                out[i] = g;
            }
        }
        try {
            if (PARENT.get(layers[1]) == coarse) {
                PARENT.set(layers[1], g);
            } else {
                // Some other mod's 1:1 layer: lay the grove over it at its own scale.
                out[1] = new Grove(layers[1], new GenLayerVoronoiZoom(10L, mask()), grove);
            }
        } catch (IllegalAccessException e) {
            throw new IllegalStateException(e);
        }
        for (GenLayer layer : out) {
            if (layer != null) {
                layer.initWorldGenSeed(seed);
            }
        }
        return out;
    }

    static GenLayer mask() {
        GenLayer mask = new Cells(MASK_SEED);
        mask = new GenLayerFuzzyZoom(2000L, mask);
        mask = GenLayerZoom.magnify(2001L, mask, 5);
        return new GenLayerSmooth(1000L, mask);
    }

    static boolean takes(int id) {
        return id == Biome.getIdForBiome(Biomes.EXTREME_HILLS) || id == Biome.getIdForBiome(Biomes.EXTREME_HILLS_WITH_TREES);
    }

    static final class Cells extends GenLayer {
        private final double weight;

        Cells(long seed) {
            super(seed);
            this.weight = RetroFutureTrailsAndTales.BIOME_WEIGHTS.get("cherry_grove");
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
            int[] out = IntCache.getIntCache(width * depth);
            for (int dz = 0; dz < depth; dz++) {
                for (int dx = 0; dx < width; dx++) {
                    initChunkSeed(x + dx, z + dz);
                    out[dx + dz * width] = roll() ? 1 : 0;
                }
            }
            return out;
        }
    }

    static final class Grove extends GenLayer {
        private final GenLayer biomes;
        private final GenLayer mask;
        private final int groveId;

        Grove(GenLayer biomes, GenLayer mask, Biome grove) {
            super(0L);
            this.biomes = biomes;
            this.mask = mask;
            this.groveId = Biome.getIdForBiome(grove);
            this.parent = biomes;
        }

        @Override
        public void initWorldGenSeed(long seed) {
            this.biomes.initWorldGenSeed(seed);
            this.mask.initWorldGenSeed(seed);
        }

        @Override
        public int[] getInts(int x, int z, int width, int depth) {
            int[] in = this.biomes.getInts(x, z, width, depth);
            int[] cells = this.mask.getInts(x, z, width, depth);
            int[] out = IntCache.getIntCache(width * depth);
            for (int i = 0; i < width * depth; i++) {
                out[i] = cells[i] == 1 && takes(in[i]) ? this.groveId : in[i];
            }
            return out;
        }
    }
}
