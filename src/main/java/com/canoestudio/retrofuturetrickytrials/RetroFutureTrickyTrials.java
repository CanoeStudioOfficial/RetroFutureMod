package com.canoestudio.retrofuturetrickytrials;

import com.canoestudio.retrofuturecore.worldgen.BiomeWeights;
import com.canoestudio.retrofuturetrickytrials.network.NetworkHandler;

import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.event.FMLInitializationEvent;
import net.minecraftforge.fml.common.event.FMLPostInitializationEvent;
import net.minecraftforge.fml.common.event.FMLPreInitializationEvent;
import net.minecraftforge.fml.common.event.FMLServerStartedEvent;
import net.minecraftforge.fml.common.event.FMLServerStartingEvent;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

@Mod(
        modid = RetroFutureTrickyTrials.MOD_ID,
        name = RetroFutureTrickyTrials.MOD_NAME,
        version = RetroFutureTrickyTrials.VERSION,
        acceptedMinecraftVersions = "[1.12.2]",
        // Newer releases, read by Forge's update check and Backport Core's settings screen.
        dependencies = "required-after:retrofuturecore@[1.8.0,);before:quark"
)
public final class RetroFutureTrickyTrials {

    public static final String MOD_ID = "retrofuturetrickytrials";
    public static final String MOD_NAME = "RetroFuture Tricky Trials";
    public static final String VERSION = "1.3.0";

    public static final Logger LOGGER = LogManager.getLogger(MOD_ID);

    public static final BiomeWeights BIOME_WEIGHTS = BiomeWeights.of(MOD_ID)
            .register("pale_garden", 1.0D, "retrofuturetrickytrials:pale_oak_sapling");

    @Mod.Instance(MOD_ID)
    public static RetroFutureTrickyTrials instance;

    @Mod.EventHandler
    public void preInit(FMLPreInitializationEvent event) {
        // This mod's spawn eggs in Miscellaneous where vanilla lists each mob's (Backport Core's creative
        // placement).
        com.canoestudio.retrofuturecore.creative.CreativePlacement.placeSpawnEggs(MOD_ID);
        com.canoestudio.retrofuturetrickytrials.common.VanillaAdvancements.preInit();
        com.canoestudio.retrofuturetrickytrials.common.VanillaIds.registerFixes();
        // The tweaks' sound events, made before the sound registry event (Forge loads event subscribers uninitialized).
        RetroFutureTrickyTrials.LOGGER.debug("Tweak sounds: {}", com.canoestudio.retrofuturetrickytrials.tweaks.Leads.SOUNDS.length);
        NetworkHandler.init();
        com.canoestudio.retrofuturetrickytrials.common.WindBurst.FALL_AFTER_WIND_CHARGE.register();
        com.canoestudio.retrofuturetrickytrials.chambers.ChambersContent.preInit();
        com.canoestudio.retrofuturetrickytrials.palegarden.PaleGardenContent.preInit();
        // Boats are Backport Core's (boat/); ours saved before load as Core's.
        com.canoestudio.retrofuturetrickytrials.palegarden.boat.BoatContent.preInit();
        com.canoestudio.retrofuturetrickytrials.creaking.CreakingContent.preInit();
        com.canoestudio.retrofuturetrickytrials.resin.ResinContent.preInit();
        com.canoestudio.retrofuturetrickytrials.flora.FloraContent.preInit();
        com.canoestudio.retrofuturetrickytrials.tweaks.MoreTweaks.preInit();
        com.canoestudio.retrofuturetrickytrials.animals.AnimalsContent.preInit();
        com.canoestudio.retrofuturetrickytrials.ghast.GhastContent.preInit();
        com.canoestudio.retrofuturetrickytrials.shelf.ShelfContent.preInit();
        com.canoestudio.retrofuturetrickytrials.lookfeel.LookAndFeel.preInit();

        // Client-only setup lives in a class a dedicated server never loads. The call names no client
        // type, so this class verifies on a server - a guarded method here would not.
        if (event.getSide().isClient()) {
            com.canoestudio.retrofuturetrickytrials.client.ClientSetup.init();
            com.canoestudio.retrofuturetrickytrials.breeze.client.BreezeClient.init();
            com.canoestudio.retrofuturetrickytrials.bogged.client.BoggedClient.init();
            com.canoestudio.retrofuturetrickytrials.crafter.client.CrafterClient.init();
            com.canoestudio.retrofuturetrickytrials.trial.client.TrialFx.init();
            com.canoestudio.retrofuturetrickytrials.bundle.client.BundleClient.init();
            com.canoestudio.retrofuturetrickytrials.effects.client.EffectsClient.init();
            com.canoestudio.retrofuturetrickytrials.decor.client.DecorClient.init();
            com.canoestudio.retrofuturetrickytrials.palegarden.client.PaleGardenClient.init();
            com.canoestudio.retrofuturetrickytrials.creaking.client.CreakingClient.init();
            com.canoestudio.retrofuturetrickytrials.flora.client.FloraClient.init();
            com.canoestudio.retrofuturetrickytrials.animals.client.AnimalsClient.init();
            com.canoestudio.retrofuturetrickytrials.ghast.client.GhastClient.init();
            com.canoestudio.retrofuturetrickytrials.shelf.client.ShelfClient.init();
            com.canoestudio.retrofuturetrickytrials.tweaks.client.TweaksClient.init();
            com.canoestudio.retrofuturetrickytrials.locator.client.LocatorClient.init();
            com.canoestudio.retrofuturetrickytrials.coppergear.client.CopperGearClient.init();
            com.canoestudio.retrofuturetrickytrials.coppergolem.client.CopperGolemClient.init();
            com.canoestudio.retrofuturetrickytrials.spear.client.SpearClient.init();
            com.canoestudio.retrofuturetrickytrials.mace.client.MaceClient.init();
            com.canoestudio.retrofuturetrickytrials.resin.client.ResinClient.init();
            com.canoestudio.retrofuturetrickytrials.mounts.client.MountsClient.init();
            com.canoestudio.retrofuturetrickytrials.nautilus.client.NautilusClient.init();
        }
    }

