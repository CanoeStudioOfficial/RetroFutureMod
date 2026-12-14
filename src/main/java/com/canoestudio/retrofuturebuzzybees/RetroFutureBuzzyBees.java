package com.canoestudio.retrofuturebuzzybees;

import com.canoestudio.retrofuturebuzzybees.network.NetworkHandler;

import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.event.FMLInitializationEvent;
import net.minecraftforge.fml.common.event.FMLPostInitializationEvent;
import net.minecraftforge.fml.common.event.FMLPreInitializationEvent;
import net.minecraftforge.fml.common.event.FMLServerStartedEvent;
import net.minecraftforge.fml.common.event.FMLServerStartingEvent;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

@Mod(
        modid = RetroFutureBuzzyBees.MOD_ID,
        name = RetroFutureBuzzyBees.MOD_NAME,
        version = RetroFutureBuzzyBees.VERSION,
        acceptedMinecraftVersions = "[1.12.2]",
        // Newer releases, read by Forge's update check and Backport Core's settings screen.
        dependencies = "required-after:retrofuturecore@[1.8.0,)"
)
public final class RetroFutureBuzzyBees {

    public static final String MOD_ID = "retrofuturebuzzybees";
    public static final String MOD_NAME = "RetroFuture Buzzy Bees";
    public static final String VERSION = "1.4.0";

    public static final Logger LOGGER = LogManager.getLogger(MOD_NAME);

    @Mod.Instance(MOD_ID)
    public static RetroFutureBuzzyBees instance;

    @Mod.EventHandler
    public void preInit(FMLPreInitializationEvent event) {
        // 1.15's structure placement numbers, for Backport Core's table (seed parity with 1.15).
        com.canoestudio.retrofuturebuzzybees.worldgen.Placement115.register();
        // Its campfire applies mods.retrofuture.Campfire (Backport Core's docs/CRAFTTWEAKER.md).
        com.canoestudio.retrofuturecore.tweak.RecipeTweaks.register(com.canoestudio.retrofuturecore.tweak.RecipeTweaks.CAMPFIRE,
                MOD_ID, args -> com.canoestudio.retrofuturecore.shared.campfire.CampfireRecipes.probe(args));
        // The campfire is Backport Core's since 1.2.1; its cooking settings stay here (V&P's win when both are installed).
        com.canoestudio.retrofuturecore.shared.campfire.CampfireContent.settings(MOD_ID, () -> ModConfig.campfire.cookTime,
                () -> ModConfig.campfire.extraFoods, () -> ModConfig.campfire.excludedFoods);
        NetworkHandler.init();
        com.canoestudio.retrofuturebuzzybees.lookfeel.LookAndFeel.preInit();
        com.canoestudio.retrofuturebuzzybees.common.Compat.preInit();
        com.canoestudio.retrofuturebuzzybees.nestgen.NestGenerator.preInit();
        com.canoestudio.retrofuturebuzzybees.migrate.FutureMcPairs.preInit();

        // Client-only setup lives in a class a dedicated server never loads. The call names no client
        // type, so this class verifies on a server - a guarded method here would not.
        if (event.getSide().isClient()) {
            com.canoestudio.retrofuturebuzzybees.client.ClientSetup.init();
        }
    }

    @Mod.EventHandler
    public void init(FMLInitializationEvent event) {
        com.canoestudio.retrofuturebuzzybees.bee.BeeContent.init();
        com.canoestudio.retrofuturebuzzybees.tweaks.Tweaks.init();
        if (event.getSide().isClient()) {
            com.canoestudio.retrofuturebuzzybees.golem.client.GolemClient.init();
        }
    }

    @Mod.EventHandler
    public void postInit(FMLPostInitializationEvent event) {
        com.canoestudio.retrofuturebuzzybees.tweaks.Tweaks.postInit();
    }

    @Mod.EventHandler
    public void loadComplete(net.minecraftforge.fml.common.event.FMLLoadCompleteEvent event) {
        com.canoestudio.retrofuturebuzzybees.tweaks.Tweaks.loadComplete();
    }

    @Mod.EventHandler
    public void serverStarting(FMLServerStartingEvent event) {
    }

    @Mod.EventHandler
    public void serverStarted(FMLServerStartedEvent event) {
        String selftest = System.getProperty(MOD_ID + ".selftest");
        if (selftest == null || selftest.isEmpty()) {
            return;
        }
        try {
            Class.forName("com.canoestudio.retrofuturebuzzybees.selftest.SelfTestRunner")
                    .getMethod("start", String.class).invoke(null, selftest);
        } catch (ReflectiveOperationException e) {
            LOGGER.error("SELFTEST DONE pass=0 fail=1: '{}' requested but the test classes are not in this build.", selftest, e);
            // A test run must always end, or it holds its port and its log files.
            net.minecraftforge.fml.common.FMLCommonHandler.instance().getMinecraftServerInstance().initiateShutdown();
        }
    }
}
