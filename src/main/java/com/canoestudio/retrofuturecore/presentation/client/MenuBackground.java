package com.canoestudio.retrofuturecore.presentation.client;

import com.canoestudio.retrofuturecore.RetroFutureCore;
import com.canoestudio.retrofuturecore.presentation.Presentation;
import com.canoestudio.retrofuturecore.presentation.VanillaRevisions;
import com.canoestudio.retrofuturecore.presentation.option.PresentationOption;
import com.canoestudio.retrofuturecore.presentation.option.SliderOption;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Gui;
import net.minecraft.client.gui.GuiScreen;
import net.minecraft.client.gui.GuiScreenBook;
import net.minecraft.client.gui.GuiSlot;
import net.minecraft.client.gui.ScaledResolution;
import net.minecraft.client.gui.inventory.GuiContainer;
import net.minecraft.client.gui.inventory.GuiEditSign;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.OpenGlHelper;
import net.minecraft.client.renderer.Tessellator;
import net.minecraft.client.resources.IResourceManager;
import net.minecraft.client.shader.Framebuffer;
import net.minecraft.client.shader.Shader;
import net.minecraft.client.shader.ShaderGroup;
import net.minecraft.client.shader.ShaderUniform;
import net.minecraft.util.ResourceLocation;
import net.minecraftforge.fml.common.ObfuscationReflectionHelper;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.gameevent.TickEvent;
import net.minecraftforge.fml.relauncher.ReflectionHelper;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;
import org.lwjgl.opengl.GL11;

import javax.annotation.Nullable;
import java.lang.reflect.Method;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@SideOnly(Side.CLIENT)
public final class MenuBackground {

    static final String MENU = "menu_background";
    static final String INWORLD_MENU = "inworld_menu_background";
    static final String LIST = "menu_list_background";
    static final String INWORLD_LIST = "inworld_menu_list_background";
    static final String HEADER = "header_separator";
    static final String FOOTER = "footer_separator";
    static final String INWORLD_HEADER = "inworld_header_separator";
    static final String INWORLD_FOOTER = "inworld_footer_separator";

    static final int MENU_COLOR = 0x40000000;
    static final int LIST_COLOR = 0x70000000;
    static final int SEPARATOR_LIGHT = 0x33FFFFFF;
    static final int SEPARATOR_DARK = 0xBF000000;

    public static final float DEFAULT_RADIUS = 5.0F;

    private static final ResourceLocation BLUR = new ResourceLocation("retrofuturecore", "shaders/post/menu_blur.json");

    private static final Map<String, Boolean> PRESENT = new HashMap<String, Boolean>();

    public static volatile int menuFrames;
    public static volatile int worldFrames;
    public static volatile int listFrames;
    public static volatile int blurFrames;

    private static boolean drawnThisFrame;
    private static boolean blurredThisFrame;
    @Nullable
    private static GuiSlot list;
    private static int overlays;
    private static boolean scissor;
    private static boolean colorHidden;

    @Nullable
    private static ShaderGroup blur;
    @Nullable
    private static Framebuffer blurMain;
    private static int blurWidth;
    private static int blurHeight;
    private static boolean blurFailed;

    private static Method gradient;
    private static Method containerBackground;
    private static Method overlayBackground;
    private static final Map<Class<?>, Boolean> OWN_CONTAINER_BACKGROUND = new HashMap<Class<?>, Boolean>();

    private MenuBackground() {
    }

    public static boolean active() {
        return VanillaRevisions.menuBackgrounds(Presentation.newest(com.canoestudio.retrofuturecore.presentation.LookArea.MENUS));
    }

    public static boolean transparent(@Nullable GuiScreen screen) {
        return screen instanceof GuiContainer || screen instanceof GuiScreenBook || screen instanceof GuiEditSign;
    }

    public static float blurRadius() {
        for (PresentationOption o : Presentation.options()) {
            if (o instanceof SliderOption && "menu_background_blurriness".equals(o.path())) {
                SliderOption s = (SliderOption) o;
                return (float) (s.max() <= 1.0 ? s.get() * 10.0 : s.get());
            }
        }
        return DEFAULT_RADIUS;
    }

    // ---- P31 hooks (through PresentationHooks)

    static void dirt(Tessellator tessellator) {
        if (!active()) {
            tessellator.draw();
            return;
        }
        tessellator.getBuffer().finishDrawing();
        tessellator.getBuffer().reset();
        drawScreen(Minecraft.getMinecraft().currentScreen);
    }

