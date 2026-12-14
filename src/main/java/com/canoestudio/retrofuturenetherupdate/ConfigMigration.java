package com.canoestudio.retrofuturenetherupdate;

import net.minecraftforge.common.config.ConfigCategory;
import net.minecraftforge.common.config.Configuration;
import net.minecraftforge.common.config.Property;
import net.minecraftforge.fml.common.Loader;

import java.io.File;

final class ConfigMigration {

    private ConfigMigration() {
    }

    static void run() {
        File file = new File(Loader.instance().getConfigDir(), RetroFutureNetherUpdate.MOD_ID + ".cfg");
        if (!file.isFile()) {
            return;
        }
        try {
            Configuration cfg = new Configuration(file);
            String category = "general.biomes";
            if (!cfg.hasCategory(category)) {
                return;
            }
            ConfigCategory biomes = cfg.getCategory(category);
            if (!biomes.containsKey("overrideOtherMods")) {
                return;
            }
            boolean override = biomes.get("overrideOtherMods").getBoolean(false);
            biomes.remove("overrideOtherMods");
            if (override) {
                Property mode = biomes.get("otherMods");
                if (mode == null) {
                    mode = new Property("otherMods", "OURS", Property.Type.STRING);
                    biomes.put("otherMods", mode);
                } else {
                    mode.set("OURS");
                }
                RetroFutureNetherUpdate.LOGGER.info("Settings: biomes.overrideOtherMods=true is now biomes.otherMods=OURS.");
            }
            cfg.save();
        } catch (RuntimeException e) {
            RetroFutureNetherUpdate.LOGGER.warn("Settings: could not move biomes.overrideOtherMods to biomes.otherMods", e);
        }
    }
}
