package com.canoestudio.retrofuturetrickytrials.decor.client;

import com.canoestudio.retrofuturetrickytrials.RetroFutureTrickyTrials;
import com.canoestudio.retrofuturetrickytrials.decor.EntityModernPainting;
import com.canoestudio.retrofuturetrickytrials.decor.PaintingNames;

import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.EntityRenderer;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.OpenGlHelper;
import net.minecraft.client.renderer.entity.RenderManager;
import net.minecraft.entity.Entity;
import net.minecraft.entity.item.EntityPainting;
import net.minecraft.util.math.RayTraceResult;
import net.minecraftforge.client.event.RenderWorldLastEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.relauncher.Side;

import javax.annotation.Nullable;

@Mod.EventBusSubscriber(modid = RetroFutureTrickyTrials.MOD_ID, value = Side.CLIENT)
public final class PaintingNameplate {

    public static final double DISTANCE = 64.0D;

    public static volatile String lastDrawn;
    public static volatile int drawnCount;

    private PaintingNameplate() {
    }

    @Nullable
    public static Entity shown(Minecraft mc) {
        if (!PaintingNames.since263() || mc.world == null) {
            return null;
        }
        RayTraceResult hit = mc.objectMouseOver;
        Entity viewer = mc.getRenderViewEntity();
        if (hit == null || hit.typeOfHit != RayTraceResult.Type.ENTITY || viewer == null) {
            return null;
        }
        return shows(hit.entityHit, viewer) ? hit.entityHit : null;
    }

    public static boolean shows(@Nullable Entity entity, Entity viewer) {
        return (entity instanceof EntityPainting || entity instanceof EntityModernPainting) && !entity.isDead
                && entity.hasCustomName() && !entity.getAlwaysRenderNameTagForRender()
                && entity.getDistanceSq(viewer) < DISTANCE * DISTANCE;
    }

    @SubscribeEvent
    public static void render(RenderWorldLastEvent event) {
        Minecraft mc = Minecraft.getMinecraft();
        Entity painting = shown(mc);
        if (painting == null) {
            return;
        }
        RenderManager rm = mc.getRenderManager();
        if (rm.options == null) {
            return;
        }
        String name = painting.getDisplayName().getFormattedText();
        double x = painting.posX - rm.viewerPosX;
        double y = painting.posY - rm.viewerPosY;
        double z = painting.posZ - rm.viewerPosZ;
        // RenderManager.renderEntity lights an entity with its own brightness, and so its nameplate.
        mc.entityRenderer.enableLightmap();
        int light = painting.getBrightnessForRender();
        OpenGlHelper.setLightmapTextureCoords(OpenGlHelper.lightmapTexUnit, light % 65536, light / 65536);
        GlStateManager.color(1.0F, 1.0F, 1.0F, 1.0F);
        EntityRenderer.drawNameplate(mc.fontRenderer, name, (float) x, (float) y + painting.height + 0.5F, (float) z, 0,
                rm.playerViewY, rm.playerViewX, rm.options.thirdPersonView == 2, false);
        mc.entityRenderer.disableLightmap();
        lastDrawn = name;
        drawnCount++;
    }
}
