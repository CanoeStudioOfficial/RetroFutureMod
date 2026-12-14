package com.canoestudio.retrofuturethewildupdate.client;

import com.canoestudio.retrofuturethewildupdate.RetroFutureWildUpdate;

import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.OpenGlHelper;
import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL14;

import java.lang.reflect.Field;
import java.lang.reflect.Modifier;

public final class LayerGlState {

    private final boolean blend;
    private final boolean alpha;
    private final boolean lighting;
    private final boolean depthMask;
    private final boolean cachedBlend;
    private final boolean cachedAlpha;
    private final boolean cachedLighting;
    private final boolean cachedDepthMask;
    private final int srcRgb;
    private final int dstRgb;
    private final int srcAlpha;
    private final int dstAlpha;
    private final float lightX;
    private final float lightY;

    private LayerGlState() {
        this.blend = GL11.glIsEnabled(GL11.GL_BLEND);
        this.alpha = GL11.glIsEnabled(GL11.GL_ALPHA_TEST);
        this.lighting = GL11.glIsEnabled(GL11.GL_LIGHTING);
        this.depthMask = GL11.glGetBoolean(GL11.GL_DEPTH_WRITEMASK);
        this.cachedBlend = Cache.get(Cache.blend, this.blend);
        this.cachedAlpha = Cache.get(Cache.alpha, this.alpha);
        this.cachedLighting = Cache.get(Cache.lighting, this.lighting);
        this.cachedDepthMask = Cache.depthMask(this.depthMask);
        this.srcRgb = GL11.glGetInteger(GL14.GL_BLEND_SRC_RGB);
        this.dstRgb = GL11.glGetInteger(GL14.GL_BLEND_DST_RGB);
        this.srcAlpha = GL11.glGetInteger(GL14.GL_BLEND_SRC_ALPHA);
        this.dstAlpha = GL11.glGetInteger(GL14.GL_BLEND_DST_ALPHA);
        this.lightX = OpenGlHelper.lastBrightnessX;
        this.lightY = OpenGlHelper.lastBrightnessY;
    }

    public static LayerGlState capture() {
        return new LayerGlState();
    }

    public void restore() {
        blendFunc(this.srcRgb, this.dstRgb, this.srcAlpha, this.dstAlpha);
        blend(this.cachedBlend);
        if (this.blend != this.cachedBlend) {
            raw(GL11.GL_BLEND, this.blend);
        }
        alpha(this.cachedAlpha);
        if (this.alpha != this.cachedAlpha) {
            raw(GL11.GL_ALPHA_TEST, this.alpha);
        }
        lighting(this.cachedLighting);
        if (this.lighting != this.cachedLighting) {
            raw(GL11.GL_LIGHTING, this.lighting);
        }
        depthMask(this.cachedDepthMask);
        if (this.depthMask != this.cachedDepthMask) {
            GL11.glDepthMask(this.depthMask);
        }
        OpenGlHelper.setLightmapTextureCoords(OpenGlHelper.lightmapTexUnit, this.lightX, this.lightY);
        color(1.0F, 1.0F, 1.0F, 1.0F);
    }

    private static void raw(int capability, boolean on) {
        if (on) {
            GL11.glEnable(capability);
        } else {
            GL11.glDisable(capability);
        }
    }

    public static void blend(boolean on) {
        if (on) {
            GlStateManager.disableBlend();
            GlStateManager.enableBlend();
        } else {
            GlStateManager.enableBlend();
            GlStateManager.disableBlend();
        }
    }

    public static void blendFunc(int srcRgb, int dstRgb, int srcAlpha, int dstAlpha) {
        // Anything else first, so the cached call reaches GL.
        GlStateManager.tryBlendFuncSeparate(srcRgb == GL11.GL_ONE ? GL11.GL_ZERO : GL11.GL_ONE, dstRgb, srcAlpha, dstAlpha);
        GlStateManager.tryBlendFuncSeparate(srcRgb, dstRgb, srcAlpha, dstAlpha);
    }

    public static void alpha(boolean on) {
        if (on) {
            GlStateManager.disableAlpha();
            GlStateManager.enableAlpha();
        } else {
            GlStateManager.enableAlpha();
            GlStateManager.disableAlpha();
        }
    }

