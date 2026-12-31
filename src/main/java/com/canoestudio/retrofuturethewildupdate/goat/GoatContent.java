package com.canoestudio.retrofuturethewildupdate.goat;

import com.canoestudio.retrofuturecore.goat.Goats;
import com.canoestudio.retrofuturethewildupdate.ModConfig;
import com.canoestudio.retrofuturethewildupdate.RetroFutureWildUpdate;
import com.canoestudio.retrofuturethewildupdate.common.Owners;

/**
 * Stream Gt: goats, for goat horns.
 *
 * <p>Caves &amp; Cliffs owns goats (family rule 1). Until RetroFutureCore 1.6.0 this mod carried a copy of its goat for
 * games without it ({@code retrofuturethewildupdate:goat}); the goat is Core's now ({@code retrofuturecore:goat}, Core's
 * {@code goat.Goats}), so this only asks Core for it with this mod's settings. With Caves &amp; Cliffs installed its
 * settings win, as they did when the copy stood aside. A world's {@code retrofuturethewildupdate:goat} and its sound events
 * become Core's as it loads, with every saved tag.
 *
 * <p>What 1.19 added to the goat stays this mod's: a ram into a {@code #snaps_goat_horn} block breaks off a horn
 * ({@code items.GoatHorns}, handed to Core as its horn snapping rule).
 */
public final class GoatContent {

    /** Granted by Core's goat: a player and a goat in the same boat (1.17's, loaded only without Caves &amp; Cliffs). */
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

    /** From pre-init: asks Core for the goat (with Caves &amp; Cliffs installed, its settings are used instead). */
    public static void preInit() {
        Goats.request(RetroFutureWildUpdate.MOD_ID, SETTINGS);
    }

    /**
     * @return true when this mod's goat settings are the ones in use: goats switched on and Caves &amp; Cliffs, the
     * owner, not installed
     */
    public static boolean enabled() {
        return ModConfig.goats.enabled && !Owners.present(Owners.CAVES_AND_CLIFFS);
    }

    /** @return true once Core's goat is registered in this game */
    public static boolean on() {
        return Goats.registered();
    }
}
