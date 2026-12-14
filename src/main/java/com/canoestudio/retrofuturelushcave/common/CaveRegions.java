package com.canoestudio.retrofuturelushcave.common;

import com.canoestudio.retrofuturecore.worldgen.BiomeWeights;
import com.canoestudio.retrofuturelushcave.RetroFutureLushCave;

import java.nio.ByteBuffer;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;

import com.canoestudio.retrofuturelushcave.ModConfig;

import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.MathHelper;
import net.minecraft.world.World;
import net.minecraft.world.WorldType;

public final class CaveRegions {

    public enum Region {
        NONE, LUSH, DRIPSTONE
    }

    public static final double THRESHOLD = 0.40;
    public static final double MIN_THRESHOLD = 0.05;
    public static final int COVER = 4;

    private static final double XZ = 1 / 256.0, Y = 1 / 48.0, XZ2 = 1 / 96.0, Y2 = 1 / 24.0;

    public static final double SLOPE_XZ = 0.75 * 3 * XZ + 0.25 * 3 * XZ2, SLOPE_Y = 0.75 * 3 * Y + 0.25 * 3 * Y2;

    private static final class Keyed {
        final long seed, key;

        Keyed(long seed, long key) {
            this.seed = seed;
            this.key = key;
        }
    }

    private static volatile Keyed last = new Keyed(0, hash(0));

    private static final class Cached {
        final String[] from;
        final double lush, dripstone;

        Cached(String[] from, double lush, double dripstone) {
            this.from = from;
            this.lush = lush;
            this.dripstone = dripstone;
        }
    }

    private static volatile Cached cached = new Cached(null, THRESHOLD, THRESHOLD);

    private static final int BINS = 4096;
    private static volatile long[] tail;

    private static volatile boolean clientKnown;
    private static volatile long clientKey;
    private static volatile boolean clientLush, clientDripstone;
    private static volatile double clientLushThreshold = THRESHOLD, clientDripstoneThreshold = THRESHOLD;

    private CaveRegions() {
    }

    // ---------------------------------------------------------------------------------------------
    // By the noise alone

    public static long key(long seed) {
        Keyed k = last;
        if (k.seed != seed) {
            k = new Keyed(seed, hash(seed));
            last = k;
        }
        return k.key;
    }

    public static double noise(long seed, int x, int y, int z) {
        return noiseKeyed(key(seed), x, y, z);
    }

    public static Region at(long seed, int x, int y, int z) {
        return atKeyed(key(seed), x, y, z);
    }

    public static double noiseKeyed(long key, int x, int y, int z) {
        return 0.75 * value(key, x * XZ, y * Y, z * XZ) + 0.25 * value(key + 1, x * XZ2, y * Y2, z * XZ2);
    }

    public static Region atKeyed(long key, int x, int y, int z) {
        Cached t = thresholds();
        return atKeyed(key, x, y, z, t.lush, t.dripstone);
    }

    public static Region atKeyed(long key, int x, int y, int z, double lush, double dripstone) {
        double n = noiseKeyed(key, x, y, z);
        return n > dripstone ? Region.DRIPSTONE : n < -lush ? Region.LUSH : Region.NONE;
    }

    public static double lushThreshold() {
        return thresholds().lush;
    }

    public static double dripstoneThreshold() {
        return thresholds().dripstone;
    }

    private static Cached thresholds() {
        Cached c = cached;
        String[] now = BiomeWeights.lines();
        if (c.from != now) {
            c = new Cached(now, threshold(RetroFutureLushCave.BIOME_WEIGHTS.get("lush_caves")),
                    threshold(RetroFutureLushCave.BIOME_WEIGHTS.get("dripstone_caves")));
            cached = c;
        }
        return c;
    }

    public static double threshold(double weight) {
        if (weight == 1.0D) {
            return THRESHOLD;
        }
        if (!(weight > 0.0D)) {
            return Double.POSITIVE_INFINITY;
        }
        long[] t = distribution();
        double target = weight * tailAt(t, THRESHOLD);
        if (target >= t[0]) {
            return MIN_THRESHOLD;
        }
        int i = 0;
        while (i < BINS && t[i + 1] >= target) {
            i++;
        }
        // t[i] >= target > t[i + 1]: inside bin i, linearly
        double width = t[i] - t[i + 1];
        double at = (i + (width > 0 ? (t[i] - target) / width : 0.0D)) / BINS;
        return Math.max(MIN_THRESHOLD, at);
    }

    public static double share(double threshold) {
        long[] t = distribution();
        return 0.5 * tailAt(t, threshold) / t[0];
    }

    private static double tailAt(long[] t, double threshold) {
        if (threshold <= 0) {
            return t[0];
        }
        if (threshold >= 1) {
            return 0;
        }
        double f = threshold * BINS;
        int i = (int) f;
        return t[i] - (f - i) * (t[i] - t[i + 1]);
    }

    private static long[] distribution() {
        long[] t = tail;
        if (t != null) {
            return t;
        }
        long[] hist = new long[BINS + 1];
        for (int k = 0; k < 16; k++) {
            long key = hash(0x43617665L + k);
            for (int x = 0; x < 64; x++) {
                for (int z = 0; z < 64; z++) {
                    for (int y = 0; y < 16; y++) {
                        double n = Math.abs(noiseKeyed(key, x * 97, y * 17, z * 97));
                        hist[Math.min(BINS, (int) (n * BINS))]++;
                    }
                }
            }
        }
        t = new long[BINS + 2];
        for (int i = BINS; i >= 0; i--) {
            t[i] = t[i + 1] + hist[i];
        }
        tail = t;
        return t;
    }

