package com.canoestudio.retrofuturelushcave.terrain.core;

import java.util.Arrays;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;

public final class ClimateWeights {

    static final int LAND = 0;
    static final int OCEAN = 1;
    static final int RIVER = 2;
    static final int SHORE = 3;
    static final int MUSHROOM = 4;
    static final int CATEGORIES = 5;

    private static final double MAX_MARGIN = 20000.0D;
    private static final int STEPS = 24;
    private static final int ROUNDS = 3;
    private static final int GRID = 128;
    private static final int SPACING = 256;
    private static final int[] YS = {-56, -40, -24, -8, 8, 24, 40};

    private static final Map<String, double[]> CACHE = new HashMap<>();

    private ClimateWeights() {
    }

    static int category(int biome) {
        if (biome >= Biomes.WARM_OCEAN && biome <= Biomes.DEEP_FROZEN_OCEAN) {
            return OCEAN;
        }
        if (biome == Biomes.RIVER || biome == Biomes.FROZEN_RIVER) {
            return RIVER;
        }
        if (biome == Biomes.BEACH || biome == Biomes.SNOWY_BEACH || biome == Biomes.STONY_SHORE) {
            return SHORE;
        }
        return biome == Biomes.MUSHROOM_FIELDS ? MUSHROOM : LAND;
    }

    public static int biome(String name) {
        for (int i = 0; i < Biomes.COUNT; i++) {
            if (Biomes.name(i).equals(name)) {
                return i;
            }
        }
        return -1;
    }

    public static Climate create(OverworldNoise noise, int editions, double[] weights, StringBuilder log) {
        boolean any = false;
        for (int b = 0; weights != null && b < weights.length; b++) {
            any |= weights[b] != 1.0D && Biomes.overworld(b);
        }
        if (!any) {
            return new Climate(editions);
        }
        double[] w = weights.clone();
        for (int b = 0; b < w.length; b++) {
            if (!Biomes.overworld(b) || !(w[b] >= 0.0D)) {
                w[b] = 1.0D;
            }
        }
        Climate climate = new Climate(editions, w);
        String key = noise.seed + "/" + noise.preset + "/" + editions + Arrays.toString(w);
        double[] margins;
        synchronized (CACHE) {
            margins = CACHE.get(key);
        }
        if (margins == null) {
            margins = calibrate(climate, new Samples(noise), w, log);
            synchronized (CACHE) {
                CACHE.put(key, margins);
            }
        } else if (log != null) {
            log.append("as before");
        }
        System.arraycopy(margins, 0, climate.margins, 0, margins.length);
        return climate;
    }

    private static double[] calibrate(Climate climate, Samples s, double[] w, StringBuilder log) {
        long start = System.nanoTime();
        boolean underground = false;
        for (int b = 0; b < Biomes.COUNT; b++) {
            underground |= w[b] != 1.0D && underground(climate, b);
        }
        double[] base = s.shares(climate, underground);
        double[] target = new double[Biomes.COUNT];
        for (int b = 0; b < Biomes.COUNT; b++) {
            target[b] = base[b] * w[b];
        }
        int weighted = 0;
        for (int b = 0; b < Biomes.COUNT; b++) {
            weighted += w[b] != 1.0D && w[b] > 0.0D && base[b] > 0.0D ? 1 : 0;
        }
        // One biome's border moves its neighbors' shares, so with several the rounds let them settle together.
        for (int round = 0; round < (weighted > 1 ? ROUNDS : 1); round++) {
            for (int b = 0; b < Biomes.COUNT; b++) {
                if (w[b] == 1.0D || w[b] <= 0.0D || base[b] <= 0.0D) {
                    continue;
                }
                boolean grow = w[b] > 1.0D;
                double lo = grow ? 0.0D : -MAX_MARGIN;
                double hi = grow ? MAX_MARGIN : 0.0D;
                boolean deep = underground(climate, b);
                climate.margins[b] = hi;
                if (s.share(climate, b, deep) < target[b]) {
                    continue; // as far as it goes
                }
                for (int step = 0; step < STEPS; step++) {
                    double mid = (lo + hi) / 2.0D;
                    climate.margins[b] = mid;
                    if (s.share(climate, b, deep) < target[b]) {
                        lo = mid;
                    } else {
                        hi = mid;
                    }
                }
                climate.margins[b] = (lo + hi) / 2.0D;
            }
        }
        double[] got = s.shares(climate, underground);
        if (log != null) {
            boolean first = true;
            for (int b = 0; b < Biomes.COUNT; b++) {
                if (w[b] == 0.0D && base[b] > 0.0D) {
                    log.append(first ? "" : "; ").append(Biomes.name(b)).append(" off");
                    first = false;
                } else if (w[b] != 1.0D && base[b] > 0.0D) {
                    log.append(first ? "" : "; ").append(String.format(Locale.ROOT, "%s x%s: %.3f%% -> %.3f%% (asked %.3f%%, margin %.4f)",
                            Biomes.name(b), trim(w[b]), 100.0D * base[b], 100.0D * got[b], 100.0D * target[b],
                            climate.margins[b] / 10000.0D));
                    first = false;
                }
            }
            log.append(String.format(Locale.ROOT, " (%d ms)", (System.nanoTime() - start) / 1000000L));
        }
        return climate.margins.clone();
    }

