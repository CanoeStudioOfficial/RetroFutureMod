package com.canoestudio.retrofuturetrailsandtales.client;

import com.canoestudio.retrofuturecore.wood.client.WoodSignRenderer;
import com.canoestudio.retrofuturetrailsandtales.RetroFutureTrailsAndTales;
import com.canoestudio.retrofuturetrailsandtales.common.Content;
import com.canoestudio.retrofuturetrailsandtales.common.wood.SignTile;

import net.minecraft.block.Block;
import net.minecraft.block.state.IBlockState;
import net.minecraft.client.renderer.block.model.ModelResourceLocation;
import net.minecraft.client.renderer.block.statemap.StateMapperBase;
import net.minecraft.item.Item;
import net.minecraftforge.client.event.ModelRegistryEvent;
import net.minecraftforge.client.model.ModelLoader;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;

import java.util.Map;

public final class ClientSetup {

    private ClientSetup() {
    }

    public static void init() {
        MinecraftForge.EVENT_BUS.register(new ClientSetup());
        net.minecraftforge.fml.client.registry.ClientRegistry.bindTileEntitySpecialRenderer(
                SignTile.class,
                new WoodSignRenderer());
        // Streams add their client init calls below, one line each.
        com.canoestudio.retrofuturetrailsandtales.cherry.client.CherryClient.init();
        com.canoestudio.retrofuturetrailsandtales.effectparticles.client.EffectParticlesClient.init();
        net.minecraftforge.fml.client.registry.ClientRegistry.bindTileEntitySpecialRenderer(
                com.canoestudio.retrofuturetrailsandtales.hangingsign.TileHangingSign.class,
                new com.canoestudio.retrofuturetrailsandtales.hangingsign.client.HangingSignRenderer());
        com.canoestudio.retrofuturetrailsandtales.archaeology.client.ArchaeologyClient.init();
        com.canoestudio.retrofuturetrailsandtales.sniffer.client.SnifferClient.init();
        com.canoestudio.retrofuturetrailsandtales.armadillo.client.ArmadilloClient.init();
        com.canoestudio.retrofuturetrailsandtales.camel.client.CamelClient.init();
        com.canoestudio.retrofuturetrailsandtales.wolf.client.WolfClient.init();
        com.canoestudio.retrofuturetrailsandtales.lookfeel.client.LookClient.init();
        com.canoestudio.retrofuturetrailsandtales.heads.client.HeadsClient.init();
        com.canoestudio.retrofuturetrailsandtales.sign.client.SignClient.init();
        com.canoestudio.retrofuturetrailsandtales.smithing.client.SmithingClient.init();
        com.canoestudio.retrofuturetrailsandtales.music.client.BiomeMusicClient.init();
        com.canoestudio.retrofuturetrailsandtales.lookfeel.client.BrushPose.register();
        com.canoestudio.retrofuturetrailsandtales.presentation1205.client.Presentation1205Client.init();
        com.canoestudio.retrofuturetrailsandtales.mechanics.client.MechanicsClient.init();
    }

    public static void postInit() {
        com.canoestudio.retrofuturetrailsandtales.sign.client.SignClient.postInit();
    }

    @SubscribeEvent
    public void registerModels(ModelRegistryEvent event) {
        for (Map.Entry<Item, Map<Integer, String>> entry : Content.itemModels().entrySet()) {
            for (Map.Entry<Integer, String> meta : entry.getValue().entrySet()) {
                ModelLoader.setCustomModelResourceLocation(entry.getKey(), meta.getKey(),
                        new ModelResourceLocation(RetroFutureTrailsAndTales.MOD_ID + ":" + meta.getValue(), "inventory"));
            }
        }
        for (final Block block : Content.multipartBlocks()) {
            final ModelResourceLocation one = new ModelResourceLocation(block.getRegistryName(), "multipart");
            ModelLoader.setCustomStateMapper(block, new StateMapperBase() {
                @Override
                protected ModelResourceLocation getModelResourceLocation(IBlockState state) {
                    return one;
                }
            });
        }
    }
}
