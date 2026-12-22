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

/**
 * Buzzy Bees Backport: Minecraft 1.15's bees, hives, honey, iron golem repair and smaller changes for 1.12.2.
 *
 * <h2>Layout</h2>
 * One package per stream of content (see {@code docs/PLAN.md}): each registers its own blocks, items,
 * entities and sounds from its own {@code @Mod.EventBusSubscriber} class, behind its own config
 * category's {@code enabled} switch. {@code common} holds what several streams share. This class only
 * calls each stream's lifecycle hooks, one line per stream.
 *
 * <h2>Behavior source</h2>
 * Current Java Edition as minecraft.wiki describes it, with decompiled vanilla code for the numbers the
 * wiki leaves out. Where today's game differs from 1.15, today's wins.
 */
@Mod(
        modid = RetroFutureBuzzyBees.MOD_ID,
        name = RetroFutureBuzzyBees.MOD_NAME,
        version = RetroFutureBuzzyBees.VERSION,
        acceptedMinecraftVersions = "[1.12.2]",
        dependencies = "required-after:retrofuturecore@[1.9.0,)"
)
public final class RetroFutureBuzzyBees {

    public static final String MOD_ID = "retrofuturebuzzybees";
    public static final String MOD_NAME = "RetroFuture Buzzy Bees";
    public static final String VERSION = "1.4.3";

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
        // 1.15's vindicators also use the fifth idle sound; 1.12.2 has the file but never plays it (Core's lookAndFeel.sounds).
        com.canoestudio.retrofuturecore.sound.ModernSounds.version("1.15").add("entity.vindication_illager.ambient",
                com.canoestudio.retrofuturecore.sound.ModernSounds.entry("mob/vindication_illager/idle5"));
        // Today's triggers pack advancements may use; Backport Core tests their conditions.
        com.canoestudio.retrofuturecore.advancement.ModernTrigger.handles("minecraft:bee_nest_destroyed", "minecraft:slide_down_block");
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

    /**
     * Starts the headless self-test when a test build asks for one ({@code -Pselftest=<stream>}).
     *
     * <p>Reached by name, so a release jar - which has no test classes - never links against them.
     */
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
