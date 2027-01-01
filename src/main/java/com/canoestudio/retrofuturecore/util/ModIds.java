package com.canoestudio.retrofuturecore.util;

/** The mod ids that several classes ask for: the backports of this family, and the mods Core works together with in more than one place. */
public final class ModIds {

    public static final String UPDATE_AQUATIC = "update_aquatic";
    /** The first backport of the family, from before the others' naming. */
    public static final String VILLAGE_AND_PILLAGE = "village_and_pillage";
    public static final String BUZZY_BEES = "buzzy_bees";
    public static final String NETHER_UPDATE = "nether_update";
    public static final String CAVES_AND_CLIFFS = "lush_caves";
    public static final String WILD_UPDATE = "wild_update";
    public static final String TRAILS_AND_TALES = "trails_and_tales";
    public static final String TRICKY_TRIALS = "tricky_trials";
    public static final String GAME_DROPS = "game_drops";

    public static final String FLUIDLOGGED_API = "fluidlogged_api";
    public static final String FUTURE_MC = "futuremc";
    public static final String ICE_AND_FIRE = "iceandfire";
    public static final String QUARK = "quark";

    private ModIds() {
    }

    /** @return true when this module is part of RetroFuture (all modules ship in one mod now), else Forge's check */
    public static boolean loaded(String modid) {
        if (modid == null) {
            return false;
        }
        return "retrofuturecore".equals(modid)
                || UPDATE_AQUATIC.equals(modid) || VILLAGE_AND_PILLAGE.equals(modid)
                || BUZZY_BEES.equals(modid) || NETHER_UPDATE.equals(modid)
                || CAVES_AND_CLIFFS.equals(modid) || WILD_UPDATE.equals(modid)
                || TRAILS_AND_TALES.equals(modid) || TRICKY_TRIALS.equals(modid)
                || GAME_DROPS.equals(modid)
                || net.minecraftforge.fml.common.Loader.isModLoaded(modid);
    }
}
