package com.canoestudio.retrofuturenetherupdate.client;

import com.canoestudio.retrofuturenetherupdate.RetroFutureNetherUpdate;
import com.canoestudio.retrofuturenetherupdate.common.Content;

import net.minecraft.block.Block;
import net.minecraft.block.state.IBlockState;
import net.minecraft.client.renderer.block.model.ModelResourceLocation;
import net.minecraft.client.renderer.block.statemap.StateMap;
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
        com.canoestudio.retrofuturenetherupdate.blocks.client.BlocksClient.init();
        com.canoestudio.retrofuturenetherupdate.soul.client.SoulClient.init();
        com.canoestudio.retrofuturenetherupdate.hoglin.client.HoglinClient.init();
        com.canoestudio.retrofuturenetherupdate.strider.client.StriderClient.init();
        com.canoestudio.retrofuturenetherupdate.fungus.client.FungusClient.init();
        com.canoestudio.retrofuturenetherupdate.changes.client.ChangesClient.init();
        com.canoestudio.retrofuturenetherupdate.mobs.client.MobsClient.init();
        com.canoestudio.retrofuturenetherupdate.biome.client.BiomeClient.init();
        com.canoestudio.retrofuturenetherupdate.owned.client.CrossbowClient.init();
        com.canoestudio.retrofuturenetherupdate.piglin.client.PiglinClient.init();
        com.canoestudio.retrofuturenetherupdate.music.client.MusicClient.init();
        com.canoestudio.retrofuturenetherupdate.compat.ExtraGolemsCompat.initClient();
        // `runClient -Pselftest=client`: stream Lf's title-screen check, reached by name (a release jar has no test classes).
        String selftest = System.getProperty(RetroFutureNetherUpdate.MOD_ID + ".selftest");
        if (selftest != null && selftest.contains("client")) {
            try {
                Class.forName("com.canoestudio.retrofuturenetherupdate.selftest.ClientLookFeelTest").getMethod("register").invoke(null);
            } catch (ReflectiveOperationException e) {
                RetroFutureNetherUpdate.LOGGER.error("CLIENT SELFTEST DONE pass=0 fail=1: the test classes are not in this build", e);
            }
        }
        // `runClient -Pselftest=babyrender`: 26.1's baby models drawn in a flat world, with screenshots.
        if (selftest != null && selftest.contains("babyrender")) {
            try {
                Class.forName("com.canoestudio.retrofuturenetherupdate.selftest.ClientBabyRenderTest").getMethod("register").invoke(null);
            } catch (ReflectiveOperationException e) {
                RetroFutureNetherUpdate.LOGGER.error("BABYRENDER DONE pass=0 fail=1: the test classes are not in this build", e);
            }
        }
    }

    @SubscribeEvent
    public void registerModels(ModelRegistryEvent event) {
        for (Map.Entry<Item, Map<Integer, String>> entry : Content.itemModels().entrySet()) {
            for (Map.Entry<Integer, String> meta : entry.getValue().entrySet()) {
                ModelLoader.setCustomModelResourceLocation(entry.getKey(), meta.getKey(),
                        new ModelResourceLocation(RetroFutureNetherUpdate.MOD_ID + ":" + meta.getValue(), "inventory"));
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
        for (Map.Entry<Block, String[]> entry : Content.ignoredProperties().entrySet()) {
            StateMap.Builder builder = new StateMap.Builder();
            for (String name : entry.getValue()) {
                builder.ignore(entry.getKey().getBlockState().getProperty(name));
            }
            ModelLoader.setCustomStateMapper(entry.getKey(), builder.build());
        }
    }
}
