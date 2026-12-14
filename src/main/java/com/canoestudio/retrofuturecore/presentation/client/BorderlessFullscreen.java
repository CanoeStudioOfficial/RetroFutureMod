package com.canoestudio.retrofuturecore.presentation.client;

import com.canoestudio.retrofuturecore.RetroFutureCore;
import com.canoestudio.retrofuturecore.asm.Asm;
import com.canoestudio.retrofuturecore.presentation.Presentation;
import com.canoestudio.retrofuturecore.presentation.VanillaRevisions;

import net.minecraft.client.Minecraft;
import net.minecraftforge.fml.relauncher.ReflectionHelper;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;
import org.lwjgl.opengl.Display;
import org.lwjgl.opengl.DisplayMode;

import java.lang.reflect.Field;

@SideOnly(Side.CLIENT)
public final class BorderlessFullscreen {

    public static final String PATCH = "P42";
    static final String UNDECORATED = "org.lwjgl.opengl.Window.undecorated";

    private static Field fullscreen;
    private static Field tempWidth;
    private static Field tempHeight;
    private static boolean active;
    private static int windowX = -1;
    private static int windowY = -1;
    public static volatile int entered;
    public static volatile int left;

    private BorderlessFullscreen() {
    }

    public static boolean wanted() {
        return VanillaRevisions.exclusiveFullscreenOption() && Presentation.EXCLUSIVE_FULLSCREEN.isShown()
                && !Presentation.EXCLUSIVE_FULLSCREEN.get() && "applied".equals(Asm.state(PATCH));
    }

    public static boolean active() {
        return active;
    }

    public static boolean borderlessToggle(Minecraft mc) {
        return toggle(mc, wanted());
    }

    public static boolean toggle(Minecraft mc, boolean borderless) {
        try {
            if (!mc.isFullScreen()) {
                if (!borderless) {
                    // 1.12.2's exclusive fullscreen, at the mode Fullscreen Resolution names (else vanilla's, the desktop's).
                    DisplayMode mode = FullscreenModes.chosen();
                    if (mode == null) {
                        return false;
                    }
                    FullscreenModes.enter(mc, mode);
                    return true;
                }
                enter(mc);
                return true;
            }
            if (!active) {
                return false;
            }
            leave(mc);
            return true;
        } catch (Exception e) {
            RetroFutureCore.LOGGER.error("Couldn't toggle borderless fullscreen", e);
            System.setProperty(UNDECORATED, "false");
            active = false;
            return true;
        }
    }

    public static void optionChanged(Minecraft mc) {
        if (mc.isFullScreen()) {
            mc.toggleFullscreen();
            mc.toggleFullscreen();
        }
    }

    private static void enter(Minecraft mc) throws Exception {
        if (VanillaRevisions.lwjglxBorderless() != null) {
            int[] monitor = Glfw.monitorRect();
            setFullscreenField(mc, true);
            mc.gameSettings.fullScreen = true;
            Glfw.enterBorderless(monitor);
            optifineFullscreenChecked();
            active = true;
            int[] fb = Glfw.framebufferSize();
            finish(mc, fb[0], fb[1]);
            entered++;
            RetroFutureCore.LOGGER.info("Fullscreen: borderless window {}x{} at {},{} through GLFW (Exclusive Fullscreen off; framebuffer {}x{})",
                    monitor[2], monitor[3], monitor[0], monitor[1], fb[0], fb[1]);
            return;
        }
        DisplayMode desktop = Display.getDesktopDisplayMode();
        int w = Math.max(1, desktop.getWidth());
        int h = Math.max(1, desktop.getHeight());
        windowX = Display.getX();
        windowY = Display.getY();
        setFullscreenField(mc, true);
        mc.gameSettings.fullScreen = true;
        System.setProperty(UNDECORATED, "true");
        // A frame on a window without a border: 1.12.2's resizable style would draw one.
        Display.setResizable(false);
        Display.setLocation(0, 0);
        remake(w, h);
        optifineFullscreenChecked();
        active = true;
        finish(mc, w, h);
        entered++;
        RetroFutureCore.LOGGER.info("Fullscreen: borderless window {}x{} (Exclusive Fullscreen off)", w, h);
    }

    private static void leave(Minecraft mc) throws Exception {
        int w = Math.max(1, field(tempWidth(), mc));
        int h = Math.max(1, field(tempHeight(), mc));
        if (VanillaRevisions.lwjglxBorderless() != null) {
            setFullscreenField(mc, false);
            mc.gameSettings.fullScreen = false;
            // The window's own frame, place and size, saved on the way in.
            Glfw.leaveBorderless();
            active = false;
            int[] fb = Glfw.framebufferSize();
            finish(mc, fb[0], fb[1]);
            left++;
            RetroFutureCore.LOGGER.info("Fullscreen: back to a window (framebuffer {}x{})", fb[0], fb[1]);
            return;
        }
        setFullscreenField(mc, false);
        mc.gameSettings.fullScreen = false;
        System.setProperty(UNDECORATED, "false");
        Display.setLocation(windowX, windowY);
        remake(w, h);
        active = false;
        // Forge's fix for MC-68754 (vanilla's toggleFullscreen does the same on the way out).
        Display.setResizable(false);
        Display.setResizable(true);
        finish(mc, w, h);
        left++;
        RetroFutureCore.LOGGER.info("Fullscreen: back to a {}x{} window", w, h);
    }