    @Mod.EventHandler
    public void init(FMLInitializationEvent event) {
        com.canoestudio.retrofuturetrickytrials.common.Guis.init();
        com.canoestudio.retrofuturetrickytrials.common.VanillaAdvancements.init();
        com.canoestudio.retrofuturetrickytrials.copper.CopperContent.init();
        com.canoestudio.retrofuturetrickytrials.effects.EffectsContent.init();
        com.canoestudio.retrofuturetrickytrials.chambers.ChambersContent.init();
        com.canoestudio.retrofuturetrickytrials.palegarden.PaleGardenContent.init();
        com.canoestudio.retrofuturetrickytrials.animals.AnimalsContent.init();
        com.canoestudio.retrofuturetrickytrials.lookfeel.LookAndFeel.init();
        com.canoestudio.retrofuturetrickytrials.tweaks.EnderPearlChunks.init();
        com.canoestudio.retrofuturetrickytrials.ghast.DriedGhastSources.init();
        com.canoestudio.retrofuturetrickytrials.tweaks.SmallChanges.init();
        com.canoestudio.retrofuturetrickytrials.tweaks.MoreTweaks.init();
        com.canoestudio.retrofuturetrickytrials.locator.LocatorBar.init();
        com.canoestudio.retrofuturetrickytrials.coppergolem.CopperGolemEvents.init();
        com.canoestudio.retrofuturetrickytrials.nautilus.NautilusContent.init();
    }

    @Mod.EventHandler
    public void postInit(FMLPostInitializationEvent event) {
        com.canoestudio.retrofuturetrickytrials.bogged.BoggedContent.postInit();
        com.canoestudio.retrofuturetrickytrials.decor.DecorContent.postInit();
        com.canoestudio.retrofuturetrickytrials.flora.FloraContent.postInit();
        com.canoestudio.retrofuturetrickytrials.tweaks.SpawnChunks.postInit();
        com.canoestudio.retrofuturetrickytrials.mounts.MountsContent.postInit();
        com.canoestudio.retrofuturetrickytrials.nautilus.NautilusContent.postInit();
        com.canoestudio.retrofuturetrickytrials.tweaks.Leads.postInit();
    }

    @Mod.EventHandler
    public void loadComplete(net.minecraftforge.fml.common.event.FMLLoadCompleteEvent event) {
        com.canoestudio.retrofuturetrickytrials.mace.LittleMaidMace.install();
    }

    @Mod.EventHandler
    public void serverStarting(FMLServerStartingEvent event) {
    }

    @Mod.EventHandler
    public void serverAboutToStart(net.minecraftforge.fml.common.event.FMLServerAboutToStartEvent event) {
        if (com.canoestudio.retrofuturetrickytrials.trial.TrialContent.enabled()) {
            com.canoestudio.retrofuturetrickytrials.trial.TrialDataCheck.run();
        }
    }

    @Mod.EventHandler
    public void serverStarted(FMLServerStartedEvent event) {
        PatchCheck.runIfAsked();
        String selftest = System.getProperty(MOD_ID + ".selftest");
        if (selftest == null || selftest.isEmpty()) {
            return;
        }
        try {
            Class.forName("com.canoestudio.retrofuturetrickytrials.selftest.SelfTestRunner")
                    .getMethod("start", String.class).invoke(null, selftest);
        } catch (ReflectiveOperationException e) {
            LOGGER.error("SELFTEST DONE pass=0 fail=1: '{}' requested but the test classes are not in this build.", selftest, e);
            // A test run must always end, or it holds its port and its log files.
            net.minecraftforge.fml.common.FMLCommonHandler.instance().getMinecraftServerInstance().initiateShutdown();
        }
    }
}
