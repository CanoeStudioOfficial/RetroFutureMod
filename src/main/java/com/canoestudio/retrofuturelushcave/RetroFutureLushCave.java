package com.canoestudio.retrofuturelushcave;

import com.canoestudio.retrofuturecore.worldgen.BiomeWeights;
import com.canoestudio.retrofuturelushcave.network.NetworkHandler;

import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.event.FMLInitializationEvent;
import net.minecraftforge.fml.common.event.FMLPostInitializationEvent;
import net.minecraftforge.fml.common.event.FMLPreInitializationEvent;
import net.minecraftforge.fml.common.event.FMLServerStartedEvent;
import net.minecraftforge.fml.common.event.FMLServerStartingEvent;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

/**
 * Caves & Cliffs Backport: Minecraft 1.17's and 1.18's blocks, items, mobs and caves for 1.12.2.
 *
 * <h2>Layout</h2>
 * One package per stream of content (see {@code docs/PLAN.md}): each registers its own blocks, items,
 * entities and sounds from its own {@code @Mod.EventBusSubscriber} class, behind its own config
 * category's {@code enabled} switch. {@code common} holds what several streams share. This class only
 * calls each stream's lifecycle hooks, one line per stream.
 *
 * <h2>Behavior source</h2>
 * Current Java Edition as minecraft.wiki describes it. Where today's game differs from 1.17 or 1.18,
 * today's wins.
 */
@Mod(
        modid = RetroFutureLushCave.MOD_ID,
        name = RetroFutureLushCave.MOD_NAME,
        version = RetroFutureLushCave.VERSION,
        acceptedMinecraftVersions = "[1.12.2]",
        // Loads before the later updates of the family, so this mod's ownership declarations come first.
        dependencies = "required-after:retrofuturecore@[1.9.1,);after:lostcities;before:retrofuturethewildupdate;before:retrofuturetrailsandtales;before:retrofuturetrickytrials"
)
public final class RetroFutureLushCave {

    public static final String MOD_ID = "retrofuturelushcave";
    public static final String MOD_NAME = "RetroFuture Lush Caves";
    public static final String VERSION = "1.5.1";

    public static final Logger LOGGER = LogManager.getLogger(MOD_NAME);

    /**
     * How often lush and dripstone caves generate in Default and the other 1.12 world types: this mod's lines in Backport
     * Core's one {@code biomes.weights} list (Core 1.6.0), set on Core's Biome Weights page. Core read this mod's own
     * list, from before, across once. Caves &amp; Cliffs worlds (1.18 terrain) don't use them.
     */
    public static final BiomeWeights BIOME_WEIGHTS = BiomeWeights.of(MOD_ID)
            .register("lush_caves", 1.0D, "retrofuturelushcave:moss_block")
            .register("dripstone_caves", 1.0D, "retrofuturelushcave:pointed_dripstone");

    @Mod.Instance(MOD_ID)
    public static RetroFutureLushCave instance;

    /** Before any mod's pre-init: what must exist before the first spawn list is read. */
    public RetroFutureLushCave() {
        // Changed defaults into an installed config, before Forge reads it into ModConfig.
        ConfigMigration.run();
        com.canoestudio.retrofuturelushcave.glowsquid.GlowSquidContent.construct();
    }

    @Mod.EventHandler
    public void preInit(FMLPreInitializationEvent event) {
        // This mod's spawn eggs in Miscellaneous where vanilla lists each mob's (Backport Core's creative
        // placement).
        com.canoestudio.retrofuturecore.creative.CreativePlacement.placeSpawnEggs(MOD_ID);
        NetworkHandler.init();
        com.canoestudio.retrofuturelushcave.changes.VanillaSounds.preInit();
        // CraftTweaker's mods.retrofuture.CopperWax and RawOreMachines (Core's docs/CRAFTTWEAKER.md).
        com.canoestudio.retrofuturecore.tweak.RecipeTweaks.register(com.canoestudio.retrofuturecore.tweak.RecipeTweaks.COPPER_WAX,
                MOD_ID, null);
        com.canoestudio.retrofuturecore.tweak.RecipeTweaks.register(com.canoestudio.retrofuturecore.tweak.RecipeTweaks.RAW_ORE_MACHINES,
                MOD_ID, args -> com.canoestudio.retrofuturelushcave.deepslate.RawOreMachines.probe());
        // Goats are Backport Core's since 1.6.0: ask for them with our settings.
        com.canoestudio.retrofuturelushcave.goat.GoatContent.preInit();
        com.canoestudio.retrofuturelushcave.deepslate.DeepslateContent.preInit();
        com.canoestudio.retrofuturelushcave.copper.CopperContent.preInit();
        com.canoestudio.retrofuturelushcave.amethyst.AmethystContent.preInit();
        com.canoestudio.retrofuturelushcave.dripstone.DripstoneContent.preInit();
        com.canoestudio.retrofuturelushcave.lush.LushContent.preInit();
        com.canoestudio.retrofuturelushcave.powdersnow.PowderSnowContent.preInit();
        com.canoestudio.retrofuturelushcave.candle.CandleContent.preInit();
        com.canoestudio.retrofuturelushcave.blocks.BlocksContent.preInit();
        com.canoestudio.retrofuturelushcave.music.MusicContent.preInit();
        com.canoestudio.retrofuturelushcave.lookfeel.LookAndFeel.preInit();
        com.canoestudio.retrofuturelushcave.height.HeightContent.preInit(event.getSide().isClient());

        // Client-only setup lives in a class a dedicated server never loads. The call names no client
        // type, so this class verifies on a server - a guarded method here would not.
        if (event.getSide().isClient()) {
            com.canoestudio.retrofuturelushcave.client.ClientSetup.init();
        }
    }

