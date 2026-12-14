package com.canoestudio.retrofuturelushcave.powdersnow.client;

import com.canoestudio.retrofuturelushcave.RetroFutureLushCave;
import com.canoestudio.retrofuturelushcave.powdersnow.BlockPowderSnow;
import com.canoestudio.retrofuturelushcave.powdersnow.Freezing;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.ScaledResolution;
import net.minecraft.client.renderer.BufferBuilder;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.Tessellator;
import net.minecraft.client.renderer.vertex.DefaultVertexFormats;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.math.MathHelper;
import net.minecraftforge.client.event.EntityViewRenderEvent;
import net.minecraftforge.client.event.RenderGameOverlayEvent;
import net.minecraftforge.client.event.RenderLivingEvent;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;

public final class PowderSnowClient {


    private float shake;

    private PowderSnowClient() {
    }

    public static void init() {
        MinecraftForge.EVENT_BUS.register(new PowderSnowClient());
    }

    public static void receive(final int entityId, final int ticks, final int flags) {
        final Minecraft mc = Minecraft.getMinecraft();
        mc.addScheduledTask(new Runnable() {
            @Override
            public void run() {
                if (mc.world != null) {
                    Entity entity = mc.world.getEntityByID(entityId);
                    if (entity != null) {
                        Freezing.received(entity, ticks, flags);
                    }
                }
            }
        });
    }

    @SubscribeEvent
    public void fogColor(EntityViewRenderEvent.FogColors event) {
        if (event.getState().getBlock() instanceof BlockPowderSnow) {
            event.setRed(0.623F);
            event.setGreen(0.734F);
            event.setBlue(0.785F);
        }
    }

    @SubscribeEvent
    public void fogDensity(EntityViewRenderEvent.FogDensity event) {
        if (event.getState().getBlock() instanceof BlockPowderSnow) {
            GlStateManager.setFog(GlStateManager.FogMode.LINEAR);
            GlStateManager.setFogStart(0.0F);
            GlStateManager.setFogEnd(2.0F);
            event.setDensity(1.0F);
            event.setCanceled(true);
        }
    }

    @SubscribeEvent
    public void shakeStart(RenderLivingEvent.Pre<EntityLivingBase> event) {
        EntityLivingBase e = event.getEntity();
        this.shake = 0.0F;
        // A frozen mob shakes through Backport Core (freeze.client.FreezeClient); a skeleton turning into a stray here.
        if (Freezing.converting(e) && !Freezing.fullyFrozen(e)) {
            this.shake = (float) (MathHelper.cos(e.ticksExisted * 3.25F) * Math.PI * 0.4D);
            e.renderYawOffset += this.shake;
            e.prevRenderYawOffset += this.shake;
        }
    }

    @SubscribeEvent
    public void shakeEnd(RenderLivingEvent.Post<EntityLivingBase> event) {
        if (this.shake != 0.0F) {
            EntityLivingBase e = event.getEntity();
            e.renderYawOffset -= this.shake;
            e.prevRenderYawOffset -= this.shake;
            this.shake = 0.0F;
        }
    }
}
