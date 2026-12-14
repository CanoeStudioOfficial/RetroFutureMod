package com.canoestudio.retrofuturevillageandpillage.client;

import net.minecraft.client.resources.I18n;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;

@SideOnly(Side.CLIENT)
public final class Translate {

    private Translate() {
    }

    public static String of(String key, String fallback) {
        String translated = I18n.format(key);
        return key.equals(translated) ? fallback : translated;
    }

    public static String of(String key, String fallbackFormat, Object... args) {
        String translated = I18n.format(key, args);
        if (!translated.contains(key)) {
            return translated;
        }
        return String.format(fallbackFormat, args);
    }

    public static String villagerName(String name) {
        final String prefix = "entity.Villager.";
        if (name == null || !name.startsWith(prefix)) {
            return name;
        }

        String career = name.substring(prefix.length());
        if (career.isEmpty()) {
            return name;
        }

        return Character.toUpperCase(career.charAt(0)) + career.substring(1);
    }

    public static String levelName(int level) {
        return of("gui.retrofuturevillageandpillage.level." + level, defaultLevelName(level));
    }

    private static String defaultLevelName(int level) {
        switch (level) {
            case 1:
                return "Novice";
            case 2:
                return "Apprentice";
            case 3:
                return "Journeyman";
            case 4:
                return "Expert";
            case 5:
                return "Master";
            default:
                return "Novice";
        }
    }
}
