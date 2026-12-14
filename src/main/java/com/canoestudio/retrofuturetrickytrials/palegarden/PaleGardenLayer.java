package com.canoestudio.retrofuturetrickytrials.palegarden;

import com.canoestudio.retrofuturecore.worldgen.BiomeWeights;
import com.canoestudio.retrofuturecore.worldgen.climate.ModernClimate;
import com.canoestudio.retrofuturecore.worldgen.climate.OverworldSlots;
import com.canoestudio.retrofuturetrickytrials.RetroFutureTrickyTrials;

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

import javax.annotation.Nullable;

public final class PaleGardenLayer {

    static final int CHANCE = 24;

    private static final long PATCH_SEED = 73912L;

    private PaleGardenLayer() {
    }

    public static void register() {
        MinecraftForge.TERRAIN_GEN_BUS.register(PaleGardenLayer.class);
    }

    @SubscribeEvent(priority = EventPriority.LOW)
    public static void onInitBiomeGens(WorldTypeEvent.InitBiomeGens event) {
        BiomePaleGarden pale = PaleGardenContent.biome;
        GenLayer[] layers = event.getNewBiomeGens();
        double weight = RetroFutureTrickyTrials.BIOME_WEIGHTS.get("pale_garden");
        if (pale == null || layers == null || layers.length < 2 || weight <= 0.0D) {
            return;
        }
        long seed = event.getSeed();
        GenLayer[] out = layers.clone();
        Pale coarse = new Pale(layers[0], ModernClimate.of(seed), weight == 1.0D ? null : patches(), weight, pale);
        out[0] = coarse;
        out[1] = new Fine(layers[1], new GenLayerVoronoiZoom(10L,
                new Pale(layers[0], ModernClimate.of(seed), weight == 1.0D ? null : patches(), weight, pale)), pale);
        out[0].initWorldGenSeed(seed);
        out[1].initWorldGenSeed(seed);
        event.setNewBiomeGens(out);
    }

    static boolean climate(ModernClimate climate, int quartX, int quartZ, double[] v) {
        climate.sampleTerrain(quartX << 2, quartZ << 2, v);
        return OverworldSlots.plateau(ModernClimate.quantize(v[ModernClimate.CONTINENTALNESS]),
                ModernClimate.quantize(v[ModernClimate.EROSION]), ModernClimate.quantize(v[ModernClimate.WEIRDNESS]));
    }

    static GenLayer patches() {
        GenLayer mask = new Cells(PATCH_SEED);
        mask = new GenLayerFuzzyZoom(2000L, mask);
        mask = GenLayerZoom.magnify(2001L, mask, 5);
        return new GenLayerSmooth(1000L, mask);
    }

    static final class Cells extends GenLayer {
        Cells(long seed) {
            super(seed);
        }

        @Override
        public int[] getInts(int x, int z, int width, int depth) {
            int[] out = IntCache.getIntCache(width * depth);
            for (int dz = 0; dz < depth; dz++) {
                for (int dx = 0; dx < width; dx++) {
                    initChunkSeed(x + dx, z + dz);
                    out[dx + dz * width] = nextInt(1 << 24);
                }
            }
            return out;
        }
    }

    static final class Pale extends GenLayer {
        private final GenLayer biomes;
        private final ModernClimate climate;
        @Nullable
        private final GenLayer patches;
        private final double weight;
        private final BiomePaleGarden pale;

        Pale(GenLayer biomes, ModernClimate climate, @Nullable GenLayer patches, double weight, BiomePaleGarden pale) {
            super(0L);
            this.biomes = biomes;
            this.climate = climate;
            this.patches = patches;
            this.weight = weight;
            this.pale = pale;
            this.parent = biomes;
        }

        @Override
        public void initWorldGenSeed(long seed) {
            this.biomes.initWorldGenSeed(seed);
            if (this.patches != null) {
                this.patches.initWorldGenSeed(seed);
            }
        }

        @Override
        public int[] getInts(int x, int z, int width, int depth) {
            int[] in = this.biomes.getInts(x, z, width, depth);
            int forest = Biome.getIdForBiome(Biomes.ROOFED_FOREST);
            int paleId = Biome.getIdForBiome(this.pale);
            int[] out = IntCache.getIntCache(width * depth);
            int[] cells = null;
            double[] v = new double[ModernClimate.VALUES];
            for (int dz = 0; dz < depth; dz++) {
                for (int dx = 0; dx < width; dx++) {
                    int i = dx + dz * width;
                    int id = in[i];
                    if (id == forest) {
                        boolean hit = climate(this.climate, x + dx, z + dz, v);
                        if (this.patches != null) {
                            if (cells == null) {
                                cells = this.patches.getInts(x, z, width, depth);
                            }
                            hit = BiomeWeights.hit(hit, CHANCE, this.weight, cells[i] / (double) (1 << 24));
                        }
                        if (hit) {
                            id = paleId;
                        }
                    }
                    out[i] = id;
                }
            }
            return out;
        }
    }

    static final class Fine extends GenLayer {
        private final GenLayer biomes;
        private final GenLayer zoomed;
        private final BiomePaleGarden pale;

        Fine(GenLayer biomes, GenLayer zoomed, BiomePaleGarden pale) {
            super(0L);
            this.biomes = biomes;
            this.zoomed = zoomed;
            this.pale = pale;
            this.parent = biomes;
        }

        @Override
        public void initWorldGenSeed(long seed) {
            this.biomes.initWorldGenSeed(seed);
            this.zoomed.initWorldGenSeed(seed);
        }

        @Override
        public int[] getInts(int x, int z, int width, int depth) {
            int[] in = this.biomes.getInts(x, z, width, depth);
            int forest = Biome.getIdForBiome(Biomes.ROOFED_FOREST);
            int paleId = Biome.getIdForBiome(this.pale);
            int[] out = IntCache.getIntCache(width * depth);
            int[] zoomed = null;
            for (int i = 0; i < width * depth; i++) {
                int id = in[i];
                if (id == forest) {
                    if (zoomed == null) {
                        zoomed = this.zoomed.getInts(x, z, width, depth);
                    }
                    if (zoomed[i] == paleId) {
                        id = paleId;
                    }
                }
                out[i] = id;
            }
            return out;
        }
    }
}
