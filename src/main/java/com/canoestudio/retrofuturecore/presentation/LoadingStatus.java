package com.canoestudio.retrofuturecore.presentation;

public enum LoadingStatus {
    EMPTY(0x545454),
    STRUCTURE_STARTS(0x999999),
    STRUCTURE_REFERENCES(0x5F6191),
    BIOMES(0x80B252),
    NOISE(0xD1D1D1),
    SURFACE(0x726809),
    CARVERS(0x6D665C),
    LIQUID_CARVERS(0x303572),
    FEATURES(0x21C600),
    LIGHT(0xCCCCCC),
    SPAWN(0xF26060),
    HEIGHTMAPS(0xEEEEEE),
    FULL(0xFFFFFF);

    public static final int UNTRACKED_COLOR = 0x000000;

    private final int color;

    LoadingStatus(int color) {
        this.color = color;
    }

    public int color() {
        return this.color;
    }

    public static int argb(LoadingStatus status) {
        return 0xFF000000 | (status == null ? UNTRACKED_COLOR : status.color);
    }
}
