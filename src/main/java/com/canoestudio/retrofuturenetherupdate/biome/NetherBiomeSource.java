package com.canoestudio.retrofuturenetherupdate.biome;

import com.google.common.hash.Hashing;

import net.minecraft.init.Biomes;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.biome.Biome;
import net.minecraft.world.biome.BiomeProvider;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;

public final class NetherBiomeSource extends BiomeProvider {

    public static final int COLUMN_Y = 64;

    static final class Point {
        final NetherBiomes.Kind kind;
        final float temperature;
        final float humidity;
        final float altitude;
        final float weirdness;
        final float offset;
        final float weight;

        Point(NetherBiomes.Kind kind, float temperature, float humidity, float altitude, float weirdness, float offset, float weight) {
            this.kind = kind;
            this.temperature = temperature;
            this.humidity = humidity;
            this.altitude = altitude;
            this.weirdness = weirdness;
            this.offset = offset;
            this.weight = weight;
        }

        float fitness(float t, float h, float a, float w) {
            float f = (this.temperature - t) * (this.temperature - t) + (this.humidity - h) * (this.humidity - h)
                    + (this.altitude - a) * (this.altitude - a) + (this.weirdness - w) * (this.weirdness - w)
                    + (this.offset - 0.0F) * (this.offset - 0.0F);
            return this.weight == 1.0F ? f : f / this.weight;
        }
    }

    static List<Point> points(Map<NetherBiomes.Kind, Float> weights, boolean registeredOnly) {
        List<Point> all = Arrays.asList(
                new Point(NetherBiomes.Kind.NETHER_WASTES, 0.0F, 0.0F, 0.0F, 0.0F, 0.0F, weight(weights, NetherBiomes.Kind.NETHER_WASTES)),
                new Point(NetherBiomes.Kind.SOUL_SAND_VALLEY, 0.0F, -0.5F, 0.0F, 0.0F, 0.0F, weight(weights, NetherBiomes.Kind.SOUL_SAND_VALLEY)),
                new Point(NetherBiomes.Kind.CRIMSON_FOREST, 0.4F, 0.0F, 0.0F, 0.0F, 0.0F, weight(weights, NetherBiomes.Kind.CRIMSON_FOREST)),
                new Point(NetherBiomes.Kind.WARPED_FOREST, 0.0F, 0.5F, 0.0F, 0.0F, 0.375F, weight(weights, NetherBiomes.Kind.WARPED_FOREST)),
                new Point(NetherBiomes.Kind.BASALT_DELTAS, -0.5F, 0.0F, 0.0F, 0.0F, 0.175F, weight(weights, NetherBiomes.Kind.BASALT_DELTAS)));
        List<Point> kept = new ArrayList<Point>();
        for (Point p : all) {
            if (p.weight > 0.0F && (!registeredOnly || NetherBiomes.biome(p.kind) != null)) {
                kept.add(p);
            }
        }
        return kept;
    }

    private static float weight(Map<NetherBiomes.Kind, Float> weights, NetherBiomes.Kind kind) {
        Float w = weights.get(kind);
        return w == null ? 1.0F : w;
    }

    private static final double[] AMPLITUDES = {1.0D, 1.0D};

    private final long seed;
    private final long zoomSeed;
    private final Noise.MaxMin temperature;
    private final Noise.MaxMin humidity;
    private final Noise.MaxMin altitude;
    private final Noise.MaxMin weirdness;
    private final List<Point> points;
    private final List<OtherNethers.Region> regions;
    @Nullable
    private final ThreadLocal<RegionLayer> layers;

    private final Map<Long, Biome[]> columns = new LinkedHashMap<Long, Biome[]>(256, 0.75F, true) {
        @Override
        protected boolean removeEldestEntry(Map.Entry<Long, Biome[]> eldest) {
            return size() > 1024;
        }
    };

    public NetherBiomeSource(long seed, Map<NetherBiomes.Kind, Float> weights) {
        this(seed, weights, true, OtherNethers.regions());
    }

