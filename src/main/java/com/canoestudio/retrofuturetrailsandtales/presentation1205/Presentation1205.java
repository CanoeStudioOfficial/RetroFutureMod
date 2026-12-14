package com.canoestudio.retrofuturetrailsandtales.presentation1205;

import com.canoestudio.retrofuturecore.presentation.Presentation;
import com.canoestudio.retrofuturetrailsandtales.ModConfig;
import com.canoestudio.retrofuturetrailsandtales.RetroFutureTrailsAndTales;
import net.minecraft.util.ResourceLocation;

public final class Presentation1205 {

    public static final String VERSION = "1.20.5";
    public static final ResourceLocation VANILLA_TEXT = new ResourceLocation(RetroFutureTrailsAndTales.MOD_ID, "vanilla_text_1205");

    private static boolean registered;

    private Presentation1205() {
    }

    private static ModConfig.Presentation1205 config() {
        return ModConfig.presentation1205;
    }

    private static boolean on(boolean option) {
        return option && Presentation.isAtLeast(VERSION);
    }

    public static boolean chunkToasts() {
        return on(config().chunkToasts);
    }

    public static boolean lowDiskSpace() {
        return on(config().lowDiskSpace);
    }

    public static boolean recoverWorld() {
        return on(config().recoverWorld);
    }

    public static boolean viossa() {
        return on(config().viossa);
    }

    public static void preInit() {
        ModConfig.Presentation1205 c = config();
        if (registered || !(c.chunkToasts || c.lowDiskSpace || c.recoverWorld || c.viossa)) {
            return;
        }
        registered = true;
        Presentation.version(VERSION).vanillaText(VANILLA_TEXT);
    }
}
