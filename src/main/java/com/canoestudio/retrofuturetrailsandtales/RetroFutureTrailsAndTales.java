package com.canoestudio.retrofuturetrailsandtales;

import com.canoestudio.retrofuturecore.worldgen.BiomeWeights;
import com.canoestudio.retrofuturetrailsandtales.common.Content;
import com.canoestudio.retrofuturetrailsandtales.network.NetworkHandler;

import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.event.FMLInitializationEvent;
import net.minecraftforge.fml.common.event.FMLPostInitializationEvent;
import net.minecraftforge.fml.common.event.FMLPreInitializationEvent;
import net.minecraftforge.fml.common.event.FMLServerStartedEvent;
import net.minecraftforge.fml.common.event.FMLServerStartingEvent;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

/**
 * Trails & Tales Backport: Minecraft 1.20's Trails & Tales (with 1.20.5's armadillo and wolf armor) for
 * 1.12.2.
 *
 * <h2>Layout</h2>
 * One package per stream of content (see {@code docs/PLAN.md}): each registers its own blocks, items,
 * entities and sounds from its own {@code @Mod.EventBusSubscriber} class, behind its own config
 * category's {@code enabled} switch. {@code common} holds what several streams share. This class only
 * calls each stream's lifecycle hooks, one line per stream.
 *
 * <h2>Behavior source</h2>
 * Current Java Edition as minecraft.wiki describes it, with 1.14.4's decompiled code for the numbers the
 * wiki leaves out. Where today's game differs from 1.20, today's wins.
 */
@Mod(
        modid = RetroFutureTrailsAndTales.MOD_ID,
        name = RetroFutureTrailsAndTales.MOD_NAME,
        version = RetroFutureTrailsAndTales.VERSION,
        acceptedMinecraftVersions = "[1.12.2]",
        // Loaded before quark, so recipes are listed first: its trapdoor recipe takes any planks, and listed
        // ahead of this mod's it turned this mod's planks into oak trapdoors instead of their own.
        dependencies = "required-after:retrofuturecore@[1.9.0,);before:quark"
)
public final class RetroFutureTrailsAndTales {

    public static final String MOD_ID = "retrofuturetrailsandtales";
    public static final String MOD_NAME = "RetroFuture+ Trails & Tales";
    public static final String VERSION = "1.3.0";

    public static final Logger LOGGER = LogManager.getLogger(MOD_NAME);

    /**
     * How often each of this mod's biomes generates: its lines in Backport Core's one {@code biomes.weights} list
     * (Core 1.6.0), set on Core's Biome Weights page. Core read this mod's own list, from before, across once.
     */
    public static final BiomeWeights BIOME_WEIGHTS = BiomeWeights.of(MOD_ID)
            .register("cherry_grove", 1.0D, "retrofuturetrailsandtales:cherry_log");

    @Mod.Instance(MOD_ID)
    public static RetroFutureTrailsAndTales instance;

