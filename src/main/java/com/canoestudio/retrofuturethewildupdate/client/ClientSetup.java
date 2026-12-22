package com.canoestudio.retrofuturethewildupdate.client;

import com.canoestudio.retrofuturethewildupdate.RetroFutureWildUpdate;
import com.canoestudio.retrofuturethewildupdate.common.Content;

import net.minecraft.block.Block;
import net.minecraft.block.state.IBlockState;
import net.minecraft.client.renderer.block.model.ModelResourceLocation;
import net.minecraft.client.renderer.block.statemap.StateMap;
import net.minecraft.client.renderer.block.statemap.StateMapperBase;
import net.minecraft.block.properties.IProperty;
import java.util.List;
import net.minecraft.item.Item;
import net.minecraftforge.client.event.ModelRegistryEvent;
import net.minecraftforge.client.model.ModelLoader;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;

import java.util.Map;

/**
 * Client-only setup. A dedicated server never loads this class: the mod class reaches it through a
 * no-argument call, which names no client type.
 *
 * <ul>
 *   <li>A model for every item model request in {@link Content#itemModels()} - by exact name, never by
 *       walking the model registry's keys, which some performance mods bake lazily.</li>
 *   <li>One model name per multipart block ({@link Content#multipart}).</li>
 *   <li>Properties left out of variant names ({@link Content#ignore}).</li>
 * </ul>
 */
public final class ClientSetup {

    private ClientSetup() {
    }

    public static void init() {
        MinecraftForge.EVENT_BUS.register(new ClientSetup());
        clientTest();
        // Entity renderers must be registered in pre-init: one line per stream that has entities.
        com.canoestudio.retrofuturethewildupdate.sculk.client.SculkClient.init();
        com.canoestudio.retrofuturethewildupdate.frog.client.FrogClient.init();
        com.canoestudio.retrofuturethewildupdate.allay.client.AllayClient.init();
        com.canoestudio.retrofuturethewildupdate.items.client.ItemsClient.init();
        com.canoestudio.retrofuturethewildupdate.warden.client.WardenClient.init();
        com.canoestudio.retrofuturethewildupdate.warden.client.DarknessClient.registerWithCore();
        com.canoestudio.retrofuturethewildupdate.changes.client.ChangesClient.init();
        com.canoestudio.retrofuturethewildupdate.changes.client.HurtTiltClient.init();
        com.canoestudio.retrofuturethewildupdate.music.client.BiomeMusicClient.init();
    }

    @SubscribeEvent
    public void registerModels(ModelRegistryEvent event) {
        for (Map.Entry<Item, Map<Integer, String>> entry : Content.itemModels().entrySet()) {
            for (Map.Entry<Integer, String> meta : entry.getValue().entrySet()) {
                ModelLoader.setCustomModelResourceLocation(entry.getKey(), meta.getKey(),
                        new ModelResourceLocation(RetroFutureWildUpdate.MOD_ID + ":" + meta.getValue(), "inventory"));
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
        for (Map.Entry<Block, List<IProperty<?>>> entry : Content.ignoredProperties().entrySet()) {
            if (!Content.multipartBlocks().contains(entry.getKey())) {
                ModelLoader.setCustomStateMapper(entry.getKey(),
                        new StateMap.Builder().ignore(entry.getValue().toArray(new IProperty<?>[0])).build());
            }
        }
    }

    /**
     * A test build's client test, reached by name (a release has no test classes): {@code runClient -Pclienttest=darkness}
     * (or {@code rootscrack}),
     * or a file {@code selftest-darkness} in the game directory (a test instance, whose JVM arguments the launcher keeps).
     */
    private static void clientTest() {
        String test = System.getProperty(com.canoestudio.retrofuturethewildupdate.RetroFutureWildUpdate.MOD_ID + ".clienttest");
        if (test == null && new java.io.File(net.minecraft.client.Minecraft.getMinecraft().gameDir, "selftest-darkness").isFile()) {
            test = "darkness";
        }
        if (test == null && new java.io.File(net.minecraft.client.Minecraft.getMinecraft().gameDir, "selftest-wardengui").isFile()) {
            test = "wardengui";
        }
        String type;
        if ("darkness".equals(test)) {
            type = "DarknessClientSelfTest";
        } else if ("rootscrack".equals(test)) {
            type = "RootsCrackClientSelfTest";
        } else if ("wardengui".equals(test)) {
            type = "WardenGuiClientSelfTest";
        } else if ("eggs".equals(test)) {
            type = "EggsClientSelfTest";
        } else if ("veins".equals(test)) {
            type = "VeinsClientSelfTest";
        } else {
            return;
        }
        try {
            Class.forName("com.canoestudio.retrofuturethewildupdate.selftest." + type).getMethod("start").invoke(null);
        } catch (ReflectiveOperationException e) {
            com.canoestudio.retrofuturethewildupdate.RetroFutureWildUpdate.LOGGER.error("CLIENT SELFTEST DONE pass=0 fail=1: the test classes are not in this build.", e);
        }
    }
}
