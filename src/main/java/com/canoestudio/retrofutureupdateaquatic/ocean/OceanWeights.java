package com.canoestudio.retrofutureupdateaquatic.ocean;

import com.canoestudio.retrofutureupdateaquatic.RetroFutureUpdateAquatic;

import java.util.Arrays;
import java.util.Random;

final class OceanWeights {

    static final double[] VANILLA = {0.4D, 0.2D, -0.2D, -0.4D};

    private static double[] quantiles;

    private OceanWeights() {
    }

    static double[] shallow() {
        return thresholds(weight("warm_ocean"), weight("lukewarm_ocean"), weight("cold_ocean"), weight("frozen_ocean"));
    }

    static double[] deep() {
        return thresholds(weight("warm_ocean"), weight("deep_lukewarm_ocean"), weight("deep_cold_ocean"), weight("deep_frozen_ocean"));
    }

    static double weight(String biome) {
        return RetroFutureUpdateAquatic.BIOME_WEIGHTS.get(biome);
    }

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

    private static double above(double[] q, double v) {
        return 1.0D - rank(q, v);
    }

    private static double below(double[] q, double v) {
        return rank(q, v);
    }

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

    private static double quantile(double[] q, double p) {
        int m = q.length - 1;
        double at = p * m;
        int i = (int) Math.floor(at);
        if (i >= m) {
            return q[m];
        }
        return q[i] + (at - i) * (q[i + 1] - q[i]);
    }

    private static double upper(double[] q, double p) {
        return p <= 0.0D ? Double.POSITIVE_INFINITY : p >= 1.0D ? Double.NEGATIVE_INFINITY : quantile(q, 1.0D - p);
    }

    private static double lower(double[] q, double p) {
        return p <= 0.0D ? Double.NEGATIVE_INFINITY : p >= 1.0D ? Double.POSITIVE_INFINITY : quantile(q, p);
    }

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
