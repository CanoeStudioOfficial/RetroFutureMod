package com.canoestudio.retrofuturecore.config;

import com.canoestudio.retrofuturecore.RetroFutureCore;
import com.canoestudio.retrofuturecore.CoreConfig;

import net.minecraftforge.common.config.Configuration;
import net.minecraftforge.common.config.Property;
import net.minecraftforge.fml.common.Loader;

import java.io.File;

public final class ConfigImport {

    private static final Moved[] MOVED = {
            // @Config puts every category under "general".
            new Moved("retrofuturevillageandpillage", "general.textures", "modernTextures") {
                @Override
                void apply(Property property) {
                    CoreConfig.textures.modernTextures = property.getBoolean(CoreConfig.textures.modernTextures);
                }
            },
    };

    private ConfigImport() {
    }

    public static void importOnce() {
        File dir = Loader.instance().getConfigDir();
        if (dir == null || new File(dir, RetroFutureCore.MOD_ID + ".cfg").exists()) {
            return;
        }
        for (Moved moved : MOVED) {
            File old = new File(dir, moved.file + ".cfg");
            if (!old.isFile()) {
                continue;
            }
            try {
                // Read only: never saved, so the old file is untouched.
                Configuration config = new Configuration(old);
                if (config.hasCategory(moved.category) && config.getCategory(moved.category).containsKey(moved.key)) {
                    moved.apply(config.getCategory(moved.category).get(moved.key));
                    RetroFutureCore.LOGGER.info("Took {}.{} from {}.cfg; it is set in {}.cfg from now on.",
                            moved.category, moved.key, moved.file, RetroFutureCore.MOD_ID);
                }
            } catch (RuntimeException e) {
                RetroFutureCore.LOGGER.warn("Couldn't read {}.{} from {}.cfg; using the default.", moved.category, moved.key,
                        moved.file, e);
            }
        }
    }

    private abstract static class Moved {
        final String file;
        final String category;
        final String key;

        Moved(String file, String category, String key) {
            this.file = file;
            this.category = category;
            this.key = key;
        }

        abstract void apply(Property property);
    }
}
