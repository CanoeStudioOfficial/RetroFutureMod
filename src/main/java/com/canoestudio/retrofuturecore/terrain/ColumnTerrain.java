package com.canoestudio.retrofuturecore.terrain;

public interface ColumnTerrain {

    int height(int x, int z);

    default boolean wet(int x, int z) {
        return false;
    }

    default int floor(int x, int z) {
        return height(x, z);
    }
}
