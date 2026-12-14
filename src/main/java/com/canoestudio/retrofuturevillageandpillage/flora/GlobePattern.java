package com.canoestudio.retrofuturevillageandpillage.flora;

import com.canoestudio.retrofuturevillageandpillage.ModConfig;
import com.canoestudio.retrofuturevillageandpillage.RetroFutureVillageAndPillage;

import net.minecraft.tileentity.BannerPattern;
import net.minecraftforge.common.util.EnumHelper;

import javax.annotation.Nullable;

public final class GlobePattern {

    private static final String HASH = "glb";

    private static boolean resolved;

    @Nullable
    private static BannerPattern globe;

    private GlobePattern() {
    }

    @Nullable
    public static synchronized BannerPattern globe() {
        if (resolved) {
            return globe;
        }
        resolved = true;

        globe = existing();
        if (globe == null && ModConfig.flora.enabled) {
            try {
                globe = EnumHelper.addEnum(BannerPattern.class, "GLOBE",
                        new Class<?>[]{String.class, String.class}, "globe", HASH);
            } catch (RuntimeException e) {
                RetroFutureVillageAndPillage.LOGGER.error("Could not add the Globe banner pattern; it will be missing.", e);
                globe = null;
            }
        }
        return globe;
    }

    @Nullable
    private static BannerPattern existing() {
        for (BannerPattern pattern : BannerPattern.values()) {
            if ("GLOBE".equals(pattern.name()) || HASH.equals(pattern.getHashname())) {
                return pattern;
            }
        }
        return null;
    }
}
