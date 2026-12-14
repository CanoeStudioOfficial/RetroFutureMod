package com.canoestudio.retrofuturelushcave.terrain.core;

import java.util.Arrays;

public final class Marks {
    public static final int TICK = 0;
    public static final int POST = 1;
    public static final int REQUEST = 2;
    public static final int FALLEN = 2;
    public static final int LITTER = 10;
    public static final int LITTER_2X2 = 11;
    public static final int VEGETATION = 12;

    private int[] entries = new int[0];
    private int size;

    public static int pack(int localX, int y, int localZ, int kind) {
        return kind << 20 | (y - OverworldNoise.MIN_Y) << 8 | (localX & 15) << 4 | (localZ & 15);
    }

    public static int kind(int entry) {
        return entry >>> 20;
    }

    public static int x(int entry) {
        return entry >> 4 & 15;
    }

    public static int z(int entry) {
        return entry & 15;
    }

    public static int y(int entry) {
        return (entry >> 8 & 0xFFF) + OverworldNoise.MIN_Y;
    }

    public void add(int entry) {
        if (size == entries.length) {
            entries = Arrays.copyOf(entries, Math.max(16, size * 2));
        }
        entries[size++] = entry;
    }

    public int size() {
        return size;
    }

    public int get(int i) {
        return entries[i];
    }

    public int[] toArray() {
        return Arrays.copyOf(entries, size);
    }

    void clear() {
        size = 0;
    }
}
