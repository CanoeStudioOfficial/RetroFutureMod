package com.canoestudio.retrofutureupdateaquatic.babies.client;

import com.canoestudio.retrofuturecore.presentation.Presentation;
import com.canoestudio.retrofutureupdateaquatic.RetroFutureUpdateAquatic;

import net.minecraftforge.fml.common.Loader;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;

import java.lang.reflect.Field;

@SideOnly(Side.CLIENT)
public final class BabyModels {

    private static final String GAME_DROPS = "retrofuturegamedrops";

    private static Boolean gameDrops;
    private static Object babiesConfig;
    private static Field enabled;
    private static Field babyModels;
    private static boolean configFailed;

    private BabyModels() {
    }

    public static boolean active() {
        if (gameDrops == null) {
            gameDrops = Loader.isModLoaded(GAME_DROPS);
        }
        if (gameDrops) {
            return gameDropsSays();
        }
        return Presentation.isAtLeast("26.1");
    }

    private static boolean gameDropsSays() {
        if (configFailed) {
            return true;
        }
        try {
            if (babiesConfig == null) {
                Class<?> config = Class.forName("com.canoestudio.retrofuturegamedrops.ModConfig");
                babiesConfig = config.getField("babies").get(null);
                enabled = babiesConfig.getClass().getField("enabled");
                babyModels = babiesConfig.getClass().getField("babyModels");
            }
            return enabled.getBoolean(babiesConfig) && babyModels.getBoolean(babiesConfig);
        } catch (ReflectiveOperationException | RuntimeException e) {
            // A Game Drops without these settings: its babies are always on, so these are too.
            configFailed = true;
            RetroFutureUpdateAquatic.LOGGER.info("Game Drops Backport has no babies.babyModels setting; 26.1 babies always shown");
            return true;
        }
    }
}
