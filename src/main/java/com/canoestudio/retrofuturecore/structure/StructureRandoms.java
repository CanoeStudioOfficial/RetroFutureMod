package com.canoestudio.retrofuturecore.structure;

import java.util.Random;

public final class StructureRandoms {

    private StructureRandoms() {
    }

    public static Random start(long worldSeed, int chunkX, int chunkZ) {
        Random random = new Random(worldSeed);
        long a = random.nextLong();
        long b = random.nextLong();
        random.setSeed((long) chunkX * a ^ (long) chunkZ * b ^ worldSeed);
        return random;
    }

    public static Random region(long worldSeed, int regionX, int regionZ, int salt) {
        return new Random((long) regionX * 341873128712L + (long) regionZ * 132897987541L + worldSeed + (long) salt);
    }
}
