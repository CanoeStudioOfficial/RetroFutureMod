package com.canoestudio.retrofutureupdateaquatic;

import com.canoestudio.retrofuturecore.util.ModIds;

import com.canoestudio.retrofuturecore.settings.RetroFutureSettings;

import com.canoestudio.retrofuturecore.worldgen.BiomeWeights;
import com.canoestudio.retrofutureupdateaquatic.common.Content;
import com.canoestudio.retrofutureupdateaquatic.network.NetworkHandler;

import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.event.FMLInitializationEvent;
import net.minecraftforge.fml.common.event.FMLLoadCompleteEvent;
import net.minecraftforge.fml.common.event.FMLPostInitializationEvent;
import net.minecraftforge.fml.common.event.FMLPreInitializationEvent;
import net.minecraftforge.fml.common.event.FMLServerStartedEvent;
import net.minecraftforge.fml.common.event.FMLServerStartingEvent;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

/**
 * Update Aquatic Backport: Minecraft 1.13's oceans, ocean mobs and their items for 1.12.2.
 *
 * <h2>Layout</h2>
 * One package per stream of content: each registers its own blocks, items,
 * entities and sounds from its own {@code @Mod.EventBusSubscriber} class, behind its own config
 * category's {@code enabled} switch. {@code common} holds what several streams share. This class only
 * calls each stream's lifecycle hooks, one line per stream.
 *
 * <h2>Behavior source</h2>
 * Current Java Edition as minecraft.wiki describes it, with 1.14.4's decompiled code for the numbers the
 * wiki leaves out. Where today's game differs from 1.13, today's wins.
 */
public final class RetroFutureUpdateAquatic {

    public static final String MOD_ID = "retrofuturecore";
    public static final String MODULE_ID = "update_aquatic";
    public static final String MOD_NAME = "RetroFuture Update Aquatic";
    public static final String VERSION = "1.6.1";

    public static final Logger LOGGER = LogManager.getLogger(MOD_NAME);

