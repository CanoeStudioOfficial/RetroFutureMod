package com.canoestudio.retrofutureupdateaquatic.ocean;

import com.canoestudio.retrofutureupdateaquatic.RetroFutureUpdateAquatic;

import net.minecraft.world.gen.layer.GenLayer;
import net.minecraft.world.gen.layer.GenLayerZoom;
import net.minecraft.world.gen.layer.IntCache;

import java.lang.reflect.Field;
import java.lang.reflect.Modifier;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Random;
import java.util.Set;

import javax.annotation.Nullable;

public final class BopClimate {

    private static final String BIOME_LAYER = "biomesoplenty.common.world.layer.GenLayerBiomeBOP";
    private static final long ZOOM_SEED = 1000L;

    public static boolean disabled;

    private BopClimate() {
    }

    @Nullable
    public static GenLayer temperature(GenLayer map, int extraZooms) {
        GenLayer[] both = temperatures(map, extraZooms);
        return both == null ? null : both[0];
    }

    @Nullable
    public static GenLayer[] temperatures(GenLayer map, int extraZooms) {
        if (disabled) {
            return null;
        }
        try {
            Found found = find(map, 0, Collections.newSetFromMap(new IdentityHashMap<>()));
            if (found == null) {
                return null;
            }
            Object climate = field(found.layer, "climateLayer");
            GenLayer heat = climate == null ? null : (GenLayer) field(climate, "temperature");
            if (heat == null) {
                return null;
            }
            RetroFutureUpdateAquatic.LOGGER.debug("Ocean temperatures follow Biomes O' Plenty's climate ({} zooms, {})",
                    found.zooms, heat.getClass().getSimpleName());
            int zooms = found.zooms + extraZooms;
            double[] shallow = {OceanWeights.weight("warm_ocean"), OceanWeights.weight("lukewarm_ocean"),
                    OceanWeights.weight("cold_ocean"), OceanWeights.weight("frozen_ocean")};
            double[] deep = {OceanWeights.weight("warm_ocean"), OceanWeights.weight("deep_lukewarm_ocean"),
                    OceanWeights.weight("deep_cold_ocean"), OceanWeights.weight("deep_frozen_ocean")};
            GenLayer top = GenLayerZoom.magnify(ZOOM_SEED, new Heat(heat, found.zooms, shallow), zooms);
            GenLayer bottom = Arrays.equals(shallow, deep) ? top
                    : GenLayerZoom.magnify(ZOOM_SEED, new Heat(heat, found.zooms, deep), zooms);
            return new GenLayer[] {top, bottom};
        } catch (ReflectiveOperationException | RuntimeException e) {
            RetroFutureUpdateAquatic.LOGGER.warn("Could not read Biomes O' Plenty's climate; its oceans keep the noise temperature.", e);
            return null;
        }
    }

    public static int code(int heat) {
        if (heat <= 0) {
            return OceanLayers.FROZEN;
        }
        if (heat <= 2) {
            return OceanLayers.COLD;
        }
        if (heat <= 5) {
            return OceanLayers.NORMAL;
        }
        return heat <= 7 ? OceanLayers.LUKEWARM : OceanLayers.WARM;
    }

    private static final class Found {
        final GenLayer layer;
        final int zooms;

        Found(GenLayer layer, int zooms) {
            this.layer = layer;
            this.zooms = zooms;
        }
    }

    @Nullable
    private static Found find(GenLayer layer, int zooms, Set<GenLayer> seen) throws IllegalAccessException {
        if (layer == null || !seen.add(layer) || seen.size() > 512) {
            return null;
        }
        if (layer.getClass().getName().equals(BIOME_LAYER)) {
            return new Found(layer, zooms);
        }
        int below = layer instanceof GenLayerZoom ? zooms + 1 : zooms;
        for (GenLayer child : children(layer)) {
            Found found = find(child, below, seen);
            if (found != null) {
                return found;
            }
        }
        return null;
    }

    private static List<GenLayer> children(GenLayer layer) throws IllegalAccessException {
        List<GenLayer> out = new ArrayList<>();
        for (Class<?> c = layer.getClass(); c != null && c != Object.class; c = c.getSuperclass()) {
            for (Field f : c.getDeclaredFields()) {
                if (!Modifier.isStatic(f.getModifiers()) && GenLayer.class.isAssignableFrom(f.getType())) {
                    f.setAccessible(true);
                    Object value = f.get(layer);
                    if (value != null) {
                        out.add((GenLayer) value);
                    }
                }
            }
        }
        return out;
    }

