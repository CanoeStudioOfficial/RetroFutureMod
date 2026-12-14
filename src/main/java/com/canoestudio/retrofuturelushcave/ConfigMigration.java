package com.canoestudio.retrofuturelushcave;

import net.minecraftforge.common.config.ConfigCategory;
import net.minecraftforge.common.config.Configuration;
import net.minecraftforge.common.config.Property;
import net.minecraftforge.fml.common.Loader;

import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

public final class ConfigMigration {

    static final String BOP_WORLD_TYPE = "1.3.0 height.otherWorldTypes BIOMESOP";

    private ConfigMigration() {
    }

    static void run() {
        File dir = Loader.instance().getConfigDir();
        run(new File(dir, RetroFutureLushCave.MOD_ID + ".cfg"),
                new File(dir, RetroFutureLushCave.MOD_ID + "-migrations.txt"));
    }

    public static List<String> run(File config, File done) {
        List<String> changed = new ArrayList<>();
        Set<String> ran = readDone(done);
        if (ran.contains(BOP_WORLD_TYPE)) {
            return changed;
        }
        if (config.isFile()) {
            try {
                if (addBopWorldType(config)) {
                    changed.add(BOP_WORLD_TYPE);
                }
            } catch (RuntimeException e) {
                RetroFutureLushCave.LOGGER.warn("Settings: could not add BIOMESOP to height.otherWorldTypes", e);
                return changed;
            }
        }
        // A new game folder gets the new default from Forge; marking it here keeps a later removal.
        ran.add(BOP_WORLD_TYPE);
        writeDone(done, ran);
        return changed;
    }

    private static boolean addBopWorldType(File file) {
        Configuration cfg = new Configuration(file);
        String category = "general.height";
        if (!cfg.hasCategory(category)) {
            return false;
        }
        ConfigCategory height = cfg.getCategory(category);
        Property types = height.get("otherWorldTypes");
        if (types == null || !types.isList()) {
            return false;
        }
        Set<String> names = new LinkedHashSet<>();
        for (String name : types.getStringList()) {
            if (name != null && !name.trim().isEmpty()) {
                names.add(name.trim().toUpperCase(Locale.ROOT));
            }
        }
        if (!names.equals(new LinkedHashSet<>(Arrays.asList("RTG", "OTG")))) {
            return false;
        }
        List<String> values = new ArrayList<>(Arrays.asList(types.getStringList()));
        values.add("BIOMESOP");
        types.set(values.toArray(new String[0]));
        cfg.save();
        RetroFutureLushCave.LOGGER.info("Settings: height.otherWorldTypes now lists BIOMESOP (Biomes O' Plenty's world "
                + "type), the 1.3.0 default. Take it out to keep new Biomes O' Plenty worlds at y 0 to 255.");
        return true;
    }

    private static Set<String> readDone(File done) {
        Set<String> ran = new LinkedHashSet<>();
        if (done.isFile()) {
            try {
                for (String line : Files.readAllLines(done.toPath(), StandardCharsets.UTF_8)) {
                    if (!line.trim().isEmpty() && !line.startsWith("#")) {
                        ran.add(line.trim());
                    }
                }
            } catch (IOException e) {
                RetroFutureLushCave.LOGGER.warn("Settings: could not read {}", done, e);
            }
        }
        return ran;
    }

    private static void writeDone(File done, Set<String> ran) {
        List<String> lines = new ArrayList<>();
        lines.add("# Caves & Cliffs Backport: changed defaults already carried into " + RetroFutureLushCave.MOD_ID
                + ".cfg. Each runs once.");
        lines.addAll(ran);
        try {
            File parent = done.getParentFile();
            if (parent != null && !parent.isDirectory() && !parent.mkdirs()) {
                throw new IOException("could not make " + parent);
            }
            Files.write(done.toPath(), lines, StandardCharsets.UTF_8);
        } catch (IOException e) {
            RetroFutureLushCave.LOGGER.warn("Settings: could not write {}", done, e);
        }
    }
}
