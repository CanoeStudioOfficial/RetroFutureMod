package com.canoestudio.retrofuturetrailsandtales.smithing;

import com.canoestudio.retrofuturecore.smithing.ArmorTrims;
import com.canoestudio.retrofuturetrailsandtales.ModConfig;
import com.canoestudio.retrofuturetrailsandtales.RetroFutureTrailsAndTales;

public final class ModdedArmorTrims {

    private ModdedArmorTrims() {
    }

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
