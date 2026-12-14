package com.canoestudio.retrofuturelushcave.terrain.core;

import java.util.Arrays;

public final class CaveSettings {
    public static final int CAVE = 0;
    public static final int CAVE_EXTRA_UNDERGROUND = 1;
    public static final int CANYON = 2;

    public static final int CHEESE = 0;
    public static final int SPAGHETTI = 1;
    public static final int ENTRANCES = 2;
    public static final int NOODLE = 3;

    public static final int[] VANILLA_MIN_Y = {-56, -56, 10};
    public static final int[] VANILLA_MAX_Y = {180, 47, 67};

    private static final int MIN_Y = OverworldNoise.MIN_Y;
    private static final int SPAN = 320 - MIN_Y + 1;
    private static final double FADE = 8.0D;

    public static final CaveSettings VANILLA = new CaveSettings(new double[] {1, 1, 1}, VANILLA_MIN_Y.clone(),
        VANILLA_MAX_Y.clone(), new boolean[] {true, true, true, true}, new int[] {MIN_Y, MIN_Y, MIN_Y, MIN_Y},
        new int[] {320, 320, 320, 320});

    public interface Source {
        CaveSettings get();
    }

    private static volatile Source source;

    public static CaveSettings current() {
        Source s = source;
        if (s == null) {
            return VANILLA;
        }
        CaveSettings c = s.get();
        return c == null ? VANILLA : c;
    }

    public static void setSource(Source s) {
        source = s;
    }

    public boolean on(int kind) {
        return noiseOn[kind];
    }

    public int noiseMinY(int kind) {
        return noiseMin[kind];
    }

    public int noiseMaxY(int kind) {
        return noiseMax[kind];
    }

    final double[] chance;
    final int[] minY;
    final int[] maxY;
    private final boolean[] noiseOn;
    private final int[] noiseMin;
    private final int[] noiseMax;
    private final double[][] closed = new double[4][];

    public CaveSettings(double[] chance, int[] minY, int[] maxY, boolean[] noiseOn, int[] noiseMin, int[] noiseMax) {
        this.chance = new double[3];
        this.minY = new int[3];
        this.maxY = new int[3];
        for (int i = 0; i < 3; i++) {
            this.chance[i] = Math.max(0.0D, chance[i]);
            this.minY[i] = Math.min(minY[i], maxY[i]);
            this.maxY[i] = Math.max(minY[i], maxY[i]);
        }
        this.noiseOn = noiseOn.clone();
        this.noiseMin = new int[4];
        this.noiseMax = new int[4];
        for (int k = 0; k < 4; k++) {
            int lo = Math.min(noiseMin[k], noiseMax[k]);
            int hi = Math.max(noiseMin[k], noiseMax[k]);
            this.noiseMin[k] = lo;
            this.noiseMax[k] = hi;
            if (noiseOn[k] && lo <= MIN_Y && hi >= 320) {
                continue;
            }
            double[] c = new double[SPAN];
            for (int i = 0; i < SPAN; i++) {
                int y = MIN_Y + i;
                if (!noiseOn[k]) {
                    c[i] = 1.0D;
                } else {
                    int dist = y < lo ? lo - y : y > hi ? y - hi : 0;
                    c[i] = Math.min(1.0D, dist / FADE);
                }
            }
            closed[k] = c;
        }
    }

    float probability(int carver, float vanilla) {
        double m = chance[carver];
        if (m == 1.0D) {
            return vanilla;
        }
        // 0 is none at all: nextFloat() can return exactly 0, which "<= 0" would let through.
        return m == 0.0D ? -1.0F : (float) Math.min(1.0D, vanilla * m);
    }

    public double closed(int kind, int y) {
        double[] c = closed[kind];
        if (c == null) {
            return 0.0D;
        }
        int i = y - MIN_Y;
        return c[i < 0 ? 0 : i >= SPAN ? SPAN - 1 : i];
    }

    public boolean noiseVanilla() {
        return closed[0] == null && closed[1] == null && closed[2] == null && closed[3] == null;
    }

    public double chance(int carver) {
        return chance[carver];
    }

    public int minY(int carver) {
        return minY[carver];
    }

    public int maxY(int carver) {
        return maxY[carver];
    }

    @Override
    public boolean equals(Object o) {
        if (!(o instanceof CaveSettings)) {
            return false;
        }
        CaveSettings s = (CaveSettings) o;
        return Arrays.equals(chance, s.chance) && Arrays.equals(minY, s.minY) && Arrays.equals(maxY, s.maxY)
            && Arrays.equals(noiseOn, s.noiseOn) && Arrays.equals(noiseMin, s.noiseMin)
            && Arrays.equals(noiseMax, s.noiseMax);
    }

    @Override
    public int hashCode() {
        return Arrays.hashCode(chance) * 31 + Arrays.hashCode(minY) * 17 + Arrays.hashCode(maxY) + Arrays.hashCode(noiseMin);
    }
}