    static void worldGradient(GuiScreen screen, int left, int top, int right, int bottom, int from, int to) {
        if (active() && !transparent(screen)) {
            drawScreen(screen);
            return;
        }
        try {
            if (gradient == null) {
                gradient = ReflectionHelper.findMethod(Gui.class, "drawGradientRect", "func_73733_a",
                        int.class, int.class, int.class, int.class, int.class, int.class);
            }
            gradient.invoke(screen, left, top, right, bottom, from, to);
        } catch (Exception e) {
            RetroFutureCore.LOGGER.error("Menu background: vanilla's drawGradientRect failed", e);
        }
    }

    static void listBackground(GuiSlot slot, Tessellator tessellator) {
        if (!active()) {
            vanillaContainerBackground(slot, tessellator);
            return;
        }
        Minecraft mc = Minecraft.getMinecraft();
        drawScreen(mc.currentScreen);
        if (ownContainerBackground(slot.getClass())) {
            vanillaContainerBackground(slot, tessellator);
        } else {
            int scrolled = slot.getAmountScrolled();
            tile(mc.world == null ? LIST : INWORLD_LIST, LIST_COLOR, slot.left, slot.top, slot.right - slot.left,
                    slot.bottom - slot.top, slot.right, slot.bottom + scrolled);
        }
        list = slot;
        overlays = 0;
        beginScissor(mc, slot);
        listFrames++;
    }

    static void listOverlay(GuiSlot slot, int startY, int endY, int startAlpha, int endAlpha) {
        if (list != slot) {
            vanillaOverlay(slot, startY, endY, startAlpha, endAlpha);
            return;
        }
        overlays++;
        if (overlays == 1) {
            endScissor();
            separators(slot);
        } else {
            // What follows is 1.12.2's two 4-pixel shadows, which 1.20.5 does not draw; the scroll bar turns color back on.
            GlStateManager.colorMask(false, false, false, false);
            colorHidden = true;
        }
    }

    static int listMaxScroll(GuiSlot slot) {
        if (list == slot) {
            restore();
        }
        return slot.getMaxScroll();
    }

    // ---- drawing

    static void drawScreen(@Nullable GuiScreen screen) {
        drawScreen(screen, 0);
    }

    static void drawScreen(@Nullable GuiScreen screen, int top) {
        if (drawnThisFrame) {
            return;
        }
        drawnThisFrame = true;
        Minecraft mc = Minecraft.getMinecraft();
        ScaledResolution res = new ScaledResolution(mc);
        int width = screen != null ? screen.width : res.getScaledWidth();
        int height = screen != null ? screen.height : res.getScaledHeight();
        GlStateManager.disableLighting();
        GlStateManager.disableFog();
        if (mc.world == null) {
            PanoramaRenderer.render(screen);
            ResourceLocation overlay = PanoramaRenderer.overlay();
            if (overlay != null) {
                PanoramaRenderer.drawOverlay(mc, overlay, width, height);
            }
            GlStateManager.disableDepth();
        }
        blur(mc, mc.getRenderPartialTicks());
        tile(mc.world == null ? MENU : INWORLD_MENU, MENU_COLOR, 0, top, width, height - top, 0, 0);
        if (mc.world == null) {
            menuFrames++;
        } else {
            worldFrames++;
        }
    }

    static void drawOutsideWorld(int width, int height) {
        Minecraft mc = Minecraft.getMinecraft();
        GlStateManager.disableLighting();
        GlStateManager.disableFog();
        PanoramaRenderer.render(null);
        ResourceLocation overlay = PanoramaRenderer.overlay();
        if (overlay != null) {
            PanoramaRenderer.drawOverlay(mc, overlay, width, height);
        }
        GlStateManager.disableDepth();
        blurredThisFrame = false;
        blur(mc, 0.0F);
        tile(MENU, MENU_COLOR, 0, 0, width, height, 0, 0);
        menuFrames++;
    }

    public static void menuTile(int x, int y, int width, int height) {
        tile(MENU, MENU_COLOR, x, y, width, height, 0, 0);
    }

