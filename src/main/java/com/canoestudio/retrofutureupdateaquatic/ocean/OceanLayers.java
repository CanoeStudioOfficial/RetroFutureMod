package com.canoestudio.retrofutureupdateaquatic.ocean;

import com.canoestudio.retrofutureupdateaquatic.RetroFutureUpdateAquatic;

import net.minecraft.init.Biomes;
import net.minecraft.util.math.MathHelper;
import net.minecraft.world.WorldType;
import net.minecraft.world.biome.Biome;
import net.minecraft.world.gen.layer.GenLayer;
import net.minecraft.world.gen.layer.GenLayerVoronoiZoom;
import net.minecraft.world.gen.layer.GenLayerZoom;
import net.minecraft.world.gen.layer.IntCache;
import net.minecraftforge.common.BiomeDictionary;
import net.minecraftforge.event.terraingen.WorldTypeEvent;

import java.util.Random;

final class OceanLayers {

    static final int WARM = 1, LUKEWARM = 2, NORMAL = 3, COLD = 4, FROZEN = 5;

    private static final long TEMPERATURE_SEED = 2L, ZOOM_SEED = 2001L, MIX_SEED = 100L;

    private static final int ZOOMS = 6;

    private OceanLayers() {
    }

    static void onInitBiomeGens(WorldTypeEvent.InitBiomeGens event) {
        GenLayer[] layers = event.getNewBiomeGens();
        if (layers == null || layers.length < 2 || event.getWorldType() == WorldType.FLAT
                || event.getWorldType() == WorldType.DEBUG_ALL_BLOCK_STATES) {
            return;
        }
        Ids ids = new Ids();
        GenLayer[] climate = BopClimate.temperatures(layers[0], 0);
        boolean bop = climate != null;
        double[] shallow = OceanWeights.shallow();
        double[] deep = OceanWeights.deep();
        GenLayer temperature, deepTemperature;
        if (bop) {
            temperature = climate[0];
            deepTemperature = climate[1];
        } else {
            // One temperature map for both depths when their weights agree (always, with every weight at 1).
            temperature = GenLayerZoom.magnify(ZOOM_SEED, new Temperature(TEMPERATURE_SEED, shallow), ZOOMS);
            deepTemperature = java.util.Arrays.equals(shallow, deep) ? temperature
                    : GenLayerZoom.magnify(ZOOM_SEED, new Temperature(TEMPERATURE_SEED, deep), ZOOMS);
        }
        Mix biomes = new Mix(MIX_SEED, layers[0], temperature, deepTemperature, 1, ids);
        biomes.initWorldGenSeed(event.getSeed());

        GenLayer[] replaced = layers.clone();
        replaced[0] = biomes;
        if (layers[1].getClass() == GenLayerVoronoiZoom.class) {
            replaced[1] = new GenLayerVoronoiZoom(10L, biomes);
        } else {
            // Somebody else's block-scale layer: mix at block scale, two zooms finer and four times wider.
            GenLayer[] bopFine = bop ? BopClimate.temperatures(layers[0], 2) : null;
            GenLayer fine, deepFine;
            if (bopFine != null) {
                fine = bopFine[0];
                deepFine = bopFine[1];
            } else {
                fine = GenLayerZoom.magnify(ZOOM_SEED, new Temperature(TEMPERATURE_SEED, shallow), ZOOMS + 2);
                deepFine = java.util.Arrays.equals(shallow, deep) ? fine
                        : GenLayerZoom.magnify(ZOOM_SEED, new Temperature(TEMPERATURE_SEED, deep), ZOOMS + 2);
            }
            replaced[1] = new Mix(MIX_SEED, layers[1], fine, deepFine, 4, ids);
        }
        replaced[1].initWorldGenSeed(event.getSeed());
        if (replaced.length > 2 && layers[2] == layers[0]) {
            replaced[2] = biomes;
        }
        event.setNewBiomeGens(replaced);
        RetroFutureUpdateAquatic.LOGGER.debug("Ocean temperatures added to the biome map ({})", event.getWorldType().getName());
    }

    static final class Ids {
        final int ocean = Biome.getIdForBiome(Biomes.OCEAN);
        final int deepOcean = Biome.getIdForBiome(Biomes.DEEP_OCEAN);
        final int frozenOcean = Biome.getIdForBiome(Biomes.FROZEN_OCEAN);
        final int warm = Biome.getIdForBiome(OceanContent.warm());
        final int lukewarm = Biome.getIdForBiome(OceanContent.lukewarm());
        final int deepLukewarm = Biome.getIdForBiome(OceanContent.deepLukewarm());
        final int cold = Biome.getIdForBiome(OceanContent.cold());
        final int deepCold = Biome.getIdForBiome(OceanContent.deepCold());
        final int frozen = Biome.getIdForBiome(OceanContent.frozen());
        final int deepFrozen = Biome.getIdForBiome(OceanContent.deepFrozen());

