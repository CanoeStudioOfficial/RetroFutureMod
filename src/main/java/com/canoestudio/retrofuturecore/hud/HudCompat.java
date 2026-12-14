package com.canoestudio.retrofuturecore.hud;

import com.canoestudio.retrofuturecore.RetroFutureCore;
import com.canoestudio.retrofuturecore.CoreConfig;

import net.minecraftforge.fml.common.Loader;
import net.minecraftforge.fml.common.ModContainer;

import javax.annotation.Nullable;
import java.io.File;
import java.util.EnumSet;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Set;

public final class HudCompat {

    public enum Bar {
        AIR("air bubbles"),
        HEALTH("hearts"),
        EXPERIENCE("experience bar"),
        JUMP_BAR("jump bar");

        private final String name;

        Bar(String name) {
            this.name = name;
        }
    }

    private static final Map<String, Set<Bar>> MODS = new LinkedHashMap<>();

    static {
        MODS.put("classicbar", EnumSet.of(Bar.AIR, Bar.HEALTH));
        MODS.put("betterux", EnumSet.of(Bar.AIR, Bar.HEALTH, Bar.EXPERIENCE, Bar.JUMP_BAR));
        MODS.put("rpghud", EnumSet.of(Bar.AIR, Bar.HEALTH, Bar.EXPERIENCE, Bar.JUMP_BAR));
        MODS.put("mantle", EnumSet.of(Bar.HEALTH));
    }

    private HudCompat() {
    }

    @Nullable
    public static String owner(Bar bar) {
        if (!CoreConfig.lookAndFeel.hudModsStepAside) {
            return null;
        }
        if (installed == null) {
            Map<String, String> found = new LinkedHashMap<>();
            for (String id : MODS.keySet()) {
                if (Loader.isModLoaded(id)) {
                    found.put(id, name(id));
                }
            }
            installed = found;
        }
        for (Map.Entry<String, String> e : installed.entrySet()) {
            if (MODS.get(e.getKey()).contains(bar) && (!"rpghud".equals(e.getKey()) || rpgHudStyled())) {
                return e.getValue();
            }
        }
        return null;
    }

    @Nullable
    private static volatile Map<String, String> installed;

    private static long rpgHudChecked;
    private static long rpgHudModified = -1L;
    private static boolean rpgHudStyled;

    private static synchronized boolean rpgHudStyled() {
        long now = System.currentTimeMillis();
        if (now - rpgHudChecked < 1000L) {
            return rpgHudStyled;
        }
        rpgHudChecked = now;
        File settings = new File(Loader.instance().getConfigDir(), "RPG-HUD/settings.cfg");
        long modified = settings.lastModified();
        if (modified != rpgHudModified) {
            rpgHudModified = modified;
            // No file yet: RPG-Hud writes its default, vanilla.
            String type = "vanilla";
            try {
                for (String line : java.nio.file.Files.readAllLines(settings.toPath(), java.nio.charset.StandardCharsets.UTF_8)) {
                    if (line.trim().startsWith("H:hud_type=")) {
                        type = line.trim().substring("H:hud_type=".length()).trim();
                    }
                }
            } catch (java.io.IOException | RuntimeException e) {
                type = "vanilla";
            }
            rpgHudStyled = !"vanilla".equalsIgnoreCase(type);
        }
        return rpgHudStyled;
    }

    public static boolean stepsAside(Bar bar) {
        return owner(bar) != null;
    }

    public static boolean coreDrawsAir() {
        return com.canoestudio.retrofuturecore.presentation.Features.on(com.canoestudio.retrofuturecore.presentation.Feature.AIR_BUBBLE_POP)
                && !stepsAside(Bar.AIR);
    }

    public static void log() {
        for (Bar bar : Bar.values()) {
            String owner = owner(bar);
            if (owner != null) {
                RetroFutureCore.LOGGER.info("{} draws the {}, so the backports leave them alone (lookAndFeel.hudModsStepAside).",
                        owner, bar.name);
            }
        }
    }

    private static String name(String modId) {
        ModContainer mod = Loader.instance().getIndexedModList().get(modId);
        return mod == null ? modId : mod.getName();
    }
}
