package com.canoestudio.retrofuturecore.worldgen.climate;

import java.util.LinkedHashMap;
import java.util.Map;

public final class ModernClimate {

    public static final int TEMPERATURE = 0, HUMIDITY = 1, CONTINENTALNESS = 2, EROSION = 3, WEIRDNESS = 4;
    public static final int VALUES = 5;

    public final long seed;
    private final NormalNoise shift;
    private final NormalNoise temperature;
    private final NormalNoise vegetation;
    private final NormalNoise continentalness;
    private final NormalNoise erosion;
    private final NormalNoise ridge;

    private static final Map<Long, ModernClimate> RECENT = new LinkedHashMap<Long, ModernClimate>(8, 0.75F, true);
    private static final int KEEP = 4;

    public ModernClimate(long seed) {
        this.seed = seed;
        // RandomState: the noises' random is the world seed's Xoroshiro, forked; each noise from the hash of its id.
        Xoroshiro.Positional positional = Xoroshiro.ofSeed(seed).forkPositional();
        // NoiseData's parameters (1.18 to 26.x; "normal" biomes, not large).
        this.shift = noise(positional, "offset", -3, 1, 1, 1, 0);
        this.temperature = noise(positional, "temperature", -10, 1.5, 0, 1, 0, 0, 0);
        this.vegetation = noise(positional, "vegetation", -8, 1, 1, 0, 0, 0, 0);
        this.continentalness = noise(positional, "continentalness", -9, 1, 1, 2, 2, 2, 1, 1, 1, 1);
        this.erosion = noise(positional, "erosion", -9, 1, 1, 0, 1, 1);
        this.ridge = noise(positional, "ridge", -7, 1, 2, 1, 0, 0, 0);
    }

    public static ModernClimate of(long seed) {
        synchronized (RECENT) {
            ModernClimate c = RECENT.get(seed);
            if (c == null) {
                c = new ModernClimate(seed);
                RECENT.put(seed, c);
                if (RECENT.size() > KEEP) {
                    RECENT.remove(RECENT.keySet().iterator().next());
                }
            }
            return c;
        }
    }

    private static NormalNoise noise(Xoroshiro.Positional positional, String name, int firstOctave, double... amplitudes) {
        return new NormalNoise(positional.fromHashOf("minecraft:" + name), firstOctave, amplitudes);
    }

    public void sample(int x, int z, double[] out) {
        double sx = shiftX(x, z);
        double sz = shiftZ(x, z);
        out[TEMPERATURE] = shifted(this.temperature, x, z, sx, sz);
        out[HUMIDITY] = shifted(this.vegetation, x, z, sx, sz);
        out[CONTINENTALNESS] = shifted(this.continentalness, x, z, sx, sz);
        out[EROSION] = shifted(this.erosion, x, z, sx, sz);
        out[WEIRDNESS] = shifted(this.ridge, x, z, sx, sz);
    }

    public void sampleTerrain(int x, int z, double[] out) {
        double sx = shiftX(x, z);
        double sz = shiftZ(x, z);
        out[CONTINENTALNESS] = shifted(this.continentalness, x, z, sx, sz);
        out[EROSION] = shifted(this.erosion, x, z, sx, sz);
        out[WEIRDNESS] = shifted(this.ridge, x, z, sx, sz);
    }

    private double shiftX(int x, int z) {
        return this.shift.getValue((double) x * 0.25D, 0.0D, (double) z * 0.25D) * 4.0D;
    }

    private double shiftZ(int x, int z) {
        return this.shift.getValue((double) z * 0.25D, (double) x * 0.25D, 0.0D) * 4.0D;
    }

    private static double shifted(NormalNoise noise, int x, int z, double shiftX, double shiftZ) {
        return noise.getValue((double) x * 0.25D + shiftX, 0.0D, (double) z * 0.25D + shiftZ);
    }

    public static long quantize(double v) {
        return (long) ((float) v * 10000.0F);
    }
}
