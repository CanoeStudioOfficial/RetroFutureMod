package com.canoestudio.retrofuturetrailsandtales.structure;

import net.minecraft.util.math.BlockPos;

import java.util.Collections;
import java.util.List;
import java.util.Random;

public final class VanillaRandom {

    private VanillaRandom() {
    }

    public static long seed(int x, int y, int z) {
        long l = (long) (x * 3129871) ^ (long) z * 116129781L ^ (long) y;
        l = l * l * 42317861L + l * 11L;
        return l >> 16;
    }

    public static long seed(BlockPos pos) {
        return seed(pos.getX(), pos.getY(), pos.getZ());
    }

    public static Random at(BlockPos pos) {
        return new Random(seed(pos));
    }

    public static Random positional(long worldSeed, BlockPos pos) {
        long factory = new Random(worldSeed).nextLong();
        return new Random(seed(pos) ^ factory);
    }

    public static <T> void shuffle(List<T> list, Random random) {
        Collections.shuffle(list, random);
    }

    public static long asLong(BlockPos pos) {
        return ((long) pos.getX() & 0x3FFFFFFL) << 38 | ((long) pos.getY() & 0xFFFL) | ((long) pos.getZ() & 0x3FFFFFFL) << 12;
    }

    public static int between(Random random, int min, int max) {
        return random.nextInt(max - min + 1) + min;
    }
}