    public static void lighting(boolean on) {
        if (on) {
            GlStateManager.disableLighting();
            GlStateManager.enableLighting();
        } else {
            GlStateManager.enableLighting();
            GlStateManager.disableLighting();
        }
    }

    public static void depthMask(boolean on) {
        GlStateManager.depthMask(!on);
        GlStateManager.depthMask(on);
    }

    public static void color(float r, float g, float b, float a) {
        GlStateManager.resetColor();
        GlStateManager.color(r, g, b, a);
    }

    private static final class Cache {
        static Object lighting;
        static Object blend;
        static Object alpha;
        static Field on;
        static Object depth;
        static Field depthMask;

        static {
            try {
                for (Field f : GlStateManager.class.getDeclaredFields()) {
                    if (!Modifier.isStatic(f.getModifiers()) || f.getType().isPrimitive() || f.getType().isArray()) {
                        continue;
                    }
                    f.setAccessible(true);
                    Object v = f.get(null);
                    if (v == null || !v.getClass().getName().startsWith(GlStateManager.class.getName())) {
                        continue;
                    }
                    if (capability(v) >= 0) {
                        found(v, null);
                        continue;
                    }
                    for (Field inner : v.getClass().getDeclaredFields()) {
                        if (Modifier.isStatic(inner.getModifiers()) || inner.getType().isPrimitive() || inner.getType().isArray()) {
                            continue;
                        }
                        inner.setAccessible(true);
                        Object state = inner.get(v);
                        if (state != null && capability(state) >= 0) {
                            found(state, v);
                        }
                    }
                }
            } catch (Throwable t) {
                RetroFutureWildUpdate.LOGGER.warn("Can't read GlStateManager's cache; glowing layers take it to match GL", t);
                lighting = blend = alpha = depth = null;
            }
            if (lighting == null || blend == null || alpha == null || depthMask == null) {
                RetroFutureWildUpdate.LOGGER.warn("GlStateManager's cache not all found (lighting {}, blend {}, alpha {}, depth mask {}); "
                        + "glowing layers take the rest to match GL", lighting != null, blend != null, alpha != null, depthMask != null);
            }
        }

        private static void found(Object state, Object owner) throws IllegalAccessException {
            if (on == null) {
                on = only(state.getClass(), boolean.class);
            }
            switch (capability(state)) {
                case GL11.GL_LIGHTING:
                    lighting = state;
                    break;
                case GL11.GL_BLEND:
                    blend = state;
                    break;
                case GL11.GL_ALPHA_TEST:
                    alpha = state;
                    break;
                case GL11.GL_DEPTH_TEST:
                    if (owner != null) {
                        Field mask = only(owner.getClass(), boolean.class);
                        if (mask != null) {
                            depth = owner;
                            depthMask = mask;
                        }
                    }
                    break;
                default:
            }
        }

        private static int capability(Object o) throws IllegalAccessException {
            Field[] fields = o.getClass().getDeclaredFields();
            int instance = 0;
            for (Field f : fields) {
                if (!Modifier.isStatic(f.getModifiers())) {
                    instance++;
                }
            }
            Field cap = only(o.getClass(), int.class);
            if (instance != 2 || cap == null || only(o.getClass(), boolean.class) == null) {
                return -1;
            }
            return cap.getInt(o);
        }

        private static Field only(Class<?> type, Class<?> of) {
            Field found = null;
            for (Field f : type.getDeclaredFields()) {
                if (!Modifier.isStatic(f.getModifiers()) && f.getType() == of) {
                    if (found != null) {
                        return null;
                    }
                    found = f;
                }
            }
            if (found != null) {
                found.setAccessible(true);
            }
            return found;
        }

        static boolean get(Object state, boolean fallback) {
            if (state == null || on == null) {
                return fallback;
            }
            try {
                return on.getBoolean(state);
            } catch (Throwable t) {
                return fallback;
            }
        }

        static boolean depthMask(boolean fallback) {
            if (depth == null) {
                return fallback;
            }
            try {
                return depthMask.getBoolean(depth);
            } catch (Throwable t) {
                return fallback;
            }
        }
    }
}
