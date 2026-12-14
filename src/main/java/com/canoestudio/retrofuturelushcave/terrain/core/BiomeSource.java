package com.canoestudio.retrofuturelushcave.terrain.core;

public final class BiomeSource {
    private static final int BITS = 7;
    private static final int SIZE = 1 << BITS;
    private static final int MASK = SIZE - 1;
    public static final int MIN_QUART_Y = OverworldNoise.MIN_Y >> 2;
    public static final int QUARTS_Y = OverworldNoise.HEIGHT >> 2;

    private final OverworldNoise noise;
    private final ColumnCache columns;
    private final Climate climate;
    private final long[] keys = new long[SIZE * SIZE];
    private final boolean[] present = new boolean[SIZE * SIZE];
    private final Climate.Column[] cached = new Climate.Column[SIZE * SIZE];
    private final double[] offsets = new double[SIZE * SIZE];
    private final long[] climates = new long[SIZE * SIZE * 5];
    private final byte[] stored = new byte[SIZE * SIZE * QUARTS_Y];
    private final double[] column = new double[OverworldNoise.COL_SIZE];
    private final int[] generations = new int[SIZE * SIZE];
    java.util.Map<Long, byte[]> overrides;

    private byte[] override(int qx, int qz) {
        java.util.Map<Long, byte[]> o = overrides;
        return o == null ? null : o.get((long) (qx >> 2) << 32 | ((qz >> 2) & 0xFFFFFFFFL));
    }

    public BiomeSource(OverworldNoise noise, ColumnCache columns, Climate climate) {
        this.noise = noise;
        this.columns = columns;
        this.climate = climate;
    }

    private int slot(int qx, int qz) {
        int slot = (qx & MASK) << BITS | (qz & MASK);
        long key = (long) qx << 32 | (qz & 0xFFFFFFFFL);
        if (!present[slot] || keys[slot] != key || generations[slot] != columns.generation()) {
            generations[slot] = columns.generation();
            int x = qx << 2;
            int z = qz << 2;
            columns.get(x, z, column);
            double sx = column[OverworldNoise.COL_SHIFT_X];
            double sz = column[OverworldNoise.COL_SHIFT_Z];
            long t = Climate.quantize((float) noise.shifted(noise.temperature, x, z, sx, sz));
            long h = Climate.quantize((float) noise.shifted(noise.vegetation, x, z, sx, sz));
            long c = Climate.quantize((float) column[OverworldNoise.COL_CONTINENTS]);
            long e = Climate.quantize((float) column[OverworldNoise.COL_EROSION]);
            long w = Climate.quantize((float) column[OverworldNoise.COL_RIDGES]);
            Climate.Column col = cached[slot];
            if (col == null) {
                col = climate.newColumn();
                cached[slot] = col;
            }
            climate.column(col, t, h, c, e, w);
            int at = slot * 5;
            climates[at] = t;
            climates[at + 1] = h;
            climates[at + 2] = c;
            climates[at + 3] = e;
            climates[at + 4] = w;
            offsets[slot] = column[OverworldNoise.COL_OFFSET];
            java.util.Arrays.fill(stored, slot * QUARTS_Y, (slot + 1) * QUARTS_Y, (byte) -1);
            keys[slot] = key;
            present[slot] = true;
        }
        return slot;
    }

    public void target(int qx, int qy, int qz, long[] out) {
        int slot = slot(qx, qz);
        int at = slot * 5;
        out[Climate.TEMPERATURE] = climates[at];
        out[Climate.HUMIDITY] = climates[at + 1];
        out[Climate.CONTINENTALNESS] = climates[at + 2];
        out[Climate.EROSION] = climates[at + 3];
        out[Climate.DEPTH] = Climate.quantize((float) OverworldNoise.depth(qy << 2, offsets[slot]));
        out[Climate.WEIRDNESS] = climates[at + 4];
        out[Climate.OFFSET] = 0L;
    }

    public int biome(int qx, int qy, int qz) {
        if (overrides != null && qy >= MIN_QUART_Y && qy < MIN_QUART_Y + QUARTS_Y) {
            byte[] o = override(qx, qz);
            if (o != null) {
                return o[((qx & 3) * 4 + (qz & 3)) * QUARTS_Y + qy - MIN_QUART_Y];
            }
        }
        int slot = slot(qx, qz);
        long depth = Climate.quantize((float) OverworldNoise.depth(qy << 2, offsets[slot]));
        return climate.biome(cached[slot], depth);
    }

    public int stored(int qx, int qy, int qz) {
        if (overrides != null) {
            byte[] o = override(qx, qz);
            if (o != null) {
                int y = qy < MIN_QUART_Y ? 0 : qy >= MIN_QUART_Y + QUARTS_Y ? QUARTS_Y - 1 : qy - MIN_QUART_Y;
                return o[((qx & 3) * 4 + (qz & 3)) * QUARTS_Y + y];
            }
        }
        return storedInSlot(slot(qx, qz), qy);
    }

    public int slotOf(int qx, int qz) {
        return slot(qx, qz);
    }

    public int storedInSlot(int slot, int qy) {
        int y = qy < MIN_QUART_Y ? 0 : qy >= MIN_QUART_Y + QUARTS_Y ? QUARTS_Y - 1 : qy - MIN_QUART_Y;
        int at = slot * QUARTS_Y + y;
        int b = stored[at];
        if (b < 0) {
            long depth = Climate.quantize((float) OverworldNoise.depth((y + MIN_QUART_Y) << 2, offsets[slot]));
            b = climate.biome(cached[slot], depth);
            stored[at] = (byte) b;
        }
        return b;
    }

    public void fillChunk(int cx, int cz, byte[] out) {
        byte[] o = override(cx << 2, cz << 2);
        if (o != null && o != out) {
            System.arraycopy(o, 0, out, 0, o.length);
            return;
        }
        int qx0 = cx << 2;
        int qz0 = cz << 2;
        for (int qx = 0; qx < 4; qx++) {
            for (int qz = 0; qz < 4; qz++) {
                int slot = slot(qx0 + qx, qz0 + qz);
                Climate.Column col = cached[slot];
                double offset = offsets[slot];
                int at = (qx * 4 + qz) * QUARTS_Y;
                int from = slot * QUARTS_Y;
                for (int qy = 0; qy < QUARTS_Y; qy++) {
                    int b = stored[from + qy];
                    if (b < 0) {
                        long depth = Climate.quantize((float) OverworldNoise.depth((qy + MIN_QUART_Y) << 2, offset));
                        b = climate.biome(col, depth);
                        stored[from + qy] = (byte) b;
                    }
                    out[at + qy] = (byte) b;
                }
            }
        }
    }
}