    @Mod.EventHandler
    public void preInit(FMLPreInitializationEvent event) {
        // This mod's spawn eggs in Miscellaneous where vanilla lists each mob's (Backport Core's creative
        // placement).
        com.canoestudio.retrofuturecore.creative.CreativePlacement.placeSpawnEggs(MOD_ID);
        NetworkHandler.init();
        com.canoestudio.retrofuturetrailsandtales.mechanics.VanillaSounds.init();
        com.canoestudio.retrofuturetrailsandtales.smithing.ModdedArmorTrims.register();
        com.canoestudio.retrofuturetrailsandtales.cherry.CherryContent.preInit();
        com.canoestudio.retrofuturetrailsandtales.bamboo.BambooWoodContent.preInit();
        com.canoestudio.retrofuturetrailsandtales.migrate.FutureMcPairs.preInit();
        com.canoestudio.retrofuturetrailsandtales.bookshelf.BookshelfContent.preInit();
        com.canoestudio.retrofuturetrailsandtales.hangingsign.HangingSignContent.preInit();
        com.canoestudio.retrofuturetrailsandtales.sign.SignsContent.preInit();
        com.canoestudio.retrofuturetrailsandtales.archaeology.ArchaeologyContent.preInit();
        com.canoestudio.retrofuturetrailsandtales.sniffer.SnifferContent.preInit();
        com.canoestudio.retrofuturetrailsandtales.armadillo.ArmadilloContent.preInit();
        com.canoestudio.retrofuturetrailsandtales.camel.CamelContent.preInit();
        com.canoestudio.retrofuturetrailsandtales.wolf.WolfContent.preInit();
        com.canoestudio.retrofuturetrailsandtales.lookfeel.LookAndFeel.preInit();
        com.canoestudio.retrofuturetrailsandtales.heads.HeadsContent.preInit();
        com.canoestudio.retrofuturetrailsandtales.biome.CherryGroveContent.preInit();
        com.canoestudio.retrofuturetrailsandtales.smithing.SmithingContent.preInit();
        com.canoestudio.retrofuturetrailsandtales.sculk.SensorContent.preInit();
        // Boats are Backport Core's (boat/; Core's placer covers their game event); ours saved before load as Core's.
        com.canoestudio.retrofuturetrailsandtales.boat.BoatContent.preInit();
        com.canoestudio.retrofuturetrailsandtales.presentation1205.Presentation1205.preInit();
        com.canoestudio.retrofuturetrailsandtales.structure.StructuresContent.preInit();

        // Client-only setup lives in a class a dedicated server never loads. The call names no client
        // type, so this class verifies on a server - a guarded method here would not.
        if (event.getSide().isClient()) {
            com.canoestudio.retrofuturetrailsandtales.client.ClientSetup.init();
        }
    }

    @Mod.EventHandler
    public void init(FMLInitializationEvent event) {
        com.canoestudio.retrofuturetrailsandtales.sniffer.SnifferContent.init();
        Content.COMPOST.handOver();
        com.canoestudio.retrofuturetrailsandtales.armadillo.ArmadilloContent.init();
        com.canoestudio.retrofuturetrailsandtales.camel.CamelContent.init();
        com.canoestudio.retrofuturetrailsandtales.wolf.WolfContent.init();
        com.canoestudio.retrofuturetrailsandtales.heads.HeadsContent.init();
        com.canoestudio.retrofuturetrailsandtales.sign.SignsContent.init();
        com.canoestudio.retrofuturetrailsandtales.biome.CherryGroveContent.init();
        com.canoestudio.retrofuturetrailsandtales.cherry.CherryContent.init();
        com.canoestudio.retrofuturetrailsandtales.smithing.SmithingContent.init();
        com.canoestudio.retrofuturetrailsandtales.sculk.SensorContent.init();
        com.canoestudio.retrofuturetrailsandtales.structure.StructuresContent.init();
        com.canoestudio.retrofuturetrailsandtales.mechanics.BlockSounds.apply();
    }

    @Mod.EventHandler
    public void postInit(FMLPostInitializationEvent event) {
        com.canoestudio.retrofuturetrailsandtales.smithing.SmithingContent.postInit();
        if (event.getSide().isClient()) {
            com.canoestudio.retrofuturetrailsandtales.client.ClientSetup.postInit();
        }
    }

    @Mod.EventHandler
    public void serverStarting(FMLServerStartingEvent event) {
    }

    /**
     * Starts the headless self-test when a test build asks for one ({@code -Pselftest=<stream>}).
     *
     * <p>Reached by name, so a release jar - which has no test classes - never links against them.
     */
    @Mod.EventHandler
    public void serverStarted(FMLServerStartedEvent event) {
        PatchCheck.runIfAsked();
        String selftest = System.getProperty(MOD_ID + ".selftest");
        if (selftest == null || selftest.isEmpty()) {
            return;
        }
        try {
            Class.forName("com.canoestudio.retrofuturetrailsandtales.selftest.SelfTestRunner")
                    .getMethod("start", String.class).invoke(null, selftest);
        } catch (ReflectiveOperationException e) {
            LOGGER.error("SELFTEST DONE pass=0 fail=1: '{}' requested but the test classes are not in this build.", selftest, e);
            // A test run must always end, or it holds its port and its log files.

            net.minecraftforge.fml.common.FMLCommonHandler.instance().getMinecraftServerInstance().initiateShutdown();
        }
    }
}
