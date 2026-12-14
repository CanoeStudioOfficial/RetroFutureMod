package com.canoestudio.retrofuturecore.presentation.client;

import com.canoestudio.retrofuturecore.RetroFutureCore;
import com.canoestudio.retrofuturecore.presentation.Presentation;
import com.canoestudio.retrofuturecore.presentation.VanillaRevisions;

import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;
import org.lwjgl.input.Keyboard;
import org.lwjgl.opengl.Display;

@SideOnly(Side.CLIENT)
public final class QuitShortcuts {

    public static volatile int ignored;
    private static boolean clearFailed;

    private QuitShortcuts() {
    }

    public static boolean closeRequested(boolean requested) {
        if (!requested || !Presentation.QUIT_SHORTCUTS.isShown() || Presentation.QUIT_SHORTCUTS.get() || !shortcutDown()) {
            return requested;
        }
        ignored++;
        clearGlfw();
        RetroFutureCore.LOGGER.info("Quit Shortcuts is off: {} ignored", VanillaRevisions.macOs() ? "Cmd + Q" : "Alt + F4");
        return false;
    }

    static boolean shortcutDown() {
        if (VanillaRevisions.macOs()) {
            return (Keyboard.isKeyDown(Keyboard.KEY_LMETA) || Keyboard.isKeyDown(Keyboard.KEY_RMETA)) && Keyboard.isKeyDown(Keyboard.KEY_Q);
        }
        return (Keyboard.isKeyDown(Keyboard.KEY_LMENU) || Keyboard.isKeyDown(Keyboard.KEY_RMENU)) && Keyboard.isKeyDown(Keyboard.KEY_F4);
    }

    private static void clearGlfw() {
        if (clearFailed) {
            return;
        }
        java.lang.reflect.Method getWindow;
        try {
            // Display.class, not the name: Cleanroom redirects this reference to the lwjglx class the game uses.
            getWindow = Display.class.getMethod("getWindow");
        } catch (NoSuchMethodException e) {
            return; // LWJGL 2: the flag is already gone.
        }
        try {
            long window = (Long) getWindow.invoke(null);
            Class.forName("org.lwjgl.glfw.GLFW", true, QuitShortcuts.class.getClassLoader())
                    .getMethod("glfwSetWindowShouldClose", long.class, boolean.class).invoke(null, window, false);
        } catch (ReflectiveOperationException | RuntimeException e) {
            clearFailed = true;
            RetroFutureCore.LOGGER.warn("Quit Shortcuts: could not clear GLFW's close request ({}); the game will quit", e.toString());
        }
    }
}
