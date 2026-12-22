package com.canoestudio.retrofuturenetherupdate;

import net.minecraftforge.common.config.ConfigCategory;
import net.minecraftforge.common.config.Configuration;
import net.minecraftforge.common.config.Property;
import net.minecraftforge.fml.common.Loader;

import java.io.File;

/**
 * Settings renamed between releases, rewritten in {@code config/retrofuturenetherupdate.cfg} from the mod constructor:
 * before Forge's first {@code ConfigManager.sync} reads the file into {@link ModConfig} (fields set later are read
 * over again from the file).
 *
 * <ul>
 *   <li>1.2.1: {@code biomes.overrideOtherMods} (true: the 1.16 nether replaces another mod's) became
 *       {@code biomes.otherMods}. True becomes {@code OURS}; false was the old default and leaves {@code otherMods}
 *       alone. The old key is removed either way.</li>
 * </ul>
 */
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