    private static String trim(double v) {
        return v == Math.rint(v) ? Long.toString((long) v) : Double.toString(v);
    }

    static boolean underground(Climate climate, int biome) {
        for (int i = 0; i < climate.leafCount(); i++) {
            if (climate.leafBiome(i) == biome) {
                long[][] b = climate.leafBounds(i);
                return !(b[0][Climate.DEPTH] == b[1][Climate.DEPTH] && (b[0][Climate.DEPTH] == 0L || b[0][Climate.DEPTH] == 10000L));
            }
        }
        return false;
    }

    private static final class Samples {
        final int n;
        final long[] climate;
        final long[][] depths;

        Samples(OverworldNoise noise) {
            n = GRID * GRID;
            climate = new long[n * 5];
            depths = new long[n][YS.length];
            double[] column = new double[OverworldNoise.COL_SIZE];
            int i = 0;
            {
                ColumnCache columns = new ColumnCache(noise);
                for (int gx = 0; gx < GRID; gx++) {
                    for (int gz = 0; gz < GRID; gz++) {
                        int x = (gx - GRID / 2) * SPACING;
                        int z = (gz - GRID / 2) * SPACING;
                        columns.get(x, z, column);
                        double sx = column[OverworldNoise.COL_SHIFT_X];
                        double sz = column[OverworldNoise.COL_SHIFT_Z];
                        int at = i * 5;
                        climate[at] = Climate.quantize((float) noise.shifted(noise.temperature, x, z, sx, sz));
                        climate[at + 1] = Climate.quantize((float) noise.shifted(noise.vegetation, x, z, sx, sz));
                        climate[at + 2] = Climate.quantize((float) column[OverworldNoise.COL_CONTINENTS]);
                        climate[at + 3] = Climate.quantize((float) column[OverworldNoise.COL_EROSION]);
                        climate[at + 4] = Climate.quantize((float) column[OverworldNoise.COL_RIDGES]);
                        for (int y = 0; y < YS.length; y++) {
                            depths[i][y] = Climate.quantize((float) OverworldNoise.depth(YS[y], column[OverworldNoise.COL_OFFSET]));
                        }
                        i++;
                    }
                }
            }
        }

        double[] shares(Climate c, boolean underground) {
            double[] surface = new double[Biomes.COUNT];
            double[] deep = new double[Biomes.COUNT];
            Climate.Column col = c.newColumn();
            for (int i = 0; i < n; i++) {
                int at = i * 5;
                c.column(col, climate[at], climate[at + 1], climate[at + 2], climate[at + 3], climate[at + 4]);
                surface[c.biome(col, 0L)]++;
                if (underground) {
                    for (long d : depths[i]) {
                        deep[c.biome(col, d)]++;
                    }
                }
            }
            for (int b = 0; b < Biomes.COUNT; b++) {
                surface[b] = underground(c, b) ? deep[b] / ((double) n * YS.length) : surface[b] / n;
            }
            return surface;
        }

        double share(Climate c, int biome, boolean deep) {
            Climate.Column col = c.newColumn();
            int hits = 0;
            for (int i = 0; i < n; i++) {
                int at = i * 5;
                c.column(col, climate[at], climate[at + 1], climate[at + 2], climate[at + 3], climate[at + 4]);
                if (deep) {
                    for (long d : depths[i]) {
                        if (c.biome(col, d) == biome) {
                            hits++;
                        }
                    }
                } else if (c.biome(col, 0L) == biome) {
                    hits++;
                }
            }
            return deep ? hits / ((double) n * YS.length) : hits / (double) n;
        }
    }
}