    public NetherBiomeSource(long seed, Map<NetherBiomes.Kind, Float> weights, boolean registeredOnly) {
        this(seed, weights, registeredOnly, Collections.<OtherNethers.Region>emptyList());
    }

    public NetherBiomeSource(final long seed, Map<NetherBiomes.Kind, Float> weights, boolean registeredOnly, List<OtherNethers.Region> regions) {
        this.seed = seed;
        this.zoomSeed = Hashing.sha256().hashLong(seed).asLong();
        this.temperature = new Noise.MaxMin(new Random(seed), -7, AMPLITUDES);
        this.humidity = new Noise.MaxMin(new Random(seed + 1L), -7, AMPLITUDES);
        this.altitude = new Noise.MaxMin(new Random(seed + 2L), -7, AMPLITUDES);
        this.weirdness = new Noise.MaxMin(new Random(seed + 3L), -7, AMPLITUDES);
        this.points = points(weights, registeredOnly);
        this.regions = new ArrayList<OtherNethers.Region>(regions);
        if (this.regions.isEmpty()) {
            this.layers = null;
        } else {
            final int[] ids = new int[this.regions.size() + 1];
            final int[] w = new int[ids.length];
            w[0] = OtherNethers.VANILLA_WEIGHT;
            for (int i = 0; i < this.regions.size(); i++) {
                ids[i + 1] = i + 1;
                w[i + 1] = this.regions.get(i).weight;
            }
            this.layers = new ThreadLocal<RegionLayer>() {
                @Override
                protected RegionLayer initialValue() {
                    return new RegionLayer(seed, ids, w, OtherNethers.REGION_SIZE);
                }
            };
        }
    }

    public int region(int qx, int qz) {
        return this.layers == null ? 0 : this.layers.get().region(qx, qz);
    }

    public Biome noiseBiome(int qx, int qz) {
        NetherBiomes.Kind kind = noiseKind(qx, 0, qz);
        int r = region(qx, qz);
        if (r > 0) {
            Biome b = this.regions.get(r - 1).slot(kind);
            if (b != null) {
                return b;
            }
        }
        return NetherBiomes.biomeOrHell(kind);
    }

    public long seed() {
        return this.seed;
    }

    public NetherBiomes.Kind noiseKind(int qx, int qy, int qz) {
        float t = (float) this.temperature.getValue(qx, 0.0D, qz);
        float h = (float) this.humidity.getValue(qx, 0.0D, qz);
        float a = (float) this.altitude.getValue(qx, 0.0D, qz);
        float w = (float) this.weirdness.getValue(qx, 0.0D, qz);
        Point best = null;
        float bestFit = Float.MAX_VALUE;
        for (Point p : this.points) {
            float f = p.fitness(t, h, a, w);
            if (best == null || f < bestFit) {
                best = p;
                bestFit = f;
            }
        }
        return best == null ? NetherBiomes.Kind.NETHER_WASTES : best.kind;
    }

    public NetherBiomes.Kind blockKind(int x, int y, int z) {
        int i = x - 2;
        int j = y - 2;
        int k = z - 2;
        int l = i >> 2;
        int i1 = j >> 2;
        int j1 = k >> 2;
        double d0 = (double) (i & 3) / 4.0D;
        double d1 = (double) (j & 3) / 4.0D;
        double d2 = (double) (k & 3) / 4.0D;
        int best = 0;
        double bestDist = Double.MAX_VALUE;
        for (int c = 0; c < 8; ++c) {
            boolean fx = (c & 4) == 0;
            boolean fy = (c & 2) == 0;
            boolean fz = (c & 1) == 0;
            double dist = fiddledDistance(this.zoomSeed, fx ? l : l + 1, fy ? i1 : i1 + 1, fz ? j1 : j1 + 1,
                    fx ? d0 : d0 - 1.0D, fy ? d1 : d1 - 1.0D, fz ? d2 : d2 - 1.0D);
            if (c == 0 || bestDist > dist) {
                best = c;
                bestDist = dist;
            }
        }
        return noiseKind((best & 4) == 0 ? l : l + 1, (best & 2) == 0 ? i1 : i1 + 1, (best & 1) == 0 ? j1 : j1 + 1);
    }

