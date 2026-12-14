package com.canoestudio.retrofuturenetherupdate.changes.client;

import com.canoestudio.retrofuturenetherupdate.ModConfig;
import com.canoestudio.retrofuturenetherupdate.changes.LavaVision;

import net.minecraft.block.material.Material;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.MobEffects;
import net.minecraftforge.client.event.EntityViewRenderEvent;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import org.lwjgl.opengl.GLContext;

public final class ChangesClient {

    private ChangesClient() {
    }

    public static void init() {
        MinecraftForge.EVENT_BUS.register(new ChangesClient());
        MinecraftForge.EVENT_BUS.register(new CaveMood());
    }

    @SubscribeEvent
    public void colors(net.minecraftforge.client.event.ColorHandlerEvent.Block event) {
        final net.minecraft.block.Block dot = com.canoestudio.retrofuturenetherupdate.changes.RedstoneDot.block();
        if (dot != null) {
            event.getBlockColors().registerBlockColorHandler(new net.minecraft.client.renderer.color.IBlockColor() {
                @Override
                public int colorMultiplier(net.minecraft.block.state.IBlockState state, net.minecraft.world.IBlockAccess world,
                        net.minecraft.util.math.BlockPos pos, int tint) {
                    return net.minecraft.block.BlockRedstoneWire.colorMultiplier(state.getValue(net.minecraft.block.BlockRedstoneWire.POWER));
                }
            }, dot);
        }
    }

    @SubscribeEvent
    public void fog(EntityViewRenderEvent.FogDensity event) {
        if (!ModConfig.changes.enabled || !ModConfig.changes.lavaFog || event.getState().getMaterial() != Material.LAVA) {
            return;
        }
        Entity entity = event.getEntity();
        boolean spectator = entity instanceof EntityPlayer && ((EntityPlayer) entity).isSpectator();
        boolean fireResistant = entity instanceof EntityLivingBase && ((EntityLivingBase) entity).isPotionActive(MobEffects.FIRE_RESISTANCE);
        float renderDistance = Minecraft.getMinecraft().gameSettings.renderDistanceChunks * 16;
        GlStateManager.setFog(GlStateManager.FogMode.LINEAR);
        GlStateManager.setFogStart(LavaVision.start(spectator, fireResistant, renderDistance));
        GlStateManager.setFogEnd(LavaVision.end(spectator, fireResistant, renderDistance));
        if (GLContext.getCapabilities().GL_NV_fog_distance) {
            // Radial fog, as vanilla's own linear fogs ask for.
            GlStateManager.glFogi(34138, 34139);
        }
        // Cancelled, the event's density is applied too; linear fog ignores it.
        event.setCanceled(true);
    }
}
