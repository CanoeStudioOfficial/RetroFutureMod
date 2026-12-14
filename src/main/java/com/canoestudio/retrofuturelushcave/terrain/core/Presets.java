package com.canoestudio.retrofuturelushcave.terrain.core;

public final class Presets {
    private Presets() {
    }

    public static final int NORMAL = 0;
    public static final int LARGE_BIOMES = 1;
    public static final int AMPLIFIED = 2;
    public static final int COUNT = 3;

    private static final String[] NAMES = {"normal", "large_biomes", "amplified"};

    public static String name(int preset) {
        return preset >= 0 && preset < COUNT ? NAMES[preset] : NAMES[NORMAL];
    }

    public static int byName(String name) {
        if (name == null) {
            return -1;
        }
        String n = name.trim().toLowerCase(java.util.Locale.ROOT).replace("-", "").replace("_", "").replace(" ", "");
        if (n.startsWith("minecraft:")) {
            n = n.substring("minecraft:".length());
        }
        switch (n) {
            case "normal":
            case "default":
            case "overworld":
                return NORMAL;
            case "large":
            case "largebiomes":
                return LARGE_BIOMES;
            case "amplified":
                return AMPLIFIED;
            default:
                return -1;
        }
    }
}