    private static long fastNext(long seed, long salt) {
        seed = seed * (seed * 6364136223846793005L + 1442695040888963407L);
        return seed + salt;
    }

    private static double fiddledDistance(long seed, int x, int y, int z, double dx, double dy, double dz) {
        long r = fastNext(seed, x);
        r = fastNext(r, y);
        r = fastNext(r, z);
        r = fastNext(r, x);
        r = fastNext(r, y);
        r = fastNext(r, z);
        double fx = fiddle(r);
        r = fastNext(r, seed);
        double fy = fiddle(r);
        r = fastNext(r, seed);
        double fz = fiddle(r);
        return sqr(dz + fz) + sqr(dy + fy) + sqr(dx + fx);
    }

    private static double fiddle(long r) {
        double d = (double) ((int) Math.floorMod(r >> 24, 1024L)) / 1024.0D;
        return (d - 0.5D) * 0.9D;
    }

    private static double sqr(double d) {
        return d * d;
    }

    // ------------------------------------------------------------------------------------------
    // 1.12.2's BiomeProvider: one biome per column.
    // ------------------------------------------------------------------------------------------

    public Biome[] chunk(int cx, int cz) {
        Long key = (long) cx & 0xFFFFFFFFL | ((long) cz & 0xFFFFFFFFL) << 32;
        synchronized (this.columns) {
            Biome[] cached = this.columns.get(key);
            if (cached != null) {
                return cached;
            }
        }
        Biome[] out = new Biome[256];
        // The fuzz only ever picks a cell next to the block's own (offset by -2): a 6x6 cell window covers the chunk.
        int qx0 = ((cx << 4) - 2 >> 2);
        int qz0 = ((cz << 4) - 2 >> 2);
        Biome[] cells = new Biome[6 * 6];
        for (int x = 0; x < 16; x++) {
            for (int z = 0; z < 16; z++) {
                out[z << 4 | x] = blockBiomeCached(cells, qx0, qz0, (cx << 4) + x, COLUMN_Y, (cz << 4) + z);
            }
        }
        synchronized (this.columns) {
            this.columns.put(key, out);
        }
        return out;
    }

    private Biome blockBiomeCached(Biome[] cells, int qx0, int qz0, int x, int y, int z) {
        int i = x - 2;
        int j = y - 2;
        int k = z - 2;
        int l = i >> 2;
        int i1 = j >> 2;
        int j1 = k >> 2;
        double d0 = (double) (i & 3) / 4.0D;
        double d1 = (double) (j & 3) / 4.0D;
        double d2 = (double) (k & 3) / 4.0D;
        int best = 0;
        double bestDist = Double.MAX_VALUE;
        for (int c = 0; c < 8; ++c) {
            boolean fx = (c & 4) == 0;
            boolean fy = (c & 2) == 0;
            boolean fz = (c & 1) == 0;
            double dist = fiddledDistance(this.zoomSeed, fx ? l : l + 1, fy ? i1 : i1 + 1, fz ? j1 : j1 + 1,
                    fx ? d0 : d0 - 1.0D, fy ? d1 : d1 - 1.0D, fz ? d2 : d2 - 1.0D);
            if (c == 0 || bestDist > dist) {
                best = c;
                bestDist = dist;
            }
        }
        int qx = (best & 4) == 0 ? l : l + 1;
        int qz = (best & 1) == 0 ? j1 : j1 + 1;
        int index = (qx - qx0) * 6 + (qz - qz0);
        if (index < 0 || index >= cells.length || qx - qx0 >= 6 || qz - qz0 >= 6) {
            return noiseBiome(qx, qz);
        }
        Biome biome = cells[index];
        if (biome == null) {
            biome = noiseBiome(qx, qz);
            cells[index] = biome;
        }
        return biome;
    }

