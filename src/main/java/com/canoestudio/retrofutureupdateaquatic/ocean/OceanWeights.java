package com.canoestudio.retrofutureupdateaquatic.ocean;

import com.canoestudio.retrofutureupdateaquatic.RetroFutureUpdateAquatic;

import java.util.Arrays;
import java.util.Random;

/**
 * RetroFutureCore's {@code biomes.weights} for the ocean biomes: each weight scales its biome's share of the ocean by
 * moving the temperature thresholds of 1.13's {@code OceanLayer} (above 0.4 warm, above 0.2 lukewarm, below -0.4
 * frozen, below -0.2 cold), so the warmer or colder water grows or shrinks at its edges, along the temperature map, and
 * normal ocean takes up the difference. At weight 1 for every biome the thresholds are exactly 1.13's.
 *
 * <p>Shallow and deep cells read separate thresholds: the shallow ones from {@code warm_ocean}, {@code lukewarm_ocean},
 * {@code cold_ocean} and {@code frozen_ocean}, the deep ones from {@code warm_ocean} (a deep cell of warm water is a warm
 * ocean, as in 1.13), {@code deep_lukewarm_ocean}, {@code deep_cold_ocean} and {@code deep_frozen_ocean}. A share is
 * read from the temperature noise's own distribution ({@link #quantiles()}, the noise sampled as the layer samples it); where
 * the weights ask for more warm and cold water than there is ocean, all four shares shrink in proportion.
 */
final class OceanWeights {

    /** 1.13's thresholds: warm, lukewarm, cold, frozen. */
    static final double[] VANILLA = {0.4D, 0.2D, -0.2D, -0.4D};

    /** The temperature noise's distribution ({@link #quantiles()}). */
    private static double[] quantiles;

    private OceanWeights() {
    }

    /** @return the shallow cells' thresholds under this server's weights, or null for 1.13's */
    static double[] shallow() {
        return thresholds(weight("warm_ocean"), weight("lukewarm_ocean"), weight("cold_ocean"), weight("frozen_ocean"));
    }

    /** @return the deep cells' thresholds under this server's weights, or null for 1.13's */
    static double[] deep() {
        return thresholds(weight("warm_ocean"), weight("deep_lukewarm_ocean"), weight("deep_cold_ocean"), weight("deep_frozen_ocean"));
    }

    static double weight(String biome) {
        return RetroFutureUpdateAquatic.BIOME_WEIGHTS.get(biome);
    }

    /**
     * @return the thresholds (warm, lukewarm, cold, frozen; {@link OceanLayers.Temperature#classify(double, double[])})
     *         that give each band its share times its weight, or null when every weight is 1
     */
    static double[] thresholds(double warm, double lukewarm, double cold, double frozen) {
        if (warm == 1.0D && lukewarm == 1.0D && cold == 1.0D && frozen == 1.0D) {
            return null;
        }
        double[] s = quantiles();
        // Each band's share at 1.13's thresholds, times its weight.
        double pw = above(s, VANILLA[0]) * warm;
        double pl = (above(s, VANILLA[1]) - above(s, VANILLA[0])) * lukewarm;
        double pc = (below(s, VANILLA[2]) - below(s, VANILLA[3])) * cold;
        double pf = below(s, VANILLA[3]) * frozen;
        double all = pw + pl + pc + pf;
        if (all > 1.0D) {
            pw /= all;
            pl /= all;
            pc /= all;
            pf /= all;
        }
        return new double[] {upper(s, pw), upper(s, pw + pl), lower(s, pf + pc), lower(s, pf)};
    }

    /** @return the share of values above v */
    private static double above(double[] q, double v) {
        return 1.0D - rank(q, v);
    }

    /** @return the share of values below v */
    private static double below(double[] q, double v) {
        return rank(q, v);
    }

    /** @return the share of values at or below v, between the quantiles around it */
    static double rank(double[] q, double v) {
        int m = q.length - 1;
        if (v <= q[0]) {
            return 0.0D;
        }
        if (v >= q[m]) {
            return 1.0D;
        }
        int lo = 0, hi = m;
        while (hi - lo > 1) {
            int mid = (lo + hi) >>> 1;
            if (q[mid] <= v) {
                lo = mid;
            } else {
                hi = mid;
            }
        }
        double f = q[hi] > q[lo] ? (v - q[lo]) / (q[hi] - q[lo]) : 0.0D;
        return (lo + f) / m;
    }

    /** @return the value with a share p of the values at or below it */
    private static double quantile(double[] q, double p) {
        int m = q.length - 1;
        double at = p * m;
        int i = (int) Math.floor(at);
        if (i >= m) {
            return q[m];
        }
        return q[i] + (at - i) * (q[i + 1] - q[i]);
    }

    /** @return the threshold above which a share p of the values lie (above every value for p 0) */
    private static double upper(double[] q, double p) {
        return p <= 0.0D ? Double.POSITIVE_INFINITY : p >= 1.0D ? Double.NEGATIVE_INFINITY : quantile(q, 1.0D - p);
    }

    /** @return the threshold below which a share p of the values lie (below every value for p 0) */
    private static double lower(double[] q, double p) {
        return p <= 0.0D ? Double.NEGATIVE_INFINITY : p >= 1.0D ? Double.POSITIVE_INFINITY : quantile(q, p);
    }

    /**
     * The noise's distribution as 4001 quantiles, made once from 16 seeds by 200 by 200 cells sampled as
     * {@code OceanLayer} samples them (about 0.1 seconds).
     */
    static synchronized double[] quantiles() {
        if (quantiles == null) {
            int side = 200;
            double[] all = new double[16 * side * side];
            int i = 0;
            for (long seed = 1; seed <= 16; seed++) {
                OceanLayers.ImprovedNoise noise = new OceanLayers.ImprovedNoise(new Random(seed * 7919L));
                for (int x = -side / 2; x < side / 2; x++) {
                    for (int z = -side / 2; z < side / 2; z++) {
                        all[i++] = noise.sample(x / 8.0D, z / 8.0D, 0.0D);
                    }
                }
            }
            Arrays.sort(all);
            double[] q = new double[4001];
            for (int k = 0; k < q.length; k++) {
                q[k] = all[(int) Math.round(k / 4000.0D * (all.length - 1))];
            }
            quantiles = q;
        }
        return quantiles;
    }
}
