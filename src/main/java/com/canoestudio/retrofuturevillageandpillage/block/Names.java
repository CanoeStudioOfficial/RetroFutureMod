package com.canoestudio.retrofuturevillageandpillage.block;

import net.minecraft.util.ResourceLocation;
import net.minecraft.util.text.translation.I18n;

public final class Names {

    private Names() {
    }

    public static String translateOr(String key, String fallback) {
        String translated = I18n.translateToLocal(key);
        return key.equals(translated) ? fallback : translated.trim();
    }

    public static String titleCase(ResourceLocation registryName) {
        return registryName == null ? "Workstation" : titleCase(registryName.getPath());
    }

    public static String titleCase(String path) {
        StringBuilder out = new StringBuilder();

        for (String word : path.split("_")) {
            if (word.isEmpty()) {
                continue;
            }
            if (out.length() > 0) {
                out.append(' ');
            }
            out.append(Character.toUpperCase(word.charAt(0))).append(word.substring(1));
        }

        return out.length() == 0 ? "Workstation" : out.toString();
    }
}