    @Nullable
    private static Object field(Object owner, String name) throws ReflectiveOperationException {
        for (Class<?> c = owner.getClass(); c != null; c = c.getSuperclass()) {
            try {
                Field f = c.getDeclaredField(name);
                f.setAccessible(true);
                return f.get(owner);
            } catch (NoSuchFieldException ignored) {
                // up a class
            }
        }
        return null;
    }

    private static int clamp(int heat) {
        return heat < 0 ? 0 : heat > 8 ? 8 : heat;
    }

    private static final class Heat extends GenLayer {
        private static final double[] CUTS = {8.0D, 6.0D, 3.0D, 1.0D};
        private static final int TILES = 4096, TILE = 4, STEPS = 8;

        private final GenLayer heat;
        private final int zooms;
        @Nullable
        private final double[] weights;
        @Nullable
        private volatile double[] cuts;
        private long seed;
        private OceanLayers.ImprovedNoise noise = new OceanLayers.ImprovedNoise(new Random(0L));

        Heat(GenLayer heat, int zooms, @Nullable double[] weights) {
            super(0L);
            this.heat = heat;
            this.zooms = zooms;
            boolean one = weights == null || weights[0] == 1.0D && weights[1] == 1.0D && weights[2] == 1.0D && weights[3] == 1.0D;
            this.weights = one ? null : weights.clone();
        }

        @Override
        public void initWorldGenSeed(long seed) {
            super.initWorldGenSeed(seed);
            this.seed = seed;
            this.noise = new OceanLayers.ImprovedNoise(new Random(seed));
            this.cuts = null;
        }

        @Override
        public int[] getInts(int areaX, int areaY, int areaWidth, int areaHeight) {
            double[] th = this.cuts;
            if (th == null && this.weights != null) {
                try {
                    th = calibrate();
                } catch (ReflectiveOperationException | RuntimeException e) {
                    RetroFutureUpdateAquatic.LOGGER.warn("Could not apply the ocean biome weights to Biomes O' Plenty's climate.", e);
                    th = CUTS.clone();
                }
                this.cuts = th;
            }
            int[] in = this.heat.getInts(areaX, areaY, areaWidth, areaHeight);
            int[] out = IntCache.getIntCache(areaWidth * areaHeight);
            if (th == null) {
                for (int i = 0; i < areaWidth * areaHeight; i++) {
                    out[i] = code(in[i]);
                }
                return out;
            }
            double[] spread = OceanWeights.quantiles();
            for (int z = 0; z < areaHeight; z++) {
                for (int x = 0; x < areaWidth; x++) {
                    double u = OceanWeights.rank(spread, this.noise.sample((areaX + x) / 8.0D, (areaY + z) / 8.0D, 0.0D));
                    double t = clamp(in[x + z * areaWidth]) + Math.max(1.0E-6D, Math.min(1.0D - 1.0E-6D, u));
                    out[x + z * areaWidth] = OceanLayers.Temperature.classify(t, th);
                }
            }
            return out;
        }

        private double[] calibrate() throws ReflectiveOperationException {
            long start = System.nanoTime();
            Heat probe = new Heat(this.heat, this.zooms, null);
            GenLayer map = GenLayerZoom.magnify(ZOOM_SEED, probe, this.zooms);
            map.initWorldGenSeed(this.seed);
            double[] base = shares(map);
            double[] w = this.weights;
            double pw = base[OceanLayers.WARM] * w[0], pl = base[OceanLayers.LUKEWARM] * w[1];
            double pc = base[OceanLayers.COLD] * w[2], pf = base[OceanLayers.FROZEN] * w[3];
            double all = pw + pl + pc + pf;
            if (all > 1.0D) {
                pw /= all;
                pl /= all;
                pc /= all;
                pf /= all;
            }
            double[] th = CUTS.clone();
            probe.cuts = th;
            th[0] = solve(map, probe, 0, pw, 0.0D, 9.0D);
            th[1] = solve(map, probe, 1, pw + pl, 0.0D, Math.min(th[0], 9.0D));
            th[3] = solve(map, probe, 3, pf, 0.0D, Math.min(th[1], 9.0D));
            th[2] = solve(map, probe, 2, pf + pc, Math.max(th[3], 0.0D), Math.min(th[1], 9.0D));
            RetroFutureUpdateAquatic.LOGGER.info("Ocean weights {} on Biomes O' Plenty's climate: heat thresholds {} ({} ms)",
                    Arrays.toString(w), Arrays.toString(th), (System.nanoTime() - start) / 1000000L);
            return th;
        }

