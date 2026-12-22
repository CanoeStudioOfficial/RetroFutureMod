package com.canoestudio.retrofuturegamedrops;

import com.canoestudio.retrofuturecore.worldgen.BiomeWeights;
import com.canoestudio.retrofuturecore.settings.RetroFutureSettings;
import com.canoestudio.retrofuturegamedrops.camps.CampsContent;

import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.event.FMLInitializationEvent;
import net.minecraftforge.fml.common.event.FMLPostInitializationEvent;
import net.minecraftforge.fml.common.event.FMLPreInitializationEvent;
import net.minecraftforge.fml.common.event.FMLServerStartedEvent;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

/**
 * Game Drops Backport: Minecraft's 26.x game drops (26.1 Tiny Takeover, 26.2, 26.3 and later 26.x) for 1.12.2.
 *
 * <h2>Layout</h2>
 * One package per stream of content (see {@code docs/PLAN.md}): each registers its own blocks, items,
 * entities and sounds from its own {@code @Mod.EventBusSubscriber} class, behind its own config
 * category's {@code enabled} switch. This class only calls each stream's lifecycle hooks, one line per stream.
 *
 * <h2>Behavior source</h2>
 * Current Java Edition as minecraft.wiki describes it; each 26.x release's client jar for assets and names.
 */
@Mod(
        modid = RetroFutureGameDrops.MOD_ID,
        name = RetroFutureGameDrops.MOD_NAME,
        version = RetroFutureGameDrops.VERSION,
        acceptedMinecraftVersions = "[1.12.2]",
        dependencies = "required-after:retrofuturecore@[1.9.0,)"
)
public final class RetroFutureGameDrops {

    public static final String MOD_ID = "retrofuturegamedrops";
    /** From gradle.properties' mod_name, the one place the display name is written. */
    public static final String MOD_NAME = "RetroFuture Game Drops";
    public static final String VERSION = "1.4.0";

    public static final Logger LOGGER = LogManager.getLogger(MOD_ID);

    /**
     * How often each of this mod's biomes generates: its lines in Backport Core's one {@code biomes.weights} list
     * (Core 1.6.0), set on Core's Biome Weights page. Core read this mod's own list, from before, across once.
     */
    public static final BiomeWeights BIOME_WEIGHTS = BiomeWeights.of(MOD_ID)
            .register("dappled_forest", 1.0D, "retrofuturegamedrops:red_shrub|minecraft:tallgrass@1")
            .register("sulfur_caves", 1.0D, "retrofuturegamedrops:red_shrub|minecraft:tallgrass@1")
            .register("ice_caves", 1.0D, "retrofuturegamedrops:red_shrub|minecraft:tallgrass@1");

    @Mod.Instance(MOD_ID)
    public static RetroFutureGameDrops instance;

    @Mod.EventHandler
    public void preInit(FMLPreInitializationEvent event) {
        // Core's settings screen lists the family members it knows by itself; this mod is newer than Core 1.4.0's
        // list, so it registers its page.
        RetroFutureSettings.register(MOD_ID, ModConfig.class);
        com.canoestudio.retrofuturegamedrops.frostbite.VanillaIds.registerFixes();
        com.canoestudio.retrofuturegamedrops.network.NetworkHandler.init();
        com.canoestudio.retrofuturegamedrops.changes.VanillaSounds.init();
        com.canoestudio.retrofuturegamedrops.sulfur.SulfurContent.preInit();
        com.canoestudio.retrofuturegamedrops.poplar.PoplarContent.preInit(event.getSide().isClient());
        // Boats are Backport Core's (boat/); ours saved before load as Core's.
        com.canoestudio.retrofuturegamedrops.poplar.boat.BoatContent.preInit();
        CampsContent.preInit();
        com.canoestudio.retrofuturegamedrops.sulfurcaves.SulfurCavesContent.preInit();
        com.canoestudio.retrofuturegamedrops.lookfeel.LookAndFeel.preInit(event.getSide().isClient());
        com.canoestudio.retrofuturegamedrops.babies.BabiesContent.preInit();
        com.canoestudio.retrofuturegamedrops.iceblocks.IceBlocksContent.preInit();
        com.canoestudio.retrofuturegamedrops.icecaves.IceCavesContent.preInit();
        com.canoestudio.retrofuturegamedrops.frostbite.FrostbiteContent.preInit();
        com.canoestudio.retrofuturegamedrops.jukebox.JukeboxContent.preInit();
        com.canoestudio.retrofuturegamedrops.changes.DeepFreezeChanges.preInit();
        if (event.getSide().isClient()) {
            try {
                Class.forName("com.canoestudio.retrofuturegamedrops.changes.client.IceAmbience").getMethod("init").invoke(null);
            } catch (ReflectiveOperationException e) {
                LOGGER.error("Ice ambience failed to start", e);
            }
        }
        if (event.getSide().isClient() && com.canoestudio.retrofuturegamedrops.frostbite.FrostbiteContent.enabled()) {
            try {
                Class.forName("com.canoestudio.retrofuturegamedrops.frostbite.client.FrostbiteClient").getMethod("preInit").invoke(null);
            } catch (ReflectiveOperationException e) {
                LOGGER.error("Frostbite renderers failed to register", e);
            }
        }
    }

