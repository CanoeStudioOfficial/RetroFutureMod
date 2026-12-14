package com.canoestudio.retrofuturelushcave.terrain.core;

public final class Editions {
    private Editions() {
    }

    public static final int NONE = 0;
    public static final int WILD = 1;
    public static final int CHERRY = 2;
    public static final int PALE = 4;
    public static final int SPRING = 8;
    public static final int GAME_DROPS = 16;
    public static final int DEEP_FREEZE = 32;
    public static final int ALL = WILD | CHERRY | PALE | SPRING | GAME_DROPS | DEEP_FREEZE;

    public static boolean newerAquifers(int editions) {
        return editions != NONE;
    }

    public static boolean from120(int editions) {
        return (editions & (CHERRY | PALE | GAME_DROPS)) != 0;
    }

    public static boolean from1214(int editions) {
        return (editions & (PALE | GAME_DROPS)) != 0;
    }

    public static boolean from264(int editions) {
        return (editions & DEEP_FREEZE) != 0;
    }

    public static String name(int editions) {
        if ((editions & DEEP_FREEZE) != 0) {
            // "26.4" with every edition, else the others' name and "-26.4" (always with GAME_DROPS).
            return editions == ALL ? "26.4" : name(editions & ~(GAME_DROPS | DEEP_FREEZE)) + "-26.4";
        }
        if ((editions & GAME_DROPS) != 0) {
            // "26.3" with every edition, else the others' name and "-26.3".
            return editions == (ALL & ~DEEP_FREEZE) ? "26.3" : name(editions & ~GAME_DROPS) + "-26.3";
        }
        if ((editions & PALE) != 0) {
            String v = (editions & SPRING) != 0 ? "1.21.11" : "1.21.4";
            if ((editions & (WILD | CHERRY)) == (WILD | CHERRY)) {
                return v;
            }
            return v + ((editions & WILD) != 0 ? "-wild" : "") + ((editions & CHERRY) != 0 ? "-cherry" : "") + "-pale";
        }
        switch (editions) {
            case WILD:
                return "1.19";
            case WILD | CHERRY:
                return "1.20";
            case CHERRY:
                return "1.20-cherry";
            default:
                return "1.18";
        }
    }

    public static int byName(String name) {
        if ("26.4".equals(name)) {
            return ALL;
        }
        if (name.endsWith("-26.4")) {
            int e = byName(name.substring(0, name.length() - "-26.4".length()));
            return e < 0 || (e & GAME_DROPS) != 0 ? -1 : e | GAME_DROPS | DEEP_FREEZE;
        }
        if ("26.3".equals(name)) {
            return ALL & ~DEEP_FREEZE;
        }
        if (name.endsWith("-26.3")) {
            int e = byName(name.substring(0, name.length() - "-26.3".length()));
            return e < 0 || (e & GAME_DROPS) != 0 ? -1 : e | GAME_DROPS;
        }
        if (name.startsWith("1.21.11")) {
            int e = byName("1.21.4" + name.substring("1.21.11".length()));
            return e < 0 ? -1 : e | SPRING;
        }
        switch (name) {
            case "1.18":
                return NONE;
            case "1.19":
                return WILD;
            case "1.20":
                return WILD | CHERRY;
            case "1.20-cherry":
                return CHERRY;
            case "1.21.4":
                return WILD | CHERRY | PALE;
            case "1.21.4-wild-pale":
                return WILD | PALE;
            case "1.21.4-cherry-pale":
                return CHERRY | PALE;
            case "1.21.4-pale":
                return PALE;
            default:
                return -1;
        }
    }
}
