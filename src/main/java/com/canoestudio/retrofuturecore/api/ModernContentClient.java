package com.canoestudio.retrofuturecore.api;

import net.minecraft.util.EnumParticleTypes;

import net.minecraft.client.particle.IParticleFactory;

import net.minecraft.client.Minecraft;

import com.canoestudio.retrofuturecore.RetroFutureCore;

import net.minecraft.block.Block;
import net.minecraft.block.properties.IProperty;
import net.minecraft.block.state.IBlockState;
import net.minecraft.client.renderer.block.model.ModelResourceLocation;
import net.minecraft.client.renderer.block.statemap.StateMap;
import net.minecraft.client.renderer.block.statemap.StateMapperBase;
import net.minecraft.item.Item;
import net.minecraft.util.ResourceLocation;
import net.minecraftforge.client.event.ModelRegistryEvent;
import net.minecraftforge.client.model.ModelLoader;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;

import java.util.Map;

/**
 * The client half of {@link ModernContent}: an item model for every request in {@link ModernContent#itemModels()},
 * and the state mappers for {@link ModernContent#ignoredProperties()} and {@link ModernContent#multipartBlocks()}.
 * Subscribed on the client only, so a dedicated server never meets a client type.
 */
@SideOnly(Side.CLIENT)
@Mod.EventBusSubscriber(modid = RetroFutureCore.MOD_ID, value = Side.CLIENT)
public final class ModernContentClient {

    private ModernContentClient() {
    }

    @SubscribeEvent
    public static void registerModels(ModelRegistryEvent event) {
        for (Map.Entry<Item, Map<Integer, ResourceLocation>> entry : ModernContent.itemModels().entrySet()) {
            for (Map.Entry<Integer, ResourceLocation> meta : entry.getValue().entrySet()) {
                ModelLoader.setCustomModelResourceLocation(entry.getKey(), meta.getKey().intValue(),
                        new ModelResourceLocation(meta.getValue().toString(), "inventory"));
            }
        }
        for (Map.Entry<Block, IProperty<?>[]> entry : ModernContent.ignoredProperties().entrySet()) {
            ModelLoader.setCustomStateMapper(entry.getKey(), new StateMap.Builder().ignore(entry.getValue()).build());
        }
        for (final Block block : ModernContent.multipartBlocks()) {
            final ModelResourceLocation one = new ModelResourceLocation(block.getRegistryName(), "multipart");
            ModelLoader.setCustomStateMapper(block, new StateMapperBase() {
                @Override
                protected ModelResourceLocation getModelResourceLocation(IBlockState state) {
                    return one;
                }
            });
        }
    }

    /**
     * Registers a client particle factory for a vanilla particle type (1.12.2 has no registry for new particle
     * types; custom particle types are added by resource packs, not by API).
     */
    public static void particle(EnumParticleTypes type, IParticleFactory factory) {
        Minecraft.getMinecraft().effectRenderer.registerParticle(type.getParticleID(), factory);
    }
}
