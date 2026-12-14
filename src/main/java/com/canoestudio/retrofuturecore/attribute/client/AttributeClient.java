package com.canoestudio.retrofuturecore.attribute.client;

import com.canoestudio.retrofuturecore.attribute.CoreAttributes;

import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.entity.EntityLivingBase;
import net.minecraftforge.client.event.RenderLivingEvent;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.fml.common.eventhandler.EventPriority;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;

import java.util.ArrayDeque;
import java.util.Deque;

@SideOnly(Side.CLIENT)
public final class AttributeClient {

    private static final Deque<double[]> DRAWING = new ArrayDeque<double[]>();
    private static final double[] NONE = new double[0];

    private AttributeClient() {
    }

    public static void preInit() {
        MinecraftForge.EVENT_BUS.register(new AttributeClient());
    }

    private static void scaleAbout(double[] d) {
        GlStateManager.translate(d[1], d[2], d[3]);
        GlStateManager.scale(d[0], d[0], d[0]);
        GlStateManager.translate(-d[1], -d[2], -d[3]);
    }

    // Last, and only when nothing cancelled the drawing: Post comes only for a Pre that went through.
    @SubscribeEvent(priority = EventPriority.LOWEST)
    public void preRender(RenderLivingEvent.Pre<EntityLivingBase> event) {
        float scale = CoreAttributes.scale(event.getEntity());
        if (scale == 1.0F || !Minecraft.getMinecraft().getRenderManager().isRenderShadow()) {
            DRAWING.push(NONE); // inventory previews draw with shadows off
            return;
        }
        double[] d = {scale, event.getX(), event.getY(), event.getZ()};
        DRAWING.push(d);
        GlStateManager.pushMatrix();
        scaleAbout(d);
    }

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public void postRender(RenderLivingEvent.Post<EntityLivingBase> event) {
        double[] d = DRAWING.poll();
        if (d != null && d != NONE) {
            GlStateManager.popMatrix();
        }
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public void preName(RenderLivingEvent.Specials.Pre<EntityLivingBase> event) {
        double[] d = DRAWING.peek();
        if (d != null && d != NONE) {
            GlStateManager.popMatrix();
        }
    }

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public void postName(RenderLivingEvent.Specials.Post<EntityLivingBase> event) {
        double[] d = DRAWING.peek();
        if (d != null && d != NONE) {
            GlStateManager.pushMatrix();
            scaleAbout(d);
        }
    }

    // -- patch hooks ---------------------------------------------------------------------------------------------

    public static double sneakingSpeed(double vanilla) {
        Minecraft mc = Minecraft.getMinecraft();
        return mc.player == null ? vanilla : CoreAttributes.value(mc.player, CoreAttributes.SNEAKING_SPEED);
    }

    public static double entityReach(double vanilla) {
        Minecraft mc = Minecraft.getMinecraft();
        return mc.player == null ? vanilla : CoreAttributes.value(mc.player, CoreAttributes.ENTITY_INTERACTION_RANGE);
    }

    public static boolean extendedReach(boolean vanilla) {
        Minecraft mc = Minecraft.getMinecraft();
        if (vanilla || mc.player == null || mc.playerController == null) {
            return vanilla;
        }
        return entityReach(3.0D) > mc.playerController.getBlockReachDistance();
    }
}
