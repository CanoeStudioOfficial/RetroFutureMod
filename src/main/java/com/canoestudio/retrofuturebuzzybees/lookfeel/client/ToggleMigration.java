package com.canoestudio.retrofuturebuzzybees.lookfeel.client;

import com.canoestudio.retrofuturecore.presentation.option.CycleOption;
import com.canoestudio.retrofuturecore.presentation.option.OptionStore;
import com.canoestudio.retrofuturecore.presentation.versions.Look115;
import com.canoestudio.retrofuturebuzzybees.RetroFutureBuzzyBees;
import net.minecraftforge.fml.common.Loader;

import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.List;

public final class ToggleMigration {

    private ToggleMigration() {
    }

    public static void migrate() {
        File file = new File(Loader.instance().getConfigDir(), RetroFutureBuzzyBees.MOD_ID + ".cfg");
        if (!file.isFile()) {
            return;
        }
        try {
            List<String> lines = Files.readAllLines(file.toPath(), StandardCharsets.UTF_8);
            migrate(lines, "toggleSneak", Look115.TOGGLE_SNEAK);
            migrate(lines, "toggleSprint", Look115.TOGGLE_SPRINT);
        } catch (IOException | RuntimeException e) {
            RetroFutureBuzzyBees.LOGGER.warn("Could not read the old Toggle Sneak and Toggle Sprint settings from {}", file, e);
        }
    }

    static boolean migrate(List<String> configLines, String key, CycleOption option) {
        if (OptionStore.get(option.id()) != null || !wasOn(configLines, key)) {
            return false;
        }
        option.set("toggle");
        RetroFutureBuzzyBees.LOGGER.info("{}: Toggle, from this mod's old config ({})", option.id(), key);
        return true;
    }

    public static boolean wasOn(List<String> configLines, String key) {
        for (String line : configLines) {
            if (line.trim().equalsIgnoreCase("B:" + key + "=true")) {
                return true;
            }
        }
        return false;
    }
}
