package com.canoestudio.retrofuturetrailsandtales.smithing;

import com.canoestudio.retrofuturecore.smithing.ArmorTrims;
import com.canoestudio.retrofuturetrailsandtales.ModConfig;
import com.canoestudio.retrofuturetrailsandtales.RetroFutureTrailsAndTales;

/**
 * Bonus content beyond 1.20: trims on other mods' armor (RetroFutureCore's renderer), from this mod's Modded Armor Trims
 * setting. RetroFutureCore asks the setting each time armor is drawn.
 */
public final class ModdedArmorTrims {

    private ModdedArmorTrims() {
    }

    /** Hands the setting to RetroFutureCore; an older Core without it keeps 1.20's behavior. */
    public static void register() {
        try {
            Hook.register();
        } catch (LinkageError e) {
            RetroFutureTrailsAndTales.LOGGER.info("Modded Armor Trims needs RetroFutureCore 1.5.0 or newer; off.");
        }
    }

    private static final class Hook {
        static void register() {
            ArmorTrims.moddedArmorSetting(() -> {
                switch (ModConfig.smithing.moddedArmorTrims) {
                    case ALL:
                        return ArmorTrims.ModdedArmor.ALL;
                    case OFF:
                        return ArmorTrims.ModdedArmor.OFF;
                    default:
                        return ArmorTrims.ModdedArmor.CHECKED;
                }
            });
        }
    }
}
