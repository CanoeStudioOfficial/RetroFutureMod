package com.canoestudio.retrofuturelushcave.goat;

import com.canoestudio.retrofuturecore.goat.Goats;
import com.canoestudio.retrofuturelushcave.ModConfig;

public final class GoatContent {

    public static final String BOAT_ADVANCEMENT = Goats.BOAT_ADVANCEMENT;

    static final Goats.Settings SETTINGS = new Goats.Settings() {
        @Override
        public boolean enabled() {
            return ModConfig.goats.enabled;
        }

        @Override
        public int spawnWeight() {
            return ModConfig.goats.spawnWeight;
        }

        @Override
        public String[] spawnBiomes() {
            return ModConfig.goats.spawnBiomes;
        }

        @Override
        public boolean ramming() {
            return ModConfig.goats.ramming;
        }
    };

    private GoatContent() {
    }

    public static void preInit() {
        Goats.request(com.canoestudio.retrofuturelushcave.RetroFutureLushCave.MOD_ID, SETTINGS);
    }

    public static boolean enabled() {
        return ModConfig.goats.enabled;
    }

    public static boolean on() {
        return Goats.registered();
    }
}
