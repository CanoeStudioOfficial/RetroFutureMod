package com.canoestudio.retrofuturecore.config;

import com.canoestudio.retrofuturecore.RetroFutureCore;
import com.canoestudio.retrofuturecore.CoreConfig;
import com.canoestudio.retrofuturecore.worldgen.BiomeWeights;

import net.minecraftforge.common.config.ConfigCategory;
import net.minecraftforge.common.config.Configuration;
import net.minecraftforge.common.config.Property;
import net.minecraftforge.fml.common.Loader;
import net.minecraftforge.fml.common.ModContainer;
import net.minecraftforge.fml.common.versioning.ComparableVersion;

import javax.annotation.Nullable;
import java.io.File;
import java.util.ArrayList;
import java.util.List;

public final class BiomeWeightsImport {

    static final String[][] OWNERS = {
            {"retrofuturelushcave", "1.3.0"},
            {"retrofuturethewildupdate", "1.3.0"},
            {"retrofuturetrailsandtales", "1.1.0"},
            {"retrofuturetrickytrials", "1.2.0"},
            {"retrofuturegamedrops", "1.2.0"},
            {"retrofuturenetherupdate", "1.3.0"},
    };

    static final java.util.Set<String> NAMESPACE_SKIPPED = java.util.Collections.singleton("retrofuturenetherupdate");

    static final String CATEGORY = "general.biomes";
    static final String KEY = "weights";

    private BiomeWeightsImport() {
    }

    public static void run() {
        File dir = Loader.instance().getConfigDir();
        if (dir == null) {
            return;
        }
        List<String> ready = new ArrayList<String>();
        for (String[] owner : OWNERS) {
            ModContainer mc = Loader.instance().getIndexedModList().get(owner[0]);
            if (mc != null && readsCore(mc.getVersion(), owner[1])) {
                ready.add(owner[0]);
            }
        }
        run(dir, ready);
    }

    public static boolean readsCore(@Nullable String version, String since) {
        if (version == null || version.isEmpty()) {
            return false;
        }
        return new ComparableVersion(version).compareTo(new ComparableVersion(since)) >= 0;
    }

    public static List<String> run(File dir, List<String> modids) {
        List<String> moved = new ArrayList<String>();
        List<File> sources = new ArrayList<File>();
        String[] merged = null;
        for (String modid : modids) {
            File file = new File(dir, modid + ".cfg");
            String[] old = oldList(file);
            if (old == null) {
                continue;
            }
            if (merged == null) {
                merged = coreList(new File(dir, RetroFutureCore.MOD_ID + ".cfg"));
            }
            merged = merge(merged, modid, old);
            moved.add(modid);
            sources.add(file);
            RetroFutureCore.LOGGER.info("Biome weights: took {}'s biomes.weights ({}) into {}.cfg; set them there, or on the"
                    + " settings screen's Biome Weights page, from now on.", modid, String.join(", ", old), RetroFutureCore.MOD_ID);
        }
        if (merged == null) {
            return moved;
        }
        try {
            Configuration core = new Configuration(new File(dir, RetroFutureCore.MOD_ID + ".cfg"));
            Property p = core.get(CATEGORY, KEY, CoreConfig.biomes.weights);
            p.set(merged);
            core.save();
        } catch (RuntimeException e) {
            // Nothing is removed from the backports' files, so the next start tries again.
            RetroFutureCore.LOGGER.warn("Biome weights: couldn't write {}.cfg; the backports' lists stay where they are.", RetroFutureCore.MOD_ID, e);
            return new ArrayList<String>();
        }
        for (File file : sources) {
            removeOld(file);
        }
        return moved;
    }

    @Nullable
    static String[] oldList(File file) {
        if (!file.isFile()) {
            return null;
        }
        try {
            // Read only here: Configuration's constructor never writes a file that exists.
            Configuration config = new Configuration(file);
            if (!config.hasCategory(CATEGORY) || !config.getCategory(CATEGORY).containsKey(KEY)) {
                return null;
            }
            return config.getCategory(CATEGORY).get(KEY).getStringList();
        } catch (RuntimeException e) {
            RetroFutureCore.LOGGER.warn("Biome weights: couldn't read {}", file.getName(), e);
            return null;
        }
    }

    private static String[] coreList(File file) {
        if (file.isFile()) {
            try {
                Configuration config = new Configuration(file);
                if (config.hasCategory(CATEGORY) && config.getCategory(CATEGORY).containsKey(KEY)) {
                    return config.getCategory(CATEGORY).get(KEY).getStringList();
                }
            } catch (RuntimeException e) {
                RetroFutureCore.LOGGER.warn("Biome weights: couldn't read {}", file.getName(), e);
            }
        }
        return CoreConfig.biomes.weights.clone();
    }

    public static String[] merge(String[] lines, String modid, String[] old) {
        String[] out = lines;
        boolean skipNamespaced = NAMESPACE_SKIPPED.contains(modid);
        for (String line : old) {
            if (line == null) {
                continue;
            }
            int eq = line.indexOf('=');
            if (eq < 0) {
                // The old list skipped it too.
                continue;
            }
            String name = line.substring(0, eq).trim();
            int colon = name.indexOf(':');
            if (colon >= 0) {
                if (skipNamespaced) {
                    RetroFutureCore.LOGGER.info("Biome weights: {}'s line '{}' did nothing there (a namespace), so it is not carried over.",
                            modid, line);
                    continue;
                }
                name = name.substring(colon + 1).trim();
            }
            if (name.isEmpty()) {
                continue;
            }
            out = BiomeWeights.with(out, modid, name, line.substring(eq + 1).trim());
        }
        return out;
    }

    private static void removeOld(File file) {
        try {
            Configuration config = new Configuration(file);
            if (!config.hasCategory(CATEGORY)) {
                return;
            }
            ConfigCategory cat = config.getCategory(CATEGORY);
            cat.remove(KEY);
            if (cat.isEmpty() && cat.getChildren().isEmpty()) {
                config.removeCategory(cat);
            }
            config.save();
        } catch (RuntimeException e) {
            RetroFutureCore.LOGGER.warn("Biome weights: couldn't remove biomes.weights from {}", file.getName(), e);
        }
    }
}
