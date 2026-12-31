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

/**
 * Ocean temperatures from Biomes O' Plenty's own climate, for its world type.
 *
 * <p>BoP's map ({@code BiomeProviderBOP}) gives every ocean cell plain ocean or deep ocean, whatever its climate, so
 * 1.13's independent temperature noise would put frozen oceans beside savanna. In a BoP map the temperature comes
 * from BoP's temperature layer instead: the one its {@code tempScheme} setting chose (latitude bands, small, medium or
 * large zones, or random), the same instance {@code GenLayerClimate} reads to place the land biomes. Its heat runs from
 * 0 (ice cap and tundra) to 8 (tropical, hot desert and wasteland) and maps 1/2/3/2/1 onto frozen, cold, normal,
 * lukewarm and warm, about the shares 1.13's noise gives. The coast rule and deep forms stay 1.13's. RetroFutureCore's
 * ocean biome weights move those cuts, measured on the map, so each ocean's share scales the way it does on the noise
 * ({@link Heat}).</p>
 *
 * <p>BoP is never linked against: the climate is found by walking the finished map's layers, which also counts the
 * zooms from BoP's biome cells (256 blocks at the default biome size) to the map. Any other map returns null and keeps
 * the noise, so vanilla worlds are unchanged.</p>
 */
public final class BopClimate {

    private static final String BIOME_LAYER = "biomesoplenty.common.world.layer.GenLayerBiomeBOP";
    private static final long ZOOM_SEED = 1000L;

    /** Test hook: true makes BoP maps use the noise again, as before this existed. */
    public static boolean disabled;

    private BopClimate() {
    }

    /**
     * @param map a finished 4-block biome map
     * @param extraZooms zooms past the 4-block scale (2 for block scale)
     * @return BoP's temperature as ocean temperature codes at the map's scale, or null if the map is not BoP's
     */
    @Nullable
    public static GenLayer temperature(GenLayer map, int extraZooms) {
        GenLayer[] both = temperatures(map, extraZooms);
        return both == null ? null : both[0];
    }

    /**
     * @param map a finished 4-block biome map
     * @param extraZooms zooms past the 4-block scale (2 for block scale)
     * @return the shallow and deep cells' temperature codes from BoP's climate under this server's ocean biome weights
     *         (one layer twice when both read the same), or null if the map is not BoP's
     */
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

    /** BoP's heat 0-8 as an ocean temperature code. */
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

    /** Every layer this one holds: its parent and any other GenLayer fields (BoP keeps its branches in its own). */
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

    /**
     * BoP's temperature layer read through, as ocean codes. It is BoP's own instance and keeps BoP's seeding: BoP never
     * seeds it past its constructor, so neither does this (each value depends only on the world seed and position).
     *
     * <h2>Biome weights</h2>
     * Under ocean weights other than 1 the heat is made continuous, heat plus an offset between 0 and 1 from 1.13's
     * temperature noise (spread evenly by the noise's own quantiles), and cut at four thresholds instead of
     * {@link #code}'s whole steps. A warmer or colder band then grows or shrinks in smooth patches, and only into the heat
     * beside it, so the oceans keep BoP's layout: warm water stays where BoP is hottest, latitude bands stay bands.
     *
     * <p>The thresholds are found on the map itself, not on the heat: BoP's cells are jagged at their own scale and the
     * zooms to the map grow or shrink a band's share unevenly (at weight 1, BoP's lukewarm heat is about a fifth of its
     * cells but a third of the map). So each world measures each band's share of the zoomed weight-1 map, then moves
     * each threshold by bisection until the zoomed band has that share times its weight, with {@link OceanWeights}'
     * arithmetic (normal water takes up the difference; too much asked shrinks all four in proportion). This runs once
     * per layer, on first use, on a fixed sample of 4096 small tiles. At weight 1 none of it is used.</p>
     */
    private static final class Heat extends GenLayer {
        /** {@link #code}'s cuts on the continuous heat: warm above 8, lukewarm above 6, cold below 3, frozen below 1. */
        private static final double[] CUTS = {8.0D, 6.0D, 3.0D, 1.0D};
        private static final int TILES = 4096, TILE = 4, STEPS = 8;

        private final GenLayer heat;
        /** Zooms from BoP's cells to the 4-block map, where the shares are measured. */
        private final int zooms;
        /** Warm, lukewarm, cold and frozen weights, or null at weight 1. */
        @Nullable
        private final double[] weights;
        /** Warm, lukewarm, cold and frozen thresholds on the continuous heat, or null for {@link #code}. */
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

        /** @return thresholds that give each band its weight-1 share of the map times its weight */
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

        /**
         * Bisection for threshold {@code i} (0 warm, 1 lukewarm, 2 cold, 3 frozen) between lo and hi, so that the map has
         * a share p of that band and the ones beyond it (warm and lukewarm above, cold and frozen below).
         */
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

        /** @return the map's share of band i and the ones beyond it with threshold i at v */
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

        /**
         * @return each temperature code's share of the map over a fixed sample: 4096 tiles of 4 x 4 cells scattered
         *         over 64k blocks each way. The sample runs inside a map read, so it cannot reset the int cache: after
         *         each tile it hands back only the arrays the tile took ({@link CacheScope}).
         */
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

    /**
     * The arrays {@link IntCache} hands out between this and {@link #release()}, given back to its free lists while the
     * ones taken before stay in use. IntCache keeps every array until {@code resetIntCache}, which a layer cannot call
     * in the middle of a map read; without this, each calibration sample would hold on to hundreds of cache-sized arrays.
     */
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
