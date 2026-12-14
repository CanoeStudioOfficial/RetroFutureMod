package com.canoestudio.retrofuturelushcave.deepslate;

import com.canoestudio.retrofuturelushcave.RetroFutureLushCave;
import com.canoestudio.retrofuturelushcave.ModConfig;

import net.minecraftforge.fml.common.Loader;

import javax.annotation.Nullable;
import java.util.LinkedHashSet;
import java.util.Set;

public final class RawOreNames {

    @Nullable
    private static Set<String> names;
    @Nullable
    private static Boolean allowed;
    @Nullable
    private static String why;

    private RawOreNames() {
    }

    private static synchronized void read() {
        if (allowed != null) {
            return;
        }
        Set<String> n = new LinkedHashSet<String>();
        boolean all = true;
        String reason = null;
        for (String e : ModConfig.deepslate.rawOreOreNames) {
            String t = e == null ? "" : e.trim();
            if (t.isEmpty()) {
                continue;
            }
            if ("*".equals(t)) {
                all = false;
                reason = "*";
            } else if (t.startsWith("ore") && t.length() > 3 && Character.isUpperCase(t.charAt(3))) {
                n.add(t);
            } else if (Loader.isModLoaded(t)) {
                all = false;
                reason = reason == null ? t : reason + ", " + t;
            }
        }
        names = n;
        allowed = all;
        why = reason;
        if (!all) {
            RetroFutureLushCave.LOGGER.info("Raw ores: no ore* names for raw ores (deepslate.rawOreOreNames: {}).", reason);
        }
    }

    public static boolean allowed() {
        read();
        return allowed;
    }

    public static boolean allowed(String oreName) {
        read();
        return allowed && !names.contains(oreName);
    }

    @Nullable
    public static String why() {
        read();
        return why;
    }
}
