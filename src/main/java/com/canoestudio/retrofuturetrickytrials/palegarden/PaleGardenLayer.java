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

/**
 * Places the pale garden on 1.12.2's biome layers: a roofed forest becomes pale garden where vanilla's own climate
 * for the seed puts the pale garden instead of the dark forest.
 *
 * <h2>Where vanilla puts it</h2>
 * 1.21.4 put the pale garden in the dark forest's climate: the temperate (band 2), most humid (band 4) cell of
 * {@code OverworldBiomeBuilder}'s plateau table, where the middle table has the dark forest. 1.21.5 to 1.21.11 (this
 * mod's newest) put it in the plateau table itself, so it takes that slot at both signs of weirdness (1.21.4 only at
 * the positive one). Which of the two tables a place reads is decided by continentalness, erosion and weirdness: the
 * plateau slots are high, inland ground (mid to far inland at erosion band 2, far inland at band 3, and the mid
 * weirdness slices' far inland at bands 1 and 2). So, in the slot the two biomes share, 1.21.5+ makes about 7% of
 * dark forest and pale garden pale (6.9 to 7.4% on seeds 42, 12345, 8675309 and -7346534567, at the surface; 1.21.4:
 * 3.3 to 4.3%).
 *
 * <h2>How this does it</h2>
 * 1.12.2's layers already decide where the roofed forest is; its temperature and humidity are those of the dark
 * forest's slot by definition. So each roofed forest cell of the 1:4 biome map (one quart, as vanilla's biome cells)
 * reads the seed's own continentalness, erosion and weirdness at that quart through RetroFutureCore's
 * {@link ModernClimate} (1.18 to 26.x's noises, bit for bit) and becomes pale garden where
 * {@link OverworldSlots#plateau} says those pick the plateau slot. The patches are vanilla's, at vanilla's places
 * for the seed (where the 1.12 map has roofed forest there), and the boundary needs no blending because the terrain
 * is the roofed forest's. About 4% of roofed forest turns pale (3.9 to 4.4% of every cell on those seeds): less than
 * vanilla's 7%, because part of 1.12's roofed forest stands where vanilla's climate has ocean, coast, rivers or peaks,
 * and those stay roofed forest. Chunks already generated keep their biome.
 *
 * <p>{@code biomes.weights}' {@code pale_garden} scales it: at 1 exactly vanilla's climate rule; 0 leaves the pale
 * garden out; below 1 a subset of those cells is pale and above 1 more cells are, both by a separate mask of patches
 * about 256 blocks across ({@link #patches}, read only when the weight is not 1) through {@link BiomeWeights#hit} with
 * a share of one in {@link #CHANCE}.
 *
 * <p>The event hands over the two final layers (the 1:4 biome map that shapes terrain and the 1:1 map stored in
 * chunks). The 1:4 map gets {@link Pale}; the 1:1 map turns a roofed forest pale where the 1:4 map, through vanilla's
 * voronoi zoom with vanilla's seed (10), is pale, so both maps agree block for block exactly as vanilla's two layers
 * do.
 *
 * <p>Caves &amp; Cliffs' 1.18 terrain places biomes by climate and does not use these layers; it places the pale
 * garden itself where 1.21.4 or 1.21.5 does and decorates it through {@link PaleGardenFeatures}.
 */
public final class PaleGardenLayer {

    /** About one roofed forest cell in this many is pale at weight 1 (measured: 3.9 to 4.4%): {@link BiomeWeights#hit}'s share. */
    static final int CHANCE = 24;

    /** The patch mask's seed (the old one-in-three mask's, before 1.2.0). */
    private static final long PATCH_SEED = 73912L;

    private PaleGardenLayer() {
    }

    /** Pre-init: the event is on Forge's terrain bus, which annotations do not reach. */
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

    /**
     * @return true where vanilla 1.21.5+ would make this roofed forest quart pale garden: the seed's continentalness,
     *         erosion and weirdness at its corner block pick the plateau slot. {@code v} is scratch, {@link
     *         ModernClimate#VALUES} long.
     */
    static boolean climate(ModernClimate climate, int quartX, int quartZ, double[] v) {
        climate.sampleTerrain(quartX << 2, quartZ << 2, v);
        return OverworldSlots.plateau(ModernClimate.quantize(v[ModernClimate.CONTINENTALNESS]),
                ModernClimate.quantize(v[ModernClimate.EROSION]), ModernClimate.quantize(v[ModernClimate.WEIRDNESS]));
    }

    /** For a weight other than 1: uniform numbers in [0, 2^24) per cell of 1:256, fuzzy then plain zooms, smoothed. */
    static GenLayer patches() {
        GenLayer mask = new Cells(PATCH_SEED);
        mask = new GenLayerFuzzyZoom(2000L, mask);
        mask = GenLayerZoom.magnify(2001L, mask, 5);
        return new GenLayerSmooth(1000L, mask);
    }

    /** A uniform number in [0, 2^24) per cell. */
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

    /** The 1:4 map: a roofed forest whose quart's climate is the plateau slot becomes the pale garden. */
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

    /** The 1:1 map: a roofed forest becomes the pale garden where the 1:4 map, voronoi-zoomed as vanilla does, is pale. */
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
