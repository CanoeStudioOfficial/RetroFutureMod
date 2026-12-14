package com.canoestudio.retrofuturevillageandpillage.babies.client;

import com.canoestudio.retrofuturecore.presentation.Presentation;
import com.canoestudio.retrofuturevillageandpillage.RetroFutureVillageAndPillage;
import com.canoestudio.retrofuturevillageandpillage.babies.client.render.BabyWrapper;

import net.minecraft.client.renderer.entity.Render;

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

    public static Render<?> unwrap(Render<?> render) {
        if (render instanceof BabyWrapper) {
            return ((BabyWrapper<?>) render).vanilla();
        }
        if (render != null && render.getClass().getSimpleName().equals("BabyWrapper")) {
            try {
                Object inner = render.getClass().getMethod("vanilla").invoke(render);
                if (inner instanceof Render) {
                    return (Render<?>) inner;
                }
            } catch (ReflectiveOperationException | RuntimeException e) {
                RetroFutureVillageAndPillage.LOGGER.warn("Could not see under {}", render.getClass().getName(), e);
            }
        }
        return render;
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
            RetroFutureVillageAndPillage.LOGGER.info("Game Drops Backport has no babies.babyModels setting; 26.1 babies always shown");
            return true;
        }
    }
}
