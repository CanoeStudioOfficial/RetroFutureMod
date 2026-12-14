package com.canoestudio.retrofuturecore.presentation.client;

import com.canoestudio.retrofuturecore.presentation.LoadingRevision;
import com.canoestudio.retrofuturecore.presentation.LoadingStatus;
import com.canoestudio.retrofuturecore.presentation.Presentation;
import com.canoestudio.retrofuturecore.presentation.SpawnProgress;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.FontRenderer;
import net.minecraft.client.gui.Gui;
import net.minecraft.client.renderer.BufferBuilder;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.Tessellator;
import net.minecraft.client.renderer.vertex.DefaultVertexFormats;
import net.minecraft.client.resources.I18n;
import net.minecraft.util.math.MathHelper;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;

import java.util.EnumMap;
import java.util.Map;

@SideOnly(Side.CLIENT)
public final class LoadingScreens {

    public interface Drawer {
        void draw(Minecraft mc, int width, int height, Frame frame);
    }

    public static final class Frame {
        public final String title;
        public final String message;
        public final boolean preparingSpawn;
        public final int percent;

        Frame(String title, String message, boolean preparingSpawn, int percent) {
            this.title = title;
            this.message = message;
            this.preparingSpawn = preparingSpawn;
            this.percent = percent;
        }
    }

    private static final Map<LoadingRevision, Drawer> DRAWERS = new EnumMap<LoadingRevision, Drawer>(LoadingRevision.class);

    static {
        DRAWERS.put(LoadingRevision.TEXT_1_13, LoadingScreens::drawText113);
        DRAWERS.put(LoadingRevision.GRID_1_14, LoadingScreens::drawGrid114);
        DRAWERS.put(LoadingRevision.DATA_1_16, LoadingScreens::drawData116);
    }

    private LoadingScreens() {
    }

    public static synchronized void register(LoadingRevision revision, Drawer drawer) {
        DRAWERS.put(revision, drawer);
    }

    static synchronized Drawer drawer(LoadingRevision revision) {
        for (int i = revision.ordinal(); i > 0; i--) {
            Drawer d = DRAWERS.get(LoadingRevision.values()[i]);
            if (d != null) {
                return d;
            }
        }
        return null;
    }

    static Frame frame(String title, String message) {
        return new Frame(title, message, SpawnProgress.showsGrid(), SpawnProgress.percent());
    }

    // ---- 1.13 ----

    static void drawText113(Minecraft mc, int width, int height, Frame frame) {
        drawDirt(width, height);
        String message = frame.preparingSpawn ? I18n.format("menu.preparingSpawn", MathHelper.clamp(frame.percent, 0, 100)) : frame.message;
        FontRenderer font = mc.fontRenderer;
        GlStateManager.enableBlend();
        GlStateManager.tryBlendFuncSeparate(GlStateManager.SourceFactor.SRC_ALPHA, GlStateManager.DestFactor.ONE_MINUS_SRC_ALPHA,
                GlStateManager.SourceFactor.ONE, GlStateManager.DestFactor.ZERO);
        font.drawStringWithShadow(frame.title, (width - font.getStringWidth(frame.title)) / 2.0F, height / 2 - 4 - 16, 0xFFFFFF);
        font.drawStringWithShadow(message, (width - font.getStringWidth(message)) / 2.0F, height / 2 - 4 + 8, 0xFFFFFF);
    }

    // ---- 1.14 ----

    static void drawGrid114(Minecraft mc, int width, int height, Frame frame) {
        drawDirt(width, height);
        String percent = MathHelper.clamp(frame.percent, 0, 100) + "%";
        int x = width / 2;
        int y = height / 2;
        drawGrid(x, y + 30, 2, 0);
        mc.fontRenderer.drawStringWithShadow(percent, x - mc.fontRenderer.getStringWidth(percent) / 2.0F, y - 9 / 2 - 30, 0xFFFFFF);
        WorldLoadingScreen.gridFrames++;
    }

    public static void drawGrid(int centerX, int centerY, int scale, int spacing) {
        int cell = scale + spacing;
        int side = SpawnProgress.GRID_RADIUS * 2 + 1;
        int total = side * cell - spacing;
        int x0 = centerX - total / 2;
        int y0 = centerY - total / 2;
        GlStateManager.disableTexture2D();
        GlStateManager.enableBlend();
        GlStateManager.tryBlendFuncSeparate(GlStateManager.SourceFactor.SRC_ALPHA, GlStateManager.DestFactor.ONE_MINUS_SRC_ALPHA,
                GlStateManager.SourceFactor.ONE, GlStateManager.DestFactor.ZERO);
        Tessellator tessellator = Tessellator.getInstance();
        BufferBuilder buffer = tessellator.getBuffer();
        buffer.begin(7, DefaultVertexFormats.POSITION_COLOR);
        for (int gx = 0; gx < side; gx++) {
            for (int gz = 0; gz < side; gz++) {
                int argb = LoadingStatus.argb(SpawnProgress.status(gx - SpawnProgress.GRID_RADIUS, gz - SpawnProgress.GRID_RADIUS));
                int r = argb >> 16 & 255;
                int g = argb >> 8 & 255;
                int b = argb & 255;
                int left = x0 + gx * cell;
                int top = y0 + gz * cell;
                buffer.pos(left, top + scale, 0.0D).color(r, g, b, 255).endVertex();
                buffer.pos(left + scale, top + scale, 0.0D).color(r, g, b, 255).endVertex();
                buffer.pos(left + scale, top, 0.0D).color(r, g, b, 255).endVertex();
                buffer.pos(left, top, 0.0D).color(r, g, b, 255).endVertex();
            }
        }
        tessellator.draw();
        GlStateManager.enableTexture2D();
        GlStateManager.disableBlend();
    }

    // ---- 1.16 ----

    static void drawData116(Minecraft mc, int width, int height, Frame frame) {
        if (frame.preparingSpawn) {
            drawGrid114(mc, width, height, frame);
            return;
        }
        drawDirt(width, height);
        String text = I18n.format("selectWorld.data_read");
        mc.fontRenderer.drawStringWithShadow(text, width / 2 - mc.fontRenderer.getStringWidth(text) / 2.0F, 70, 0xFFFFFF);
        WorldLoadingScreen.dataFrames++;
    }

    public static void drawDirt(int width, int height) {
        Tessellator tessellator = Tessellator.getInstance();
        BufferBuilder buffer = tessellator.getBuffer();
        Minecraft.getMinecraft().getTextureManager().bindTexture(Gui.OPTIONS_BACKGROUND);
        GlStateManager.color(1.0F, 1.0F, 1.0F, 1.0F);
        buffer.begin(7, DefaultVertexFormats.POSITION_TEX_COLOR);
        buffer.pos(0.0D, height, 0.0D).tex(0.0D, height / 32.0F).color(64, 64, 64, 255).endVertex();
        buffer.pos(width, height, 0.0D).tex(width / 32.0F, height / 32.0F).color(64, 64, 64, 255).endVertex();
        buffer.pos(width, 0.0D, 0.0D).tex(width / 32.0F, 0.0D).color(64, 64, 64, 255).endVertex();
        buffer.pos(0.0D, 0.0D, 0.0D).tex(0.0D, 0.0D).color(64, 64, 64, 255).endVertex();
        tessellator.draw();
    }
}