    @Mod.EventHandler
    public void init(FMLInitializationEvent event) {
        com.canoestudio.retrofuturelushcave.height.DefaultWorldType.serverInit();
        com.canoestudio.retrofuturelushcave.common.Compat.init();
        com.canoestudio.retrofuturelushcave.common.YungsLawCompat.init();
        com.canoestudio.retrofuturelushcave.changes.Mineshafts.init();
        com.canoestudio.retrofuturelushcave.caves.CaveWeights.init();
        com.canoestudio.retrofuturelushcave.terrain.core.SurfaceBuilder.setFlatBedrock(() -> ModConfig.height.flatBedrock);
        com.canoestudio.retrofuturelushcave.changes.SmallChanges.init();
        com.canoestudio.retrofuturelushcave.deepslate.DeepslateContent.init();
        com.canoestudio.retrofuturelushcave.copper.CopperContent.init();
        com.canoestudio.retrofuturelushcave.amethyst.AmethystContent.init();
        com.canoestudio.retrofuturelushcave.dripstone.DripstoneContent.init();
        com.canoestudio.retrofuturelushcave.lush.LushContent.init();
        com.canoestudio.retrofuturelushcave.powdersnow.PowderSnowContent.init();
        com.canoestudio.retrofuturelushcave.glowsquid.GlowSquidContent.init();
        if (com.canoestudio.retrofuturelushcave.candle.CandleContent.enabled()) {
            com.canoestudio.retrofuturelushcave.candle.CandleDispense.register();
        }
        com.canoestudio.retrofuturelushcave.blocks.BlocksContent.init();
        com.canoestudio.retrofuturelushcave.terrain.ModernStructures.register();
        com.canoestudio.retrofuturelushcave.terrain.ModernLocate.register();
        com.canoestudio.retrofuturelushcave.compat.lostcities.LostCitiesCompat.init();
    }

    @Mod.EventHandler
    public void postInit(FMLPostInitializationEvent event) {
        com.canoestudio.retrofuturelushcave.deepslate.ModdedOres.postInit();
        if (com.canoestudio.retrofuturelushcave.copper.CopperContent.enabled()) {
            com.canoestudio.retrofuturelushcave.copper.CopperDispense.register();
        }
    }

    @Mod.EventHandler
    public void loadComplete(net.minecraftforge.fml.common.event.FMLLoadCompleteEvent event) {
        com.canoestudio.retrofuturelushcave.deepslate.ModdedOres.loadComplete();
    }

    @Mod.EventHandler
    public void serverStarting(FMLServerStartingEvent event) {
        com.canoestudio.retrofuturelushcave.common.YungsLawCompat.serverStarting();
        event.registerServerCommand(new com.canoestudio.retrofuturelushcave.upgrade.UpgradeCommand());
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
            Class.forName("com.canoestudio.retrofuturelushcave.selftest.SelfTestRunner")
                    .getMethod("start", String.class).invoke(null, selftest);
        } catch (ReflectiveOperationException e) {
            LOGGER.error("SELFTEST DONE pass=0 fail=1: '{}' requested but the test classes are not in this build.", selftest, e);
            // A test run must always end, or it holds its port and its log files.
            net.minecraftforge.fml.common.FMLCommonHandler.instance().getMinecraftServerInstance().initiateShutdown();
        }
    }
}