        private final byte[] kinds = new byte[256];

        Ids() {
            for (int id = 0; id < this.kinds.length; id++) {
                this.kinds[id] = classify(id);
            }
        }

        private byte classify(int id) {
            if (id == this.deepOcean) {
                return 3;
            }
            if (id == this.ocean || id == this.frozenOcean) {
                return 2;
            }
            Biome biome = Biome.getBiome(id);
            return biome != null && BiomeDictionary.hasType(biome, BiomeDictionary.Type.OCEAN) ? (byte) 1 : 0;
        }

        int kind(int id) {
            return id >= 0 && id < this.kinds.length ? this.kinds[id] : classify(id);
        }

        int mixed(int land, int temperature, boolean nearLand) {
            if (nearLand) {
                if (temperature == WARM) {
                    return this.lukewarm;
                }
                if (temperature == FROZEN) {
                    return this.cold;
                }
            }
            boolean deep = kind(land) == 3;
            switch (temperature) {
                case WARM:
                    return this.warm;
                case LUKEWARM:
                    return deep ? this.deepLukewarm : this.lukewarm;
                case COLD:
                    return deep ? this.deepCold : this.cold;
                case FROZEN:
                    return deep ? this.deepFrozen : this.frozen;
                default:
                    return deep ? this.deepOcean : this.ocean;
            }
        }
    }

    static final class Temperature extends GenLayer {

        private ImprovedNoise noise = new ImprovedNoise(new Random(0L));
        private final double[] thresholds;

        Temperature(long seed) {
            this(seed, null);
        }

        Temperature(long seed, double[] thresholds) {
            super(seed);
            this.thresholds = thresholds;
        }

        @Override
        public void initWorldGenSeed(long seed) {
            super.initWorldGenSeed(seed);
            this.noise = new ImprovedNoise(new Random(seed));
        }

        @Override
        public int[] getInts(int areaX, int areaY, int areaWidth, int areaHeight) {
            int[] out = IntCache.getIntCache(areaWidth * areaHeight);
            for (int z = 0; z < areaHeight; z++) {
                for (int x = 0; x < areaWidth; x++) {
                    double t = this.noise.sample((areaX + x) / 8.0D, (areaY + z) / 8.0D, 0.0D);
                    out[x + z * areaWidth] = this.thresholds == null ? classify(t) : classify(t, this.thresholds);
                }
            }
            return out;
        }

        static int classify(double t) {
            if (t > 0.4D) {
                return WARM;
            }
            if (t > 0.2D) {
                return LUKEWARM;
            }
            if (t < -0.4D) {
                return FROZEN;
            }
            return t < -0.2D ? COLD : NORMAL;
        }

        static int classify(double t, double[] th) {
            if (t > th[0]) {
                return WARM;
            }
            if (t > th[1]) {
                return LUKEWARM;
            }
            if (t < th[3]) {
                return FROZEN;
            }
            return t < th[2] ? COLD : NORMAL;
        }
    }

    static final class Mix extends GenLayer {

        private final GenLayer temperature;
        private final GenLayer deepTemperature;
        private final int scale;
        private final Ids ids;

        Mix(long seed, GenLayer biomes, GenLayer temperature, int scale, Ids ids) {
            this(seed, biomes, temperature, temperature, scale, ids);
        }

        Mix(long seed, GenLayer biomes, GenLayer temperature, GenLayer deepTemperature, int scale, Ids ids) {
            super(seed);
            this.parent = biomes;
            this.temperature = temperature;
            this.deepTemperature = deepTemperature;
            this.scale = scale;
            this.ids = ids;
        }

        @Override
        public void initWorldGenSeed(long seed) {
            super.initWorldGenSeed(seed);
            this.temperature.initWorldGenSeed(seed);
            if (this.deepTemperature != this.temperature) {
                this.deepTemperature.initWorldGenSeed(seed);
            }
        }

