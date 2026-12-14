package com.canoestudio.retrofuturecore.presentation.versions.client;

import com.canoestudio.retrofuturecore.presentation.LegacyCopies;
import com.canoestudio.retrofuturecore.presentation.LookArea;
import com.canoestudio.retrofuturecore.presentation.Presentation;
import com.canoestudio.retrofuturecore.presentation.versions.Look120;
import com.canoestudio.retrofuturecore.presentation.versions.Look120.Reason;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiDownloadTerrain;
import net.minecraft.client.gui.GuiScreen;
import net.minecraft.client.renderer.BufferBuilder;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.Tessellator;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.client.renderer.texture.TextureMap;
import net.minecraft.client.renderer.vertex.DefaultVertexFormats;
import net.minecraft.client.resources.I18n;
import net.minecraft.init.Blocks;
import net.minecraft.util.ResourceLocation;
import net.minecraftforge.client.event.GuiOpenEvent;
import net.minecraftforge.client.event.GuiScreenEvent;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.gameevent.TickEvent;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;

@SideOnly(Side.CLIENT)
public final class DimensionScreen1205 {

    static final String TRAILS_COPY = "com.canoestudio.retrofuturetrailsandtales.lookfeel.client.DimensionScreen";

    private static final ResourceLocation END_SKY = new ResourceLocation("retrofuturecore", "look/1.20.5/textures/environment/end_sky.png");
    private static final ResourceLocation END_PORTAL = new ResourceLocation("retrofuturecore", "look/1.20.5/textures/entity/end_portal.png");
    static final int LAYERS = 15;
    private static final float[][] COLORS = {
            {0.022087F, 0.098399F, 0.110818F}, {0.011892F, 0.095924F, 0.089485F}, {0.027636F, 0.101689F, 0.100326F},
            {0.046564F, 0.109883F, 0.114838F}, {0.064901F, 0.117696F, 0.097189F}, {0.063761F, 0.086895F, 0.123646F},
            {0.084817F, 0.111994F, 0.166380F}, {0.097489F, 0.154120F, 0.091064F}, {0.106152F, 0.131144F, 0.195191F},
            {0.097721F, 0.110188F, 0.187229F}, {0.133516F, 0.138278F, 0.148582F}, {0.070006F, 0.243332F, 0.235792F},
            {0.196766F, 0.142899F, 0.214696F}, {0.047281F, 0.315338F, 0.321970F}, {0.204675F, 0.390010F, 0.302066F},
            {0.080955F, 0.314821F, 0.661491F}};

    private static Integer lastDimension;
    public static volatile Reason reason = Reason.OTHER;
    public static volatile Reason lastReason;
    public static volatile int framesDrawn;

    @SubscribeEvent
    public void onTick(TickEvent.ClientTickEvent event) {
        Minecraft mc = Minecraft.getMinecraft();
        if (event.phase == TickEvent.Phase.END && mc.player != null && !(mc.currentScreen instanceof GuiDownloadTerrain)) {
            lastDimension = mc.player.dimension;
        }
    }

    @SubscribeEvent
    public void onOpen(GuiOpenEvent event) {
        if (!(event.getGui() instanceof GuiDownloadTerrain)) {
            return;
        }
        Minecraft mc = Minecraft.getMinecraft();
        Integer from = lastDimension;
        int to = mc.player != null ? mc.player.dimension : 0;
        boolean dead = mc.player != null && (mc.player.isDead || mc.player.getHealth() <= 0.0F);
        reason = Look120.dimensionReason(dead, from, to);
        lastReason = reason;
    }

    static boolean active() {
        return Presentation.isAtLeast(LookArea.LOADING, "1.20.5") && LegacyCopies.coreRuns(TRAILS_COPY);
    }

    @SubscribeEvent
    public void onDraw(GuiScreenEvent.DrawScreenEvent.Pre event) {
        GuiScreen gui = event.getGui();
        if (!(gui instanceof GuiDownloadTerrain) || reason == Reason.OTHER || !active()) {
            return;
        }
        event.setCanceled(true);
        Minecraft mc = Minecraft.getMinecraft();
        if (reason == Reason.NETHER_PORTAL) {
            drawNetherPortal(mc, gui.width, gui.height);
        } else {
            drawEndPortal(mc, gui.width, gui.height, event.getRenderPartialTicks());
        }
        gui.drawCenteredString(mc.fontRenderer, I18n.format("multiplayer.downloadingTerrain"), gui.width / 2, gui.height / 2 - 50, 0xFFFFFF);
        framesDrawn++;
    }

