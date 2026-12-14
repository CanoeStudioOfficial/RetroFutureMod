package com.canoestudio.retrofuturecore.render.client;

import com.canoestudio.retrofuturecore.RetroFutureCore;
import com.canoestudio.retrofuturecore.presentation.Presentation;

import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.RenderHelper;
import net.minecraft.client.renderer.texture.TextureMap;
import net.minecraft.entity.Entity;
import net.minecraft.util.BlockRenderLayer;
import net.minecraftforge.client.event.RenderWorldLastEvent;
import net.minecraftforge.fml.common.eventhandler.EventPriority;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.relauncher.ReflectionHelper;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;
import org.lwjgl.opengl.GL11;

import java.lang.reflect.Method;

@SideOnly(Side.CLIENT)
public final class ImprovedTransparency {

    public static volatile int frames;

    private static Method renderRainSnow;
    private static boolean broken;

    public static boolean active(Minecraft mc, float partialTicks) {
        return !broken && Presentation.IMPROVED_TRANSPARENCY.isShown() && Presentation.IMPROVED_TRANSPARENCY.get() && mc.world != null
                && mc.getRenderViewEntity() != null && mc.world.getRainStrength(partialTicks) > 0.0F;
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public void onRenderLast(RenderWorldLastEvent event) {
        Minecraft mc = Minecraft.getMinecraft();
        float partialTicks = event.getPartialTicks();
        if (!active(mc, partialTicks)) {
            return;
        }
        try {
            draw(mc, partialTicks);
            frames++;
        } catch (Exception e) {
            broken = true;
            RetroFutureCore.LOGGER.error("Improved Transparency: the second weather pass failed; 1.12.2's drawing from here on", e);
        }
    }

    private static void draw(Minecraft mc, float partialTicks) throws Exception {
        Entity viewer = mc.getRenderViewEntity();
        // 1. The translucent layer's depth, nothing else.
        GlStateManager.enableDepth();
        GlStateManager.depthFunc(GL11.GL_LEQUAL);
        GlStateManager.depthMask(true);
        GlStateManager.colorMask(false, false, false, false);
        GlStateManager.disableBlend();
        GlStateManager.enableAlpha();
        GlStateManager.alphaFunc(GL11.GL_GREATER, 0.1F);
        RenderHelper.disableStandardItemLighting();
        mc.getTextureManager().bindTexture(TextureMap.LOCATION_BLOCKS_TEXTURE);
        mc.renderGlobal.renderBlockLayer(BlockRenderLayer.TRANSLUCENT, partialTicks, 2, viewer);
        GlStateManager.colorMask(true, true, true, true);
        // 2. Rain and snow again, as renderWorldPass draws them (fog on, depth not written).
        GlStateManager.enableFog();
        GlStateManager.depthMask(false);
        GlStateManager.enableCull();
        rainSnow().invoke(mc.entityRenderer, partialTicks);
        GlStateManager.depthMask(true);
        GlStateManager.disableFog();
        GlStateManager.disableBlend();
        GlStateManager.alphaFunc(GL11.GL_GREATER, 0.1F);
    }

    private static Method rainSnow() {
        if (renderRainSnow == null) {
            renderRainSnow = ReflectionHelper.findMethod(net.minecraft.client.renderer.EntityRenderer.class, "renderRainSnow", "func_78474_d", float.class);
        }
        return renderRainSnow;
    }
}
