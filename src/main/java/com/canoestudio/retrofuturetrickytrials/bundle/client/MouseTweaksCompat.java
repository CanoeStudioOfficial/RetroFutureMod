package com.canoestudio.retrofuturetrickytrials.bundle.client;

import com.canoestudio.retrofuturetrickytrials.RetroFutureTrickyTrials;

import net.minecraft.client.gui.inventory.GuiContainer;
import net.minecraftforge.fml.common.Loader;

import java.lang.annotation.Annotation;
import java.lang.reflect.Field;
import java.lang.reflect.Method;

final class MouseTweaksCompat {

    private static final String MOD_ID = "mousetweaks";

    private static boolean looked;
    private static boolean loaded;
    private static Field config;
    private static Field rmbTweak;
    private static Field disableForThisContainer;
    private static Field oldGuiScreen;
    private static Class<? extends Annotation> ignore;
    private static Class<?>[] modGuis = new Class<?>[0];
    private static boolean warned;

    private MouseTweaksCompat() {
    }

    static boolean rmbDragOn(GuiContainer gui) {
        lookUp();
        if (!loaded) {
            return false;
        }
        try {
            if (config != null && rmbTweak != null) {
                Object settings = config.get(null);
                if (settings != null && !rmbTweak.getBoolean(settings)) {
                    return false;
                }
            }
            if (oldGuiScreen != null && disableForThisContainer != null && oldGuiScreen.get(null) == gui) {
                return !disableForThisContainer.getBoolean(null);
            }
            return !ignoredByScreen(gui);
        } catch (Exception e) {
            warn(e);
            return true;
        }
    }

    private static boolean ignoredByScreen(GuiContainer gui) throws Exception {
        if (ignore != null && gui.getClass().isAnnotationPresent(ignore)) {
            return true;
        }
        for (Class<?> type : modGuis) {
            if (type.isInstance(gui)) {
                Method disabled = type.getMethod(type.getSimpleName().equals("IMTModGuiContainer")
                        ? "isMouseTweaksDisabled" : "MT_isMouseTweaksDisabled");
                return (Boolean) disabled.invoke(gui);
            }
        }
        return false;
    }

    @SuppressWarnings("unchecked")
    private static void lookUp() {
        if (looked) {
            return;
        }
        looked = true;
        loaded = Loader.isModLoaded(MOD_ID);
        if (!loaded) {
            return;
        }
        try {
            Class<?> main = Class.forName("yalter.mousetweaks.Main");
            config = main.getField("config");
            rmbTweak = Class.forName("yalter.mousetweaks.Config").getField("rmbTweak");
            disableForThisContainer = main.getDeclaredField("disableForThisContainer");
            disableForThisContainer.setAccessible(true);
            oldGuiScreen = main.getDeclaredField("oldGuiScreen");
            oldGuiScreen.setAccessible(true);
        } catch (Exception e) {
            warn(e);
        }
        try {
            ignore = (Class<? extends Annotation>) Class.forName("yalter.mousetweaks.api.MouseTweaksIgnore");
            // Most specific first, as Mouse Tweaks looks for its handler.
            modGuis = new Class<?>[] {
                    Class.forName("yalter.mousetweaks.api.IMTModGuiContainer2Ex"),
                    Class.forName("yalter.mousetweaks.api.IMTModGuiContainer2"),
                    Class.forName("yalter.mousetweaks.api.IMTModGuiContainer")
            };
        } catch (Exception e) {
            warn(e);
        }
    }

    private static void warn(Exception e) {
        if (!warned) {
            warned = true;
            RetroFutureTrickyTrials.LOGGER.warn("Mouse Tweaks is installed but its settings could not be read; bundles take its right-button drag anyway.", e);
        }
    }
}
