package com.canoestudio.retrofuturenetherupdate;

import com.canoestudio.retrofuturecore.worldgen.BiomeWeights;
import com.canoestudio.retrofuturenetherupdate.common.Content;
import com.canoestudio.retrofuturenetherupdate.network.NetworkHandler;

import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.event.FMLInitializationEvent;
import net.minecraftforge.fml.common.event.FMLPostInitializationEvent;
import net.minecraftforge.fml.common.event.FMLPreInitializationEvent;
import net.minecraftforge.fml.common.event.FMLServerStartedEvent;
import net.minecraftforge.fml.common.event.FMLLoadCompleteEvent;
import net.minecraftforge.fml.common.event.FMLServerStartingEvent;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

@Mod(
        modid = RetroFutureNetherUpdate.MOD_ID,
        name = RetroFutureNetherUpdate.MOD_NAME,
        version = RetroFutureNetherUpdate.VERSION,
        acceptedMinecraftVersions = "[1.12.2]",
        // Loaded before quark, so recipes are listed first: its trapdoor recipe takes any planks, and listed
        // ahead of this mod's it turned this mod's planks into oak trapdoors instead of their own.
        // Newer releases, read by Forge's update check and Backport Core's settings screen.
        dependencies = "required-after:retrofuturecore@[1.8.0,);after:golems;before:quark"
)
public final class RetroFutureNetherUpdate {

    public static final String MOD_ID = "retrofuturenetherupdate";
    public static final String MOD_NAME = "RetroFuture Nether Update";
    public static final String VERSION = "1.4.0";

    public static final Logger LOGGER = LogManager.getLogger(MOD_NAME);

    public static final BiomeWeights BIOME_WEIGHTS = BiomeWeights.of(MOD_ID)
            .register("nether_wastes", 1.0D, "minecraft:netherrack", BiomeWeights.Dimension.NETHER)
            .register("crimson_forest", 1.0D, "retrofuturenetherupdate:crimson_nylium", BiomeWeights.Dimension.NETHER)
            .register("warped_forest", 1.0D, "retrofuturenetherupdate:warped_nylium", BiomeWeights.Dimension.NETHER)
            .register("soul_sand_valley", 1.0D, "minecraft:soul_sand", BiomeWeights.Dimension.NETHER)
            .register("basalt_deltas", 1.0D, "retrofuturenetherupdate:basalt", BiomeWeights.Dimension.NETHER);

    @Mod.Instance(MOD_ID)
    public static RetroFutureNetherUpdate instance;

    public RetroFutureNetherUpdate() {
        // Renamed settings, rewritten in the file before Forge first reads it into ModConfig.
        ConfigMigration.run();
    }

    @Mod.EventHandler
    public void preInit(FMLPreInitializationEvent event) {
        // This mod's spawn eggs in Miscellaneous where vanilla lists each mob's (Backport Core's creative
        // placement).
        com.canoestudio.retrofuturecore.creative.CreativePlacement.placeSpawnEggs(MOD_ID);
        // The soul campfire applies mods.retrofuture.Campfire (Backport Core's docs/CRAFTTWEAKER.md).
        com.canoestudio.retrofuturecore.tweak.RecipeTweaks.register(com.canoestudio.retrofuturecore.tweak.RecipeTweaks.CAMPFIRE,
                MOD_ID, args -> com.canoestudio.retrofuturenetherupdate.soul.campfire.SoulCampfireRecipes.probe(args));
        // 1.16's overworld structure placement numbers, for Backport Core's table (seed parity with 1.16.5).
        com.canoestudio.retrofuturenetherupdate.worldgen.Placement116.register();
        NetworkHandler.init();
        com.canoestudio.retrofuturenetherupdate.lookfeel.LookAndFeel.preInit();
        com.canoestudio.retrofuturenetherupdate.common.Triggers.init();
        // Family Rule 1: this mod's blocks are claimed here, before any registry event. Claimed only inside the
        // block registry event, a mod that copies one (Trails & Tales' chain) and happened to load first saw no
        // owner and registered its copy beside ours. The registry events still claim them too; that is harmless.
        for (String[] names : new String[][] {com.canoestudio.retrofuturenetherupdate.blocks.BlocksContent.NAMES,
                com.canoestudio.retrofuturenetherupdate.fungus.FungusContent.names().toArray(new String[0]),
                com.canoestudio.retrofuturenetherupdate.netherite.NetheriteContent.NAMES,
                com.canoestudio.retrofuturenetherupdate.soul.SoulContent.NAMES,
                com.canoestudio.retrofuturenetherupdate.stone.StoneContent.NAMES}) {
            com.canoestudio.retrofuturecore.ownership.BlockOwnership.declare(MOD_ID, names);
        }
        com.canoestudio.retrofuturenetherupdate.owned.OwnedContent.preInit();
        com.canoestudio.retrofuturenetherupdate.mobs.MobsContent.preInit();
        com.canoestudio.retrofuturenetherupdate.changes.ChangesContent.preInit();
        com.canoestudio.retrofuturenetherupdate.structure.StructureContent.preInit();
        com.canoestudio.retrofuturenetherupdate.common.FutureMcPairs.preInit();
        net.minecraftforge.fml.common.network.NetworkRegistry.INSTANCE.registerGuiHandler(this,
                new com.canoestudio.retrofuturenetherupdate.common.GuiHandler());

        // Client-only setup lives in a class a dedicated server never loads. The call names no client
        // type, so this class verifies on a server - a guarded method here would not.
        if (event.getSide().isClient()) {
            com.canoestudio.retrofuturenetherupdate.client.ClientSetup.init();
        }
    }

