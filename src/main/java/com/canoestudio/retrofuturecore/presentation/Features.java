package com.canoestudio.retrofuturecore.presentation;

import com.canoestudio.retrofuturecore.CoreConfig;

import net.minecraftforge.fml.common.FMLCommonHandler;
import net.minecraftforge.fml.common.Loader;
import net.minecraftforge.fml.common.ModContainer;

import javax.annotation.Nullable;
import java.util.EnumMap;
import java.util.Map;
import java.util.function.BooleanSupplier;

public final class Features {

    private static final Map<Feature, Boolean> REQUESTED = new EnumMap<Feature, Boolean>(Feature.class);
    @Nullable
    private static Map<Feature, CoreConfig.FeatureSetting> testSettings;

    private Features() {
    }

    public static synchronized void request(Feature feature, boolean on) {
        REQUESTED.put(feature, on);
        ModContainer mod = Loader.instance().activeModContainer();
        com.canoestudio.retrofuturecore.RetroFutureCore.LOGGER.info("Features: {} {} by {}", feature.field(), on ? "on" : "off",
                mod == null ? "unknown" : mod.getModId());
    }

    public static synchronized CoreConfig.FeatureSetting setting(Feature feature) {
        CoreConfig.FeatureSetting s = testSettings != null && testSettings.containsKey(feature) ? testSettings.get(feature) : feature.setting();
        if (s == CoreConfig.FeatureSetting.DEFAULT) {
            Boolean asked = REQUESTED.get(feature);
            if (asked != null) {
                return asked ? CoreConfig.FeatureSetting.ON : CoreConfig.FeatureSetting.OFF;
            }
        }
        return s;
    }

    @Nullable
    public static Boolean override(Feature feature) {
        if (FMLCommonHandler.instance().getSide().isServer()) {
            return null;
        }
        return resolve(setting(feature));
    }

    @Nullable
    public static Boolean resolve(CoreConfig.FeatureSetting s) {
        switch (s) {
            case ON:
                return Boolean.TRUE;
            case OFF:
                return Boolean.FALSE;
            default:
                return null;
        }
    }

    public static boolean on(Feature feature, BooleanSupplier byLook) {
        return on(override(feature), byLook);
    }

    public static boolean on(@Nullable Boolean override, BooleanSupplier byLook) {
        return override != null ? override : byLook.getAsBoolean();
    }

    public static boolean on(Feature feature) {
        return on(feature, () -> Presentation.isAtLeast(feature.since().toString()));
    }

    public static boolean on(Feature feature, LookArea area) {
        return on(feature, () -> Presentation.isAtLeast(area, feature.since().toString()));
    }

    public static synchronized void setForTests(@Nullable Feature feature, @Nullable CoreConfig.FeatureSetting s) {
        if (feature == null) {
            testSettings = null;
            REQUESTED.clear();
            return;
        }
        if (testSettings == null) {
            testSettings = new EnumMap<Feature, CoreConfig.FeatureSetting>(Feature.class);
        }
        testSettings.put(feature, s);
    }
}
