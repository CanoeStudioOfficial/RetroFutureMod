package com.canoestudio.retrofuturelushcave.client;

import com.canoestudio.retrofuturelushcave.RetroFutureLushCave;
import com.canoestudio.retrofuturelushcave.common.Content;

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

/**
 * Client-only setup. A dedicated server never loads this class: the mod class reaches it through a
 * no-argument call, which names no client type.
 *
 * <ul>
 *   <li>A model for every item model request in {@link Content#itemModels()} - by exact name, never by
 *       walking the model registry's keys, which some performance mods bake lazily.</li>
 *   <li>One model name per multipart block ({@link Content#multipart}).</li>
 * </ul>
 */
public final class ClientSetup {

    private ClientSetup() {
    }

    public static void init() {
        MinecraftForge.EVENT_BUS.register(new ClientSetup());
        MinecraftForge.EVENT_BUS.register(new com.canoestudio.retrofuturelushcave.height.client.CreateWorldDefault());
        MinecraftForge.EVENT_BUS.register(new com.canoestudio.retrofuturelushcave.upgrade.client.LoadWarningClient());
        MinecraftForge.EVENT_BUS.register(new com.canoestudio.retrofuturelushcave.caves.client.OverrideNotice());
        if (com.canoestudio.retrofuturelushcave.ModConfig.amethyst.enabled) {
            com.canoestudio.retrofuturelushcave.amethyst.client.SpyglassClient.init();
        }
        if (com.canoestudio.retrofuturelushcave.ModConfig.copper.enabled) {
            com.canoestudio.retrofuturelushcave.copper.client.CopperClient.init();
        }
        if (com.canoestudio.retrofuturelushcave.ModConfig.dripstone.enabled) {
            com.canoestudio.retrofuturelushcave.dripstone.client.DripstoneClient.init();
        }
        if (com.canoestudio.retrofuturelushcave.ModConfig.powderSnow.enabled) {
            com.canoestudio.retrofuturelushcave.powdersnow.client.PowderSnowClient.init();
        }
        if (com.canoestudio.retrofuturelushcave.ModConfig.glowSquid.enabled) {
            com.canoestudio.retrofuturelushcave.glowsquid.client.GlowSquidClient.init();
        }
        if (com.canoestudio.retrofuturelushcave.ModConfig.axolotls.enabled) {
            com.canoestudio.retrofuturelushcave.axolotl.client.AxolotlClient.init();
        }
        if (com.canoestudio.retrofuturelushcave.ModConfig.goats.enabled) {
            com.canoestudio.retrofuturelushcave.goat.client.GoatClient.init();
        }
        if (com.canoestudio.retrofuturelushcave.ModConfig.blocks.enabled) {
            com.canoestudio.retrofuturelushcave.blocks.client.LightClient.init();
        }
        if (com.canoestudio.retrofuturelushcave.deepslate.ModdedOres.enabled()) {
            com.canoestudio.retrofuturelushcave.deepslate.client.ModdedOreClient.init();
            if (com.canoestudio.retrofuturelushcave.ModConfig.deepslate.moddedRawOres) {
                com.canoestudio.retrofuturelushcave.deepslate.client.RawOreClient.init();
            }
        }
        com.canoestudio.retrofuturelushcave.deepslate.client.OreBackgrounds.init();
        com.canoestudio.retrofuturelushcave.deepslate.client.ShaderBlockIds.init();
        com.canoestudio.retrofuturelushcave.music.client.MusicClient.init();
        if ("lookfeel".equals(System.getProperty(RetroFutureLushCave.MOD_ID + ".clienttest"))) {
            // A test build's client test (runClient -Pclienttest=lookfeel), reached by name: a release has no test classes.
            // 1.17's and 1.18's look and feel is RetroFutureCore's since 1.1.5 (versions.Look118); the test checks it with this mod.
            try {
                Class.forName("com.canoestudio.retrofuturelushcave.selftest.LookFeelClientSelfTest")
                        .getMethod("start", String.class).invoke(null, "lookfeel");
            } catch (ReflectiveOperationException e) {
                RetroFutureLushCave.LOGGER.error("CLIENT SELFTEST DONE pass=0 fail=1: the test classes are not in this build.", e);
            }
        }
        if ("particles".equals(System.getProperty(RetroFutureLushCave.MOD_ID + ".clienttest"))) {
            // A test build's client test (runClient -Pclienttest=particles), reached by name: a release has no test classes.
            try {
                Class.forName("com.canoestudio.retrofuturelushcave.selftest.ParticleClientSelfTest")
                        .getMethod("start", String.class).invoke(null, "particles");
            } catch (ReflectiveOperationException e) {
                RetroFutureLushCave.LOGGER.error("CLIENT SELFTEST DONE pass=0 fail=1: the test classes are not in this build.", e);
            }
        }
        if ("axhitbox".equals(System.getProperty(RetroFutureLushCave.MOD_ID + ".clienttest"))) {
            // runClient -Pclienttest=axhitbox: the axolotl's F3+B box against its model, with screenshots.
            try {
                Class.forName("com.canoestudio.retrofuturelushcave.selftest.ClientAxolotlHitboxTest").getMethod("register").invoke(null);
            } catch (ReflectiveOperationException e) {
                RetroFutureLushCave.LOGGER.error("AXHITBOX DONE pass=0 fail=1: the test classes are not in this build.", e);
            }
        }
        if ("loadwarning".equals(System.getProperty(RetroFutureLushCave.MOD_ID + ".clienttest"))) {
            // runClient -Pclienttest=loadwarning: the world list's warning before a world this mod changes, with a screenshot.
            try {
                Class.forName("com.canoestudio.retrofuturelushcave.selftest.ClientLoadWarningTest").getMethod("register").invoke(null);
            } catch (ReflectiveOperationException e) {
                RetroFutureLushCave.LOGGER.error("LOADWARNING DONE pass=0 fail=1: the test classes are not in this build.", e);
            }
        }
        if ("createworld".equals(System.getProperty(RetroFutureLushCave.MOD_ID + ".clienttest"))) {
            // runClient -Pclienttest=createworld: Core's Biome Weights button on Create New World, with screenshots.
            try {
                Class.forName("com.canoestudio.retrofuturelushcave.selftest.ClientCreateWorldTest").getMethod("register").invoke(null);
            } catch (ReflectiveOperationException e) {
                RetroFutureLushCave.LOGGER.error("CREATEWORLD DONE pass=0 fail=1: the test classes are not in this build.", e);
            }
        }
        if ("customize".equals(System.getProperty(RetroFutureLushCave.MOD_ID + ".clienttest"))) {
            // runClient -Pclienttest=customize: the Customize screen's data packs, with screenshots and a world made from it.
            try {
                Class.forName("com.canoestudio.retrofuturelushcave.selftest.ClientCustomizeTest").getMethod("register").invoke(null);
            } catch (ReflectiveOperationException e) {
                RetroFutureLushCave.LOGGER.error("CUSTOMIZE DONE pass=0 fail=1: the test classes are not in this build.", e);
            }
        }
        if ("babyrender".equals(System.getProperty(RetroFutureLushCave.MOD_ID + ".clienttest"))) {
            // runClient -Pclienttest=babyrender: 26.1's baby models drawn in a flat world, with screenshots.
            try {
                Class.forName("com.canoestudio.retrofuturelushcave.selftest.ClientBabyRenderTest").getMethod("register").invoke(null);
            } catch (ReflectiveOperationException e) {
                RetroFutureLushCave.LOGGER.error("BABYRENDER DONE pass=0 fail=1: the test classes are not in this build.", e);
            }
        }
    }

    @SubscribeEvent
    public void registerModels(ModelRegistryEvent event) {
        for (Map.Entry<Item, Map<Integer, String>> entry : Content.itemModels().entrySet()) {
            for (Map.Entry<Integer, String> meta : entry.getValue().entrySet()) {
                ModelLoader.setCustomModelResourceLocation(entry.getKey(), meta.getKey(),
                        new ModelResourceLocation(RetroFutureLushCave.MOD_ID + ":" + meta.getValue(), "inventory"));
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
