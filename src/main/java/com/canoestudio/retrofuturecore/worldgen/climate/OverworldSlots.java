package com.canoestudio.retrofuturecore.worldgen.climate;

public final class OverworldSlots {

    private OverworldSlots() {
    }

    private static final long[] TEMPERATURES = bounds(-0.45F, -0.15F, 0.2F, 0.55F);
    private static final long[] HUMIDITIES = bounds(-0.35F, -0.1F, 0.1F, 0.3F);
    private static final long[] EROSIONS = bounds(-0.78F, -0.375F, -0.2225F, 0.05F, 0.45F, 0.55F);
    private static final long[] CONTINENTALNESS = bounds(-1.05F, -0.455F, -0.19F, -0.11F, 0.03F, 0.3F);
    private static final long[] WEIRDNESS = bounds(-0.93333334F, -0.7666667F, -0.56666666F, -0.4F, -0.26666668F,
            -0.05F, 0.05F, 0.26666668F, 0.4F, 0.56666666F, 0.7666667F, 0.93333334F);

    public static final int MUSHROOM_FIELDS = 0, DEEP_OCEAN = 1, OCEAN = 2, COAST = 3, NEAR_INLAND = 4, MID_INLAND = 5,
            FAR_INLAND = 6;

    public enum Slice {
        MID, HIGH, PEAKS, LOW, VALLEY
    }

    private static final Slice[] SLICES = {Slice.MID, Slice.HIGH, Slice.PEAKS, Slice.HIGH, Slice.MID, Slice.LOW,
            Slice.VALLEY, Slice.LOW, Slice.MID, Slice.HIGH, Slice.PEAKS, Slice.HIGH, Slice.MID};

    private static long[] bounds(float... upper) {
        long[] out = new long[upper.length];
        for (int i = 0; i < upper.length; i++) {
            out[i] = (long) (upper[i] * 10000.0F);
        }
        return out;
    }

    private static int band(long[] upper, long v) {
        for (int i = 0; i < upper.length; i++) {
            if (v <= upper[i]) {
                return i;
            }
        }
        return upper.length;
    }

    public static int temperature(long t) {
        return band(TEMPERATURES, t);
    }

    public static int humidity(long h) {
        return band(HUMIDITIES, h);
    }

    public static int erosion(long e) {
        return band(EROSIONS, e);
    }

    public static int continentalness(long c) {
        return band(CONTINENTALNESS, c);
    }

    public static int sliceIndex(long w) {
        return band(WEIRDNESS, w);
    }

    public static Slice slice(long w) {
        return SLICES[sliceIndex(w)];
    }

    public static boolean negative(long w) {
        return sliceIndex(w) < 6;
    }

    public static boolean plateau(long continentalness, long erosion, long weirdness) {
        int c = continentalness(continentalness);
        int e = erosion(erosion);
        switch (slice(weirdness)) {
            case PEAKS:
            case HIGH:
                // addPeaks / addHighSlice: mid to far inland at erosion 2, far inland at erosion 3.
                return (c >= MID_INLAND && e == 2) || (c == FAR_INLAND && e == 3);
            case MID:
                // addMidSlice: far inland at erosion 1 and 2.
                return c == FAR_INLAND && (e == 1 || e == 2);
            default:
                return false;
        }
    }
}