    private static void optifineFullscreenChecked() {
        if (!net.minecraftforge.fml.client.FMLClientHandler.instance().hasOptifine()) {
            return;
        }
        try {
            Class<?> config = Class.forName("Config", false, BorderlessFullscreen.class.getClassLoader());
            Field checked = config.getDeclaredField("fullscreenModeChecked");
            checked.setAccessible(true);
            checked.setBoolean(null, true);
            Field desktop = config.getDeclaredField("desktopModeChecked");
            desktop.setAccessible(true);
            desktop.setBoolean(null, false);
        } catch (ReflectiveOperationException | RuntimeException e) {
            RetroFutureCore.LOGGER.warn("Couldn't keep OptiFine from making the borderless window exclusive fullscreen", e);
        }
    }

    public static final class Events {
        private int frames;
        private boolean syncFailed;

        @net.minecraftforge.fml.common.eventhandler.SubscribeEvent
        public void onRender(net.minecraftforge.fml.common.gameevent.TickEvent.RenderTickEvent event) {
            if (event.phase != net.minecraftforge.fml.common.gameevent.TickEvent.Phase.START || VanillaRevisions.lwjglxBorderless() == null
                    || (!active && left == 0)) {
                return;
            }
            Minecraft mc = Minecraft.getMinecraft();
            try {
                if (active && ++this.frames % 20 == 0) {
                    Glfw.keepPlaced();
                }
                int[] fb = Glfw.framebufferSize();
                if (fb[0] > 0 && fb[1] > 0 && (fb[0] != mc.displayWidth || fb[1] != mc.displayHeight)) {
                    mc.resize(fb[0], fb[1]);
                }
                if (fb[0] > 0 && fb[1] > 0) {
                    try {
                        Glfw.syncLwjglxSize(fb);
                    } catch (ReflectiveOperationException | RuntimeException e) {
                        if (!this.syncFailed) {
                            this.syncFailed = true;
                            RetroFutureCore.LOGGER.warn("Fullscreen: couldn't keep lwjglx's stored size in step; the mouse may be offset", e);
                        }
                    }
                }
            } catch (ReflectiveOperationException | RuntimeException e) {
                // Leave the size to the game.
            }
        }
    }

    static final class Glfw {
        private static final int DECORATED = 0x00020005, DONT_CARE = -1;
        private static int[] saved;

        private static Class<?> glfw() throws ClassNotFoundException {
            return Class.forName("org.lwjgl.glfw.GLFW", true, BorderlessFullscreen.class.getClassLoader());
        }

        static long window() throws ReflectiveOperationException {
            // Display.class, not the name: Cleanroom redirects this reference to the lwjglx class the game uses, where
            // a lookup by name can load a second, empty copy (window 0).
            Class<?> display = Display.class;
            long window = (Long) display.getMethod("getWindow").invoke(null);
            if (window == 0L) {
                throw new IllegalStateException("no GLFW window from " + display.getName());
            }
            return window;
        }

        static int[] monitorRect() throws ReflectiveOperationException {
            // Display.class, not the name: Cleanroom redirects this reference to the lwjglx class the game uses, where
            // a lookup by name can load a second, empty copy (window 0).
            Class<?> display = Display.class;
            Object target = display.getMethod("getTargetFullscreenMonitor").invoke(null);
            Object mode = target.getClass().getMethod("vidMode").invoke(target);
            int x = ((Number) target.getClass().getMethod("x").invoke(target)).intValue();
            int y = ((Number) target.getClass().getMethod("y").invoke(target)).intValue();
            int w = ((Number) mode.getClass().getMethod("width").invoke(mode)).intValue();
            int h = ((Number) mode.getClass().getMethod("height").invoke(mode)).intValue();
            return new int[] {x, y, Math.max(1, w), Math.max(1, h)};
        }

        private static int[] placed;

        static void enterBorderless(int[] monitor) throws ReflectiveOperationException {
            Class<?> g = glfw();
            long window = window();
            int[] x = new int[1], y = new int[1], w = new int[1], h = new int[1];
            g.getMethod("glfwGetWindowPos", long.class, int[].class, int[].class).invoke(null, window, x, y);
            g.getMethod("glfwGetWindowSize", long.class, int[].class, int[].class).invoke(null, window, w, h);
            saved = new int[] {x[0], y[0], w[0], h[0]};
            int extra = System.getProperty("os.name", "").toLowerCase(java.util.Locale.ROOT).contains("win") ? 1 : 0;
            placed = new int[] {monitor[0], monitor[1], monitor[2], monitor[3] + extra};
            place(g, window);
        }

