package com.canoestudio.retrofuturecore.worldgen;

public final class SpawnListHooks {

    private SpawnListHooks() {
    }

    public static int switchIndex(int[] table, int ordinal) {
        return ordinal >= 0 && ordinal < table.length ? table[ordinal] : 0;
    }
}