        private static double solve(GenLayer map, Heat probe, int i, double p, double lo, double hi)
                throws ReflectiveOperationException {
            boolean warmSide = i < 2;
            if (p <= 0.0D) {
                return warmSide ? Double.POSITIVE_INFINITY : Double.NEGATIVE_INFINITY;
            }
            // Share as a function of the threshold: falls with it on the warm side, rises on the cold side.
            double slo = beyond(map, probe, i, lo), shi = beyond(map, probe, i, hi);
            for (int step = 0; step < STEPS; step++) {
                double mid = (lo + hi) / 2.0D, s = beyond(map, probe, i, mid);
                if ((s > p) == warmSide) {
                    lo = mid;
                    slo = s;
                } else {
                    hi = mid;
                    shi = s;
                }
            }
            // Between the last two, where the share crosses p.
            double f = shi != slo ? (p - slo) / (shi - slo) : 0.5D;
            return lo + Math.max(0.0D, Math.min(1.0D, f)) * (hi - lo);
        }

        private static double beyond(GenLayer map, Heat probe, int i, double v) throws ReflectiveOperationException {
            probe.cuts[i] = v;
            double[] s = shares(map);
            switch (i) {
                case 0:
                    return s[OceanLayers.WARM];
                case 1:
                    return s[OceanLayers.WARM] + s[OceanLayers.LUKEWARM];
                case 2:
                    return s[OceanLayers.COLD] + s[OceanLayers.FROZEN];
                default:
                    return s[OceanLayers.FROZEN];
            }
        }

        private static double[] shares(GenLayer map) throws ReflectiveOperationException {
            double[] n = new double[6];
            Random r = new Random(12345L);
            for (int t = 0; t < TILES; t++) {
                int x = r.nextInt(32768) - 16384, z = r.nextInt(32768) - 16384;
                CacheScope scope = new CacheScope();
                int[] codes = map.getInts(x, z, TILE, TILE);
                for (int k = 0; k < TILE * TILE; k++) {
                    n[codes[k]]++;
                }
                scope.release();
            }
            for (int k = 0; k < n.length; k++) {
                n[k] /= TILES * TILE * TILE;
            }
            return n;
        }
    }

    private static final class CacheScope {
        private static Field size, freeSmall, inUseSmall, freeLarge, inUseLarge;

        private final int sizeMark, smallMark, largeMark;

        CacheScope() throws ReflectiveOperationException {
            if (size == null) {
                size = cacheField("intCacheSize", "field_76451_a");
                freeSmall = cacheField("freeSmallArrays", "field_76449_b");
                inUseSmall = cacheField("inUseSmallArrays", "field_76450_c");
                freeLarge = cacheField("freeLargeArrays", "field_76447_d");
                inUseLarge = cacheField("inUseLargeArrays", "field_76448_e");
            }
            synchronized (IntCache.class) {
                this.sizeMark = size.getInt(null);
                this.smallMark = list(inUseSmall).size();
                this.largeMark = list(inUseLarge).size();
            }
        }

        void release() throws ReflectiveOperationException {
            synchronized (IntCache.class) {
                give(list(inUseSmall), list(freeSmall), this.smallMark);
                // A bigger request since the mark cleared the large lists: everything in use now came after it.
                give(list(inUseLarge), list(freeLarge), size.getInt(null) == this.sizeMark ? this.largeMark : 0);
            }
        }

        private static void give(List<int[]> inUse, List<int[]> free, int keep) {
            for (int i = inUse.size() - 1; i >= keep; i--) {
                free.add(inUse.remove(i));
            }
        }

        @SuppressWarnings("unchecked")
        private static List<int[]> list(Field f) throws IllegalAccessException {
            return (List<int[]>) f.get(null);
        }

        private static Field cacheField(String name, String srg) throws NoSuchFieldException {
            Field f;
            try {
                f = IntCache.class.getDeclaredField(srg);
            } catch (NoSuchFieldException e) {
                f = IntCache.class.getDeclaredField(name);
            }
            f.setAccessible(true);
            return f;
        }
    }
}