    @Mod.EventHandler
    public void init(FMLInitializationEvent event) {
        Content.COMPOST.handOver();
        com.canoestudio.retrofuturenetherupdate.common.Smelting.init();
        com.canoestudio.retrofuturenetherupdate.blocks.BlocksContent.init();
        com.canoestudio.retrofuturenetherupdate.netherite.NetheriteContent.init();
        com.canoestudio.retrofuturenetherupdate.changes.ChangesContent.init();
        com.canoestudio.retrofuturenetherupdate.piglin.PiglinContent.init();
        com.canoestudio.retrofuturenetherupdate.structure.StructureContent.init();
        com.canoestudio.retrofuturenetherupdate.compat.ExtraGolemsCompat.init();
    }

    @Mod.EventHandler
    public void postInit(FMLPostInitializationEvent event) {
        com.canoestudio.retrofuturenetherupdate.strider.StriderContent.postInit();
        com.canoestudio.retrofuturenetherupdate.biome.BiomeContent.postInit();
        com.canoestudio.retrofuturenetherupdate.common.FutureMcPairs.postInit();
        com.canoestudio.retrofuturenetherupdate.compat.NethersDelightCompat.postInit();
    }

    @Mod.EventHandler
    public void loadComplete(FMLLoadCompleteEvent event) {
        com.canoestudio.retrofuturenetherupdate.fungus.FungusContent.noCharcoal();
    }

    @Mod.EventHandler
    public void serverStarting(FMLServerStartingEvent event) {
        if (com.canoestudio.retrofuturenetherupdate.biome.BiomeContent.enabled()) {
            event.registerServerCommand(new com.canoestudio.retrofuturenetherupdate.biome.NetherBiomesCommand());
        }
    }

    @Mod.EventHandler
    public void serverStopped(net.minecraftforge.fml.common.event.FMLServerStoppedEvent event) {
        if (com.canoestudio.retrofuturenetherupdate.biome.BiomeContent.enabled()) {
            com.canoestudio.retrofuturenetherupdate.biome.NetherMode.reset();
        }
    }

    @Mod.EventHandler
    public void serverStarted(FMLServerStartedEvent event) {
        String selftest = System.getProperty(MOD_ID + ".selftest");
        // "babyrender" is a client test that opens its own world (ClientBabyRenderTest): no server tests run in it.
        if (selftest == null || selftest.isEmpty() || "babyrender".equals(selftest)) {
            return;
        }
        try {
            Class.forName("com.canoestudio.retrofuturenetherupdate.selftest.SelfTestRunner")
                    .getMethod("start", String.class).invoke(null, selftest);
        } catch (ReflectiveOperationException e) {
            LOGGER.error("SELFTEST DONE pass=0 fail=1: '{}' requested but the test classes are not in this build.", selftest, e);
            // A test run must always end, or it holds its port and its log files.

            net.minecraftforge.fml.common.FMLCommonHandler.instance().getMinecraftServerInstance().initiateShutdown();
        }
    }
}
