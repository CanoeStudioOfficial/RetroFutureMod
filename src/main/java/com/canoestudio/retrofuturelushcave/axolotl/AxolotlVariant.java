package com.canoestudio.retrofuturelushcave.axolotl;

import java.util.Random;

public enum AxolotlVariant {
    LUCY(0, "lucy", true),
    WILD(1, "wild", true),
    GOLD(2, "gold", true),
    CYAN(3, "cyan", true),
    BLUE(4, "blue", false);

    private static final AxolotlVariant[] BY_ID = values();
    private static final AxolotlVariant[] COMMON = {LUCY, WILD, GOLD, CYAN};

    public final int id;
    public final String name;
    public final boolean common;

    AxolotlVariant(int id, String name, boolean common) {
        this.id = id;
        this.name = name;
        this.common = common;
    }

    public static AxolotlVariant byId(int id) {
        return id >= 0 && id < BY_ID.length ? BY_ID[id] : LUCY;
    }

    public static boolean valid(int id) {
        return id >= 0 && id < BY_ID.length;
    }

    public static AxolotlVariant randomCommon(Random random) {
        return COMMON[random.nextInt(COMMON.length)];
    }
}
