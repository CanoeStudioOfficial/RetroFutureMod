package com.canoestudio.retrofuturetrailsandtales.smithing;

import com.canoestudio.retrofuturecore.smithing.ArmorTrims;
import com.canoestudio.retrofuturetrailsandtales.ModConfig;
import com.canoestudio.retrofuturetrailsandtales.RetroFutureTrailsAndTales;

/**
 * Bonus content beyond 1.20: trims on other mods' armor (Backport Core's renderer), from this mod's Modded Armor Trims
 * setting. Backport Core asks the setting each time armor is drawn.
 */
public final class ModdedArmorTrims {

    private ModdedArmorTrims() {
    }

    /** Hands the setting to Backport Core; an older Core without it keeps 1.20's behavior. */
    public static void register() {
        try {
            Hook.register();
        } catch (LinkageError e) {
            RetroFutureTrailsAndTales.LOGGER.info("Modded Armor Trims needs Backport Core 1.5.0 or newer; off.");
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