    /**
     * How often each ocean biome generates: its line in RetroFutureCore's {@code biomes.weights} list (Core 1.6.0), set on
     * Core's Biome Weights page. Each weight moves the temperature thresholds of 1.13's ocean layer (see OceanWeights).
     */
    public static final BiomeWeights BIOME_WEIGHTS = BiomeWeights.of(MODULE_ID)
            .register("warm_ocean", 1.0D, "retrofuturecore:brain_coral_block")
            .register("lukewarm_ocean", 1.0D, "retrofuturecore:tropical_fish_bucket")
            .register("deep_lukewarm_ocean", 1.0D, "retrofuturecore:pufferfish_bucket")
            .register("cold_ocean", 1.0D, "retrofuturecore:salmon_bucket")
            .register("deep_cold_ocean", 1.0D, "retrofuturecore:cod_bucket")
            .register("frozen_ocean", 1.0D, "minecraft:ice")
            .register("deep_frozen_ocean", 1.0D, "minecraft:packed_ice");
    public RetroFutureUpdateAquatic() {
        // Before any mod's pre-init: see FishContent.createWaterAmbient.
        com.canoestudio.retrofutureupdateaquatic.fish.FishContent.createWaterAmbient();
    }
    public static void preInit(FMLPreInitializationEvent event) {
        RetroFutureSettings.register(MODULE_ID, ModConfig.class);
        // 1.13's structure placement numbers, for RetroFutureCore's table (seed parity with 1.13).
        com.canoestudio.retrofutureupdateaquatic.structure.Placement113.register();
        com.canoestudio.retrofutureupdateaquatic.common.VanillaIds.registerFixes();
        // This mod's spawn eggs in Miscellaneous where vanilla lists each mob's (RetroFutureCore's creative placement).
        com.canoestudio.retrofuturecore.creative.CreativePlacement.placeSpawnEggs(MOD_ID);
        NetworkHandler.init();
        com.canoestudio.retrofutureupdateaquatic.common.VanillaSounds.init();
        // Today's triggers pack advancements may use; RetroFutureCore tests their conditions (lightning and buckets are Core's own).
        com.canoestudio.retrofuturecore.advancement.ModernTrigger.handles("minecraft:channeled_lightning");
        com.canoestudio.retrofutureupdateaquatic.lookfeel.LookAndFeel.preInit();
        // Axe stripping is RetroFutureCore's since 1.3.1 (the stripped logs are its shared blocks); this mod's switch.
        com.canoestudio.retrofuturecore.shared.SharedBlocks.axeStripping(() -> ModConfig.woodset.axeStripping);
        com.canoestudio.retrofutureupdateaquatic.structure.StructureContent.preInit();
        com.canoestudio.retrofutureupdateaquatic.swim.SwimContent.preInit(event.getSide().isClient());
        com.canoestudio.retrofutureupdateaquatic.mechanics.BlockChanges.preInit();

        // Client-only setup lives in a class a dedicated server never loads. The call names no client
        // type, so this class verifies on a server - a guarded method here would not.
        if (event.getSide().isClient()) {
            com.canoestudio.retrofutureupdateaquatic.client.ClientSetup.init();
        }
    }
    public static void init(FMLInitializationEvent event) {
        Content.COMPOST.handOver();
        com.canoestudio.retrofutureupdateaquatic.common.WaterSpawning.init();
        com.canoestudio.retrofutureupdateaquatic.trident.TridentContent.init();
        com.canoestudio.retrofutureupdateaquatic.structure.StructureContent.init();
        com.canoestudio.retrofutureupdateaquatic.mechanics.BlockChanges.init();
        // Only with Hwyla: HwylaNames implements its API, so loading it without Hwyla fails.
        if (ModIds.loaded("waila")) {
            com.canoestudio.retrofutureupdateaquatic.compat.HwylaNames.init();
        }
    }
    public static void postInit(FMLPostInitializationEvent event) {
        com.canoestudio.retrofutureupdateaquatic.turtle.TurtleContent.postInit();
        com.canoestudio.retrofutureupdateaquatic.dolphin.DolphinContent.postInit();
        com.canoestudio.retrofutureupdateaquatic.mobs.MobsContent.postInit();
        com.canoestudio.retrofutureupdateaquatic.compat.RtgCompat.postInit();
    }
    public static void loadComplete(FMLLoadCompleteEvent event) {
        // After every mod's post-init: their biomes' spawn lists are final.
        com.canoestudio.retrofutureupdateaquatic.mechanics.SquidSpawning.loadComplete();
        com.canoestudio.retrofutureupdateaquatic.compat.PillarCompat.loadComplete();
    }
    public static void serverStarting(FMLServerStartingEvent event) {
        com.canoestudio.retrofutureupdateaquatic.mechanics.Commands113.register(event);
    }

    /**
     * Starts the headless self-test when a test build asks for one ({@code -Pselftest=<stream>}).
     *
     * <p>Reached by name, so a release jar - which has no test classes - never links against them.
     */
    public static void serverStarted(FMLServerStartedEvent event) {
        String selftest = System.getProperty(MOD_ID + ".selftest");
        // The client tests (`client`, `clientwater`) make their own worlds and run on the client.
        if (selftest == null || selftest.isEmpty() || selftest.startsWith("client")) {
            return;
        }
        try {
            Class.forName("com.canoestudio.retrofutureupdateaquatic.selftest.SelfTestRunner")
                    .getMethod("start", String.class).invoke(null, selftest);
        } catch (ReflectiveOperationException e) {
            LOGGER.error("SELFTEST DONE pass=0 fail=1: '{}' requested but the test classes are not in this build.", selftest, e);
            // A test run must always end, or it holds its port and its log files.

            net.minecraftforge.fml.common.FMLCommonHandler.instance().getMinecraftServerInstance().initiateShutdown();
        }
    }
}
