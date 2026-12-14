package com.canoestudio.retrofuturecore.presentation.versions;

public final class BiomeBlend {

    public static volatile int radius = 1;

    public static volatile boolean smooth;

    private BiomeBlend() {
    }

    public static int low() {
        return -radius;
    }

    public static int high() {
        return radius;
    }

    public static int count() {
        int side = 2 * radius + 1;
        return side * side;
    }
}