        @Override
        public int[] getInts(int areaX, int areaY, int areaWidth, int areaHeight) {
            int reach = 8 * this.scale;
            int step = 4 * this.scale;
            int wide = areaWidth + 2 * reach;
            int[] land = this.parent.getInts(areaX - reach, areaY - reach, wide, areaHeight + 2 * reach);
            int[] temps = this.temperature.getInts(areaX, areaY, areaWidth, areaHeight);
            int[] deepTemps = this.deepTemperature == this.temperature ? temps
                    : this.deepTemperature.getInts(areaX, areaY, areaWidth, areaHeight);
            int[] out = IntCache.getIntCache(areaWidth * areaHeight);
            for (int z = 0; z < areaHeight; z++) {
                for (int x = 0; x < areaWidth; x++) {
                    int id = land[(x + reach) + (z + reach) * wide];
                    int kind = this.ids.kind(id);
                    if (kind < 2) {
                        out[x + z * areaWidth] = id;
                        continue;
                    }
                    int t = kind == 3 ? deepTemps[x + z * areaWidth] : temps[x + z * areaWidth];
                    boolean nearLand = false;
                    if (t == WARM || t == FROZEN) {
                        for (int dx = -reach; dx <= reach && !nearLand; dx += step) {
                            for (int dz = -reach; dz <= reach; dz += step) {
                                if (this.ids.kind(land[(x + reach + dx) + (z + reach + dz) * wide]) == 0) {
                                    nearLand = true;
                                    break;
                                }
                            }
                        }
                    }
                    out[x + z * areaWidth] = this.ids.mixed(id, t, nearLand);
                }
            }
            return out;
        }
    }

    static final class ImprovedNoise {

        private static final int[][] GRADIENTS = {{1, 1, 0}, {-1, 1, 0}, {1, -1, 0}, {-1, -1, 0}, {1, 0, 1}, {-1, 0, 1},
                {1, 0, -1}, {-1, 0, -1}, {0, 1, 1}, {0, -1, 1}, {0, 1, -1}, {0, -1, -1}, {1, 1, 0}, {0, -1, 1},
                {-1, 1, 0}, {0, -1, -1}};

        private final byte[] permutations = new byte[256];
        private final double xo;
        private final double yo;
        private final double zo;

        ImprovedNoise(Random random) {
            this.xo = random.nextDouble() * 256.0D;
            this.yo = random.nextDouble() * 256.0D;
            this.zo = random.nextDouble() * 256.0D;
            for (int i = 0; i < 256; ++i) {
                this.permutations[i] = (byte) i;
            }
            for (int k = 0; k < 256; ++k) {
                int j = random.nextInt(256 - k);
                byte b = this.permutations[k];
                this.permutations[k] = this.permutations[k + j];
                this.permutations[k + j] = b;
            }
        }

        double sample(double x, double y, double z) {
            double d0 = x + this.xo;
            double d1 = y + this.yo;
            double d2 = z + this.zo;
            int i = MathHelper.floor(d0);
            int j = MathHelper.floor(d1);
            int k = MathHelper.floor(d2);
            double fx = d0 - i;
            double fy = d1 - j;
            double fz = d2 - k;
            return noise(i, j, k, fx, fy, fz, fade(fx), fade(fy), fade(fz));
        }

        private int perm(int i) {
            return this.permutations[i & 255] & 255;
        }

        private static double grad(int hash, double x, double y, double z) {
            int[] g = GRADIENTS[hash & 15];
            return g[0] * x + g[1] * y + g[2] * z;
        }

        private double noise(int x, int y, int z, double fx, double fy, double fz, double u, double v, double w) {
            int i = perm(x) + y;
            int j = perm(i) + z;
            int k = perm(i + 1) + z;
            int l = perm(x + 1) + y;
            int i1 = perm(l) + z;
            int j1 = perm(l + 1) + z;
            double d0 = grad(perm(j), fx, fy, fz);
            double d1 = grad(perm(i1), fx - 1.0D, fy, fz);
            double d2 = grad(perm(k), fx, fy - 1.0D, fz);
            double d3 = grad(perm(j1), fx - 1.0D, fy - 1.0D, fz);
            double d4 = grad(perm(j + 1), fx, fy, fz - 1.0D);
            double d5 = grad(perm(i1 + 1), fx - 1.0D, fy, fz - 1.0D);
            double d6 = grad(perm(k + 1), fx, fy - 1.0D, fz - 1.0D);
            double d7 = grad(perm(j1 + 1), fx - 1.0D, fy - 1.0D, fz - 1.0D);
            return lerp(w, lerp(v, lerp(u, d0, d1), lerp(u, d2, d3)), lerp(v, lerp(u, d4, d5), lerp(u, d6, d7)));
        }

        private static double lerp(double t, double a, double b) {
            return a + t * (b - a);
        }

        private static double fade(double t) {
            return t * t * t * (t * (t * 6.0D - 15.0D) + 10.0D);
        }
    }
}