    static boolean blur(Minecraft mc, float partialTicks) {
        float radius = blurRadius();
        if (blurredThisFrame || radius < 1.0F || blurFailed || !OpenGlHelper.shadersSupported || !OpenGlHelper.isFramebufferEnabled()) {
            return false;
        }
        blurredThisFrame = true;
        Framebuffer main = mc.getFramebuffer();
        try {
            if (blur == null || blurMain != main || blurWidth != mc.displayWidth || blurHeight != mc.displayHeight) {
                if (blur != null) {
                    blur.deleteShaderGroup();
                }
                blur = new ShaderGroup(mc.getTextureManager(), mc.getResourceManager(), main, BLUR);
                blur.createBindFramebuffers(mc.displayWidth, mc.displayHeight);
                blurMain = main;
                blurWidth = mc.displayWidth;
                blurHeight = mc.displayHeight;
            }
            List<Shader> passes = ObfuscationReflectionHelper.getPrivateValue(ShaderGroup.class, blur, "field_148031_d");
            float r = Math.round(radius);
            for (Shader pass : passes) {
                ShaderUniform u = pass.getShaderManager().getShaderUniform("Radius");
                if (u != null) {
                    u.set(r);
                }
            }
            GlStateManager.matrixMode(GL11.GL_PROJECTION);
            GlStateManager.pushMatrix();
            GlStateManager.matrixMode(GL11.GL_MODELVIEW);
            GlStateManager.pushMatrix();
            blur.render(partialTicks);
            main.bindFramebuffer(true);
            GlStateManager.matrixMode(GL11.GL_PROJECTION);
            GlStateManager.popMatrix();
            GlStateManager.matrixMode(GL11.GL_MODELVIEW);
            GlStateManager.popMatrix();
            GlStateManager.enableTexture2D();
            GlStateManager.disableDepth();
            // 1.12.2's Shader.render turns the alpha test off and leaves it off. Vanilla's gradient (which this
            // background replaces) leaves it on, and a screen that draws a texture with transparent parts right after
            // drawDefaultBackground (Village & Pillage's book editor) drew those parts opaque white without it.
            GlStateManager.enableAlpha();
            GlStateManager.color(1.0F, 1.0F, 1.0F, 1.0F);
            blurFrames++;
            return true;
        } catch (Exception e) {
            blurFailed = true;
            RetroFutureCore.LOGGER.warn("Menu background: the blur is not available; menus are drawn without it.", e);
            main.bindFramebuffer(true);
            return false;
        }
    }

    static void tile(String name, int color, int x, int y, int width, int height, float u, float v) {
        Minecraft mc = Minecraft.getMinecraft();
        GlStateManager.enableBlend();
        GlStateManager.tryBlendFuncSeparate(GlStateManager.SourceFactor.SRC_ALPHA, GlStateManager.DestFactor.ONE_MINUS_SRC_ALPHA,
                GlStateManager.SourceFactor.ONE, GlStateManager.DestFactor.ZERO);
        ResourceLocation texture = texture(mc, name);
        if (texture != null) {
            GlStateManager.enableTexture2D();
            GlStateManager.color(1.0F, 1.0F, 1.0F, 1.0F);
            mc.getTextureManager().bindTexture(texture);
            Gui.drawModalRectWithCustomSizedTexture(x, y, u, v, width, height, 32.0F, 32.0F);
        } else {
            Gui.drawRect(x, y, x + width, y + height, color);
        }
        GlStateManager.color(1.0F, 1.0F, 1.0F, 1.0F);
        GlStateManager.enableTexture2D();
        GlStateManager.disableBlend();
    }

    public static boolean contentFrame(int left, int top, int right, int bottom, int scrolled) {
        if (!active()) {
            return false;
        }
        Minecraft mc = Minecraft.getMinecraft();
        boolean world = mc.world != null;
        tile(world ? INWORLD_LIST : LIST, LIST_COLOR, left, top, right - left, bottom - top, right, bottom + scrolled);
        separator(mc, world ? INWORLD_HEADER : HEADER, left, top - 2, right - left, true);
        separator(mc, world ? INWORLD_FOOTER : FOOTER, left, bottom, right - left, false);
        return true;
    }

    static void separators(GuiSlot slot) {
        Minecraft mc = Minecraft.getMinecraft();
        boolean world = mc.world != null;
        separator(mc, world ? INWORLD_HEADER : HEADER, slot.left, slot.top - 2, slot.right - slot.left, true);
        separator(mc, world ? INWORLD_FOOTER : FOOTER, slot.left, slot.bottom, slot.right - slot.left, false);
    }

    static void separator(Minecraft mc, String name, int x, int y, int width, boolean header) {
        GlStateManager.enableBlend();
        GlStateManager.tryBlendFuncSeparate(GlStateManager.SourceFactor.SRC_ALPHA, GlStateManager.DestFactor.ONE_MINUS_SRC_ALPHA,
                GlStateManager.SourceFactor.ONE, GlStateManager.DestFactor.ZERO);
        ResourceLocation texture = texture(mc, name);
        if (texture != null) {
            GlStateManager.enableTexture2D();
            GlStateManager.color(1.0F, 1.0F, 1.0F, 1.0F);
            mc.getTextureManager().bindTexture(texture);
            Gui.drawModalRectWithCustomSizedTexture(x, y, 0.0F, 0.0F, width, 2, 32.0F, 2.0F);
        } else {
            Gui.drawRect(x, y, x + width, y + 1, header ? SEPARATOR_LIGHT : SEPARATOR_DARK);
            Gui.drawRect(x, y + 1, x + width, y + 2, header ? SEPARATOR_DARK : SEPARATOR_LIGHT);
        }
        GlStateManager.color(1.0F, 1.0F, 1.0F, 1.0F);
        GlStateManager.enableTexture2D();
        GlStateManager.disableBlend();
    }