    public static void dump(long seed, int qx0, int qz0, int n, java.io.PrintWriter out) {
        NetherBiomeSource source = new NetherBiomeSource(seed, java.util.Collections.<NetherBiomes.Kind, Float>emptyMap(), false);
        out.println("# nether noise biomes, Minecraft 1.16.5 ids: seed=" + seed + " qx0=" + qx0 + " qz0=" + qz0 + " n=" + n + " scale=4 y=0");
        StringBuilder row = new StringBuilder();
        for (int z = 0; z < n; z++) {
            row.setLength(0);
            for (int x = 0; x < n; x++) {
                if (x > 0) {
                    row.append(' ');
                }
                row.append(source.noiseKind(qx0 + x, 0, qz0 + z).vanillaId);
            }
            out.println(row);
        }
    }

    @Override
    public List<Biome> getBiomesToSpawnIn() {
        return Collections.emptyList();
    }

    @Override
    public Biome getBiome(BlockPos pos) {
        return getBiome(pos, Biomes.HELL);
    }

    @Override
    public Biome getBiome(BlockPos pos, @Nullable Biome defaultBiome) {
        return chunk(pos.getX() >> 4, pos.getZ() >> 4)[(pos.getZ() & 15) << 4 | (pos.getX() & 15)];
    }

    @Override
    public float getTemperatureAtHeight(float temperature, int height) {
        return temperature;
    }

    @Override
    public Biome[] getBiomesForGeneration(@Nullable Biome[] biomes, int x, int z, int width, int height) {
        // 1.12.2 asks at 1:4 here, as its own layers work: the noise biome of each cell.
        if (biomes == null || biomes.length < width * height) {
            biomes = new Biome[width * height];
        }
        for (int dz = 0; dz < height; dz++) {
            for (int dx = 0; dx < width; dx++) {
                biomes[dz * width + dx] = noiseBiome(x + dx, z + dz);
            }
        }
        return biomes;
    }

    @Override
    public Biome[] getBiomes(@Nullable Biome[] oldBiomeList, int x, int z, int width, int depth) {
        return getBiomes(oldBiomeList, x, z, width, depth, true);
    }

    @Override
    public Biome[] getBiomes(@Nullable Biome[] listToReuse, int x, int z, int width, int length, boolean cacheFlag) {
        if (listToReuse == null || listToReuse.length < width * length) {
            listToReuse = new Biome[width * length];
        }
        if (width == 16 && length == 16 && (x & 15) == 0 && (z & 15) == 0) {
            System.arraycopy(chunk(x >> 4, z >> 4), 0, listToReuse, 0, 256);
            return listToReuse;
        }
        for (int dz = 0; dz < length; dz++) {
            for (int dx = 0; dx < width; dx++) {
                listToReuse[dz * width + dx] = getBiome(new BlockPos(x + dx, 0, z + dz));
            }
        }
        return listToReuse;
    }

    @Override
    public boolean areBiomesViable(int x, int z, int radius, List<Biome> allowed) {
        int x0 = x - radius >> 2;
        int z0 = z - radius >> 2;
        int x1 = x + radius >> 2;
        int z1 = z + radius >> 2;
        for (int qx = x0; qx <= x1; qx++) {
            for (int qz = z0; qz <= z1; qz++) {
                if (!allowed.contains(noiseBiome(qx, qz))) {
                    return false;
                }
            }
        }
        return true;
    }

    @Override
    @Nullable
    public BlockPos findBiomePosition(int x, int z, int range, List<Biome> biomes, Random random) {
        int x0 = x - range >> 2;
        int z0 = z - range >> 2;
        int x1 = x + range >> 2;
        int z1 = z + range >> 2;
        BlockPos found = null;
        int count = 0;
        for (int qz = z0; qz <= z1; qz++) {
            for (int qx = x0; qx <= x1; qx++) {
                if (biomes.contains(noiseBiome(qx, qz)) && (found == null || random.nextInt(count + 1) == 0)) {
                    found = new BlockPos(qx << 2, 0, qz << 2);
                    count++;
                }
            }
        }
        return found;
    }

    @Override
    public boolean isFixedBiome() {
        return false;
    }

    @Override
    public Biome getFixedBiome() {
        return Biomes.HELL;
    }

    @Override
    public void cleanupCache() {
    }
}
