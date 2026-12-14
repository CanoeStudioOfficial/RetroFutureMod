package com.canoestudio.retrofuturevillageandpillage.bamboo;

import java.util.Random;

public enum PandaGene {
    NORMAL(0, "normal", false),
    LAZY(1, "lazy", false),
    WORRIED(2, "worried", false),
    PLAYFUL(3, "playful", false),
    BROWN(4, "brown", true),
    WEAK(5, "weak", true),
    AGGRESSIVE(6, "aggressive", false);

    private static final PandaGene[] BY_ID = values();

    private final int id;
    private final String name;
    private final boolean recessive;

    PandaGene(int id, String name, boolean recessive) {
        this.id = id;
        this.name = name;
        this.recessive = recessive;
    }

    public int getId() {
        return id;
    }

    public String getName() {
        return name;
    }

    public boolean isRecessive() {
        return recessive;
    }

    public static PandaGene personality(PandaGene main, PandaGene hidden) {
        if (main.isRecessive()) {
            return main == hidden ? main : NORMAL;
        }
        return main;
    }

    public static PandaGene byId(int id) {
        return id < 0 || id >= BY_ID.length ? NORMAL : BY_ID[id];
    }

    public static PandaGene byName(String name) {
        for (PandaGene gene : BY_ID) {
            if (gene.name.equals(name)) {
                return gene;
            }
        }
        return NORMAL;
    }

    public static PandaGene random(Random rand) {
        int i = rand.nextInt(16);
        if (i == 0) {
            return LAZY;
        } else if (i == 1) {
            return WORRIED;
        } else if (i == 2) {
            return PLAYFUL;
        } else if (i == 4) {
            return AGGRESSIVE;
        } else if (i < 9) {
            return WEAK;
        } else if (i < 11) {
            return BROWN;
        }
        return NORMAL;
    }
}