    public static boolean mayContain(long seed, Region kind, int minX, int minZ, int minY, int maxY) {
        long key = key(seed);
        double threshold = kind == Region.LUSH ? lushThreshold() : dripstoneThreshold();
        if (Double.isInfinite(threshold)) {
            return false;
        }
        double margin = 8 * SLOPE_XZ + 2 * SLOPE_Y;
        for (int x = minX; x <= minX + 16; x += 8) {
            for (int z = minZ; z <= minZ + 16; z += 8) {
                for (int y = minY; y <= maxY + 3; y += 4) {
                    double n = noiseKeyed(key, x, y, z);
                    if (kind == Region.LUSH ? n < -threshold + margin : n > threshold - margin) {
                        return true;
                    }
                }
            }
        }
        return false;
    }

    // ---------------------------------------------------------------------------------------------
    // In a world: config, dimension and world type included; on a client, the server's answer

    public static boolean lush(World world, int x, int y, int z) {
        return in(world, Region.LUSH, x, y, z);
    }

    public static boolean dripstone(World world, int x, int y, int z) {
        return in(world, Region.DRIPSTONE, x, y, z);
    }

    public static boolean underground(World world, BlockPos pos) {
        return pos.getY() <= world.getHeight(pos.getX(), pos.getZ()) - COVER;
    }

    private static boolean in(World world, Region kind, int x, int y, int z) {
        if (world.provider.getDimension() != 0 || world.getWorldType() == WorldType.FLAT) {
            return false;
        }
        if (!world.isRemote) {
            // A world with 1.18 terrain: its own lush and dripstone caves, 1.18's biomes in three dimensions.
            int biome = com.canoestudio.retrofuturelushcave.terrain.ModernTerrain.biomeAt(world, x, y, z);
            if (biome >= 0) {
                return biome == (kind == Region.LUSH ? com.canoestudio.retrofuturelushcave.terrain.core.Biomes.LUSH_CAVES
                        : com.canoestudio.retrofuturelushcave.terrain.core.Biomes.DRIPSTONE_CAVES);
            }
        }
        if (world.isRemote) {
            if (!clientKnown || !(kind == Region.LUSH ? clientLush : clientDripstone)) {
                return false;
            }
            return atKeyed(clientKey, x, y, z, clientLushThreshold, clientDripstoneThreshold) == kind;
        }
        if (!(kind == Region.LUSH ? ModConfig.caves.lushRegions : ModConfig.caves.dripstoneRegions)) {
            return false;
        }
        return atKeyed(key(world.getSeed()), x, y, z) == kind;
    }

    static void receive(long key, boolean lush, boolean dripstone, double lushThreshold, double dripstoneThreshold) {
        clientKey = key;
        clientLush = lush;
        clientDripstone = dripstone;
        clientLushThreshold = lushThreshold;
        clientDripstoneThreshold = dripstoneThreshold;
        clientKnown = true;
    }

    static void forget() {
        clientKnown = false;
    }

    // ---------------------------------------------------------------------------------------------

    private static long hash(long seed) {
        try {
            byte[] digest = MessageDigest.getInstance("SHA-256").digest(ByteBuffer.allocate(8).putLong(seed).array());
            return ByteBuffer.wrap(digest).getLong();
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException("every Java has SHA-256", e);
        }
    }

    private static double value(long seed, double x, double y, double z) {
        int x0 = MathHelper.floor(x), y0 = MathHelper.floor(y), z0 = MathHelper.floor(z);
        double fx = smooth(x - x0), fy = smooth(y - y0), fz = smooth(z - z0);
        double c00 = lerp(fx, lattice(seed, x0, y0, z0), lattice(seed, x0 + 1, y0, z0));
        double c10 = lerp(fx, lattice(seed, x0, y0 + 1, z0), lattice(seed, x0 + 1, y0 + 1, z0));
        double c01 = lerp(fx, lattice(seed, x0, y0, z0 + 1), lattice(seed, x0 + 1, y0, z0 + 1));
        double c11 = lerp(fx, lattice(seed, x0, y0 + 1, z0 + 1), lattice(seed, x0 + 1, y0 + 1, z0 + 1));
        return lerp(fz, lerp(fy, c00, c10), lerp(fy, c01, c11));
    }

    private static double smooth(double t) {
        return t * t * (3 - 2 * t);
    }

    private static double lerp(double t, double a, double b) {
        return a + t * (b - a);
    }

    private static double lattice(long seed, int x, int y, int z) {
        long h = seed ^ (x * 0x9E3779B97F4A7C15L) ^ (y * 0xC2B2AE3D27D4EB4FL) ^ (z * 0x165667B19E3779F9L);
        h ^= h >>> 33;
        h *= 0xFF51AFD7ED558CCDL;
        h ^= h >>> 33;
        h *= 0xC4CEB9FE1A85EC53L;
        h ^= h >>> 33;
        return (h >>> 11) * (2.0 / (1L << 53)) - 1.0;
    }
}