    @Nullable
    static ResourceLocation texture(Minecraft mc, String name) {
        ResourceLocation rl = new ResourceLocation("textures/gui/" + name + ".png");
        Boolean present;
        synchronized (PRESENT) {
            present = PRESENT.get(name);
        }
        if (present == null) {
            present = exists(mc.getResourceManager(), rl);
            synchronized (PRESENT) {
                PRESENT.put(name, present);
            }
        }
        return present ? rl : null;
    }

    private static boolean exists(IResourceManager manager, ResourceLocation rl) {
        try {
            manager.getResource(rl).close();
            return true;
        } catch (Exception e) {
            return false;
        }
    }

    static void invalidate() {
        synchronized (PRESENT) {
            PRESENT.clear();
        }
        // The blur's programs and its json come from the packs too.
        if (blur != null) {
            blur.deleteShaderGroup();
            blur = null;
        }
        blurFailed = false;
    }

    private static void beginScissor(Minecraft mc, GuiSlot slot) {
        scissor = false;
        if (GL11.glIsEnabled(GL11.GL_SCISSOR_TEST)) {
            return; // the screen clips already; 1.12.2's own drawing is left to it
        }
        int scale = new ScaledResolution(mc).getScaleFactor();
        int x = slot.left * scale;
        int y = mc.displayHeight - slot.bottom * scale;
        GL11.glEnable(GL11.GL_SCISSOR_TEST);
        GL11.glScissor(x, y, Math.max(0, (slot.right - slot.left) * scale), Math.max(0, (slot.bottom - slot.top) * scale));
        scissor = true;
    }

    private static void endScissor() {
        if (scissor) {
            GL11.glDisable(GL11.GL_SCISSOR_TEST);
            scissor = false;
        }
    }

    private static void restore() {
        if (colorHidden) {
            GlStateManager.colorMask(true, true, true, true);
            colorHidden = false;
        }
        endScissor();
        list = null;
    }

    private static boolean ownContainerBackground(Class<?> cls) {
        Boolean own = OWN_CONTAINER_BACKGROUND.get(cls);
        if (own == null) {
            own = false;
            for (Class<?> c = cls; c != null && c != GuiSlot.class; c = c.getSuperclass()) {
                for (Method m : c.getDeclaredMethods()) {
                    // Forge's own method keeps its name in production.
                    if ("drawContainerBackground".equals(m.getName()) && m.getParameterTypes().length == 1 && m.getParameterTypes()[0] == Tessellator.class) {
                        own = true;
                    }
                }
            }
            OWN_CONTAINER_BACKGROUND.put(cls, own);
        }
        return own;
    }

    private static void vanillaContainerBackground(GuiSlot slot, Tessellator tessellator) {
        try {
            if (containerBackground == null) {
                // Forge's method: its name is the same in development and production.
                containerBackground = GuiSlot.class.getDeclaredMethod("drawContainerBackground", Tessellator.class);
                containerBackground.setAccessible(true);
            }
            containerBackground.invoke(slot, tessellator);
        } catch (Exception e) {
            RetroFutureCore.LOGGER.error("Menu background: the list's drawContainerBackground failed", e);
        }
    }

    private static void vanillaOverlay(GuiSlot slot, int startY, int endY, int startAlpha, int endAlpha) {
        try {
            if (overlayBackground == null) {
                overlayBackground = ReflectionHelper.findMethod(GuiSlot.class, "overlayBackground", "func_148136_c",
                        int.class, int.class, int.class, int.class);
            }
            overlayBackground.invoke(slot, startY, endY, startAlpha, endAlpha);
        } catch (Exception e) {
            RetroFutureCore.LOGGER.error("Menu background: the list's overlayBackground failed", e);
        }
    }

    public static final class Events {

        @SubscribeEvent
        public void onRenderTick(TickEvent.RenderTickEvent event) {
            if (event.phase == TickEvent.Phase.START) {
                drawnThisFrame = false;
                blurredThisFrame = false;
                restore();
            }
        }
    }
}