    static void drawNetherPortal(Minecraft mc, int width, int height) {
        TextureAtlasSprite sprite = mc.getBlockRendererDispatcher().getBlockModelShapes().getTexture(Blocks.PORTAL.getDefaultState());
        mc.getTextureManager().bindTexture(TextureMap.LOCATION_BLOCKS_TEXTURE);
        GlStateManager.color(1.0F, 1.0F, 1.0F, 1.0F);
        GlStateManager.disableBlend();
        Tessellator t = Tessellator.getInstance();
        BufferBuilder b = t.getBuffer();
        b.begin(7, DefaultVertexFormats.POSITION_TEX);
        b.pos(0, height, -90).tex(sprite.getMinU(), sprite.getMaxV()).endVertex();
        b.pos(width, height, -90).tex(sprite.getMaxU(), sprite.getMaxV()).endVertex();
        b.pos(width, 0, -90).tex(sprite.getMaxU(), sprite.getMinV()).endVertex();
        b.pos(0, 0, -90).tex(sprite.getMinU(), sprite.getMinV()).endVertex();
        t.draw();
    }

    static float gameTime(Minecraft mc, float partialTicks) {
        long time = mc.world != null ? mc.world.getTotalWorldTime() : 0L;
        return ((float) (time % 24000L) + partialTicks) / 24000.0F;
    }

    static float[] layerUv(int layer, float time, float u, float v) {
        float l = layer;
        double angle = Math.toRadians((l * l * 4321.0F + l * 9.0F) * 2.0F);
        float c = (float) Math.cos(angle);
        float s = (float) Math.sin(angle);
        float k = (4.5F - l / 4.0F) * 2.0F;
        float x = k * (c * u - s * v);
        float y = k * (s * u + c * v);
        x += 17.0F / l;
        y += (2.0F + l / 1.5F) * (time * 1.5F);
        return new float[] {0.5F * x + 0.25F, 0.5F * y + 0.25F};
    }

    static void drawEndPortal(Minecraft mc, int width, int height, float partialTicks) {
        float time = gameTime(mc, partialTicks);
        GlStateManager.disableAlpha();
        GlStateManager.disableBlend();
        mc.getTextureManager().bindTexture(END_SKY);
        quad(width, height, 0, time, COLORS[0]);
        GlStateManager.enableBlend();
        GlStateManager.blendFunc(GlStateManager.SourceFactor.ONE, GlStateManager.DestFactor.ONE);
        mc.getTextureManager().bindTexture(END_PORTAL);
        for (int i = 0; i < LAYERS; i++) {
            quad(width, height, i + 1, time, COLORS[i]);
        }
        GlStateManager.tryBlendFuncSeparate(GlStateManager.SourceFactor.SRC_ALPHA, GlStateManager.DestFactor.ONE_MINUS_SRC_ALPHA,
                GlStateManager.SourceFactor.ONE, GlStateManager.DestFactor.ZERO);
        GlStateManager.disableBlend();
        GlStateManager.enableAlpha();
        GlStateManager.color(1.0F, 1.0F, 1.0F, 1.0F);
    }

    private static void quad(int width, int height, int layer, float time, float[] color) {
        float[][] corners = {{0, 0}, {1, 0}, {1, 1}, {0, 1}};
        double[][] at = {{0, height}, {width, height}, {width, 0}, {0, 0}};
        Tessellator t = Tessellator.getInstance();
        BufferBuilder b = t.getBuffer();
        b.begin(7, DefaultVertexFormats.POSITION_TEX_COLOR);
        for (int i = 0; i < 4; i++) {
            float[] uv = layer == 0 ? corners[i] : layerUv(layer, time, corners[i][0], corners[i][1]);
            b.pos(at[i][0], at[i][1], -90).tex(uv[0], uv[1]).color(color[0], color[1], color[2], 1.0F).endVertex();
        }
        t.draw();
    }
}