    @Mod.EventHandler
    public void init(FMLInitializationEvent event) {
        com.canoestudio.retrofuturegamedrops.softblocks.SoftBlocks.init();
        com.canoestudio.retrofuturegamedrops.babies.BabiesContent.init();
        com.canoestudio.retrofuturegamedrops.poplar.PoplarContent.init();
        CampsContent.init();
        com.canoestudio.retrofuturegamedrops.sulfurcaves.SulfurCavesContent.init();
        com.canoestudio.retrofuturegamedrops.icecaves.IceCavesContent.init();
        com.canoestudio.retrofuturegamedrops.frostbite.FrostbiteContent.init();
    }

    @Mod.EventHandler
    public void postInit(FMLPostInitializationEvent event) {
        if (event.getSide().isClient()) {
            // Reached by name, so the dedicated server never loads a client class.
            try {
                Class.forName("com.canoestudio.retrofuturegamedrops.babies.client.BabyRenderers").getMethod("install").invoke(null);
            } catch (ReflectiveOperationException e) {
                LOGGER.error("Baby renderers failed to install", e);
            }
        }
        com.canoestudio.retrofuturegamedrops.sulfurcube.SulfurCubes.postInit();
        com.canoestudio.retrofuturegamedrops.sulfurcaves.SulfurCavesContent.postInit();
        com.canoestudio.retrofuturegamedrops.changes.Changes.postInit();
        com.canoestudio.retrofuturegamedrops.frostbite.FrostbiteContent.postInit();
        com.canoestudio.retrofuturegamedrops.icecaves.IceCavesContent.postInit();
        com.canoestudio.retrofuturegamedrops.changes.DeepFreezeChanges.postInit();
        CampsContent.postInit();
    }

    @Mod.EventHandler
    public void serverStarting(net.minecraftforge.fml.common.event.FMLServerStartingEvent event) {
        com.canoestudio.retrofuturegamedrops.changes.Changes.serverStarting(event);
    }

    /**
     * Runs the release-jar patch check when asked ({@code tools/release/boot-server.sh}), then starts the headless
     * self-test when a test build asks for one ({@code -Pselftest=<stream>}).
     *
     * <p>The self-test is reached by name, so a release jar - which has no test classes - never links against it.
     */
    @Mod.EventHandler
    public void serverStarted(FMLServerStartedEvent event) {
        PatchCheck.runIfAsked();
        String selftest = System.getProperty(MOD_ID + ".selftest");
        if (selftest == null || selftest.isEmpty()) {
            return;
        }
        try {
            Class.forName("com.canoestudio.retrofuturegamedrops.selftest.SelfTestRunner")
                    .getMethod("start", String.class).invoke(null, selftest);
        } catch (ReflectiveOperationException e) {
            LOGGER.error("SELFTEST DONE pass=0 fail=1: '{}' requested but the test classes are not in this build.", selftest, e);
            // A test run must always end, or it holds its port and its log files.
            net.minecraftforge.fml.common.FMLCommonHandler.instance().getMinecraftServerInstance().initiateShutdown();
        }
    }
}