        private static void place(Class<?> g, long window) throws ReflectiveOperationException {
            g.getMethod("glfwSetWindowAttrib", long.class, int.class, int.class).invoke(null, window, DECORATED, 0);
            g.getMethod("glfwSetWindowMonitor", long.class, long.class, int.class, int.class, int.class, int.class, int.class)
                    .invoke(null, window, 0L, placed[0], placed[1], placed[2], placed[3], DONT_CARE);
        }

        static boolean keepPlaced() throws ReflectiveOperationException {
            if (placed == null) {
                return false;
            }
            Class<?> g = glfw();
            long window = window();
            int decorated = (Integer) g.getMethod("glfwGetWindowAttrib", long.class, int.class).invoke(null, window, DECORATED);
            int[] x = new int[1], y = new int[1], w = new int[1], h = new int[1];
            g.getMethod("glfwGetWindowPos", long.class, int[].class, int[].class).invoke(null, window, x, y);
            g.getMethod("glfwGetWindowSize", long.class, int[].class, int[].class).invoke(null, window, w, h);
            if (decorated == 0 && x[0] == placed[0] && y[0] == placed[1] && w[0] == placed[2] && h[0] == placed[3]) {
                return false;
            }
            RetroFutureCore.LOGGER.info("Fullscreen: the borderless window was changed (frame {}, {},{} {}x{}); placing it again", decorated,
                    x[0], y[0], w[0], h[0]);
            place(g, window);
            return true;
        }

        static void leaveBorderless() throws ReflectiveOperationException {
            Class<?> g = glfw();
            long window = window();
            g.getMethod("glfwSetWindowAttrib", long.class, int.class, int.class).invoke(null, window, DECORATED, 1);
            int[] s = saved != null ? saved : new int[] {100, 100, 854, 480};
            g.getMethod("glfwSetWindowMonitor", long.class, long.class, int.class, int.class, int.class, int.class, int.class)
                    .invoke(null, window, 0L, s[0], s[1], s[2], s[3], DONT_CARE);
        }

        private static java.lang.reflect.Field fbWidth, fbHeight;
        private static boolean loggedStale;

        static void syncLwjglxSize(int[] fb) throws ReflectiveOperationException {
            if (fbWidth == null) {
                fbWidth = Display.class.getDeclaredField("displayFramebufferWidth");
                fbHeight = Display.class.getDeclaredField("displayFramebufferHeight");
                fbWidth.setAccessible(true);
                fbHeight.setAccessible(true);
            }
            int w = fbWidth.getInt(null), h = fbHeight.getInt(null);
            if (w == fb[0] && h == fb[1]) {
                return;
            }
            if (!loggedStale) {
                loggedStale = true;
                RetroFutureCore.LOGGER.info("Fullscreen: lwjglx's stored size was {}x{}, the framebuffer is {}x{}; the mouse follows the framebuffer",
                        w, h, fb[0], fb[1]);
            }
            fbWidth.setInt(null, fb[0]);
            fbHeight.setInt(null, fb[1]);
        }

        static int[] framebufferSize() throws ReflectiveOperationException {
            int[] w = new int[1], h = new int[1];
            glfw().getMethod("glfwGetFramebufferSize", long.class, int[].class, int[].class).invoke(null, window(), w, h);
            return new int[] {w[0], h[0]};
        }
    }

    private static void remake(int w, int h) throws Exception {
        DisplayMode target = new DisplayMode(w, h);
        if (target.equals(Display.getDisplayMode())) {
            Display.setDisplayMode(new DisplayMode(w, Math.max(1, h - 1)));
        }
        Display.setDisplayMode(target);
    }

    static void finish(Minecraft mc, int w, int h) {
        mc.resize(w, h);
        Display.setVSyncEnabled(mc.gameSettings.enableVsync);
        mc.updateDisplay();
    }

    static void setFullscreenField(Minecraft mc, boolean on) throws Exception {
        if (fullscreen == null) {
            fullscreen = ReflectionHelper.findField(Minecraft.class, "fullscreen", "field_71431_Q");
        }
        fullscreen.setBoolean(mc, on);
    }

    private static Field tempWidth() {
        if (tempWidth == null) {
            tempWidth = ReflectionHelper.findField(Minecraft.class, "tempDisplayWidth", "field_71436_X");
        }
        return tempWidth;
    }

    private static Field tempHeight() {
        if (tempHeight == null) {
            tempHeight = ReflectionHelper.findField(Minecraft.class, "tempDisplayHeight", "field_71435_Y");
        }
        return tempHeight;
    }

    private static int field(Field f, Minecraft mc) throws Exception {
        return f.getInt(mc);
    }
}
