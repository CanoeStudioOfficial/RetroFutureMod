package com.canoestudio.retrofuturecore;

import com.canoestudio.retrofuturecore.config.ConfigImport;
import com.canoestudio.retrofuturecore.duplicate.DuplicateBlocks;
import com.canoestudio.retrofuturecore.migrate.FutureMcCommand;
import com.canoestudio.retrofuturecore.pose.PoseEvents;
import com.canoestudio.retrofuturecore.pose.PoseNetwork;
import com.canoestudio.retrofuturecore.presentation.Presentation;
import com.canoestudio.retrofuturecore.presentation.SpawnProgress;
import com.canoestudio.retrofuturecore.presentation.VersionedDefaults;

import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.event.FMLConstructionEvent;
import net.minecraftforge.fml.common.event.FMLInitializationEvent;
import net.minecraftforge.fml.common.event.FMLPostInitializationEvent;
import net.minecraftforge.fml.common.event.FMLPreInitializationEvent;
import net.minecraftforge.fml.common.event.FMLServerAboutToStartEvent;
import net.minecraftforge.fml.common.event.FMLServerStartedEvent;
import net.minecraftforge.fml.common.event.FMLServerStartingEvent;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

@Mod(
        modid = RetroFutureCore.MOD_ID,
        name = RetroFutureCore.MOD_NAME,
        version = RetroFutureCore.VERSION,
        acceptedMinecraftVersions = "[1.12.2]",
        // Waterlogging is Fluidlogged API's, on both sides, when it is installed, and Core's own otherwise (see
        // waterlog/). Optional: this only orders it first. Never bundled.
        dependencies = "after:fluidlogged_api@[3.3.3,)",
        // Its pose channel carries poses, and Core's swimming switch only to clients with 1.6.0 or later; a player
        // whose client lacks the library never swims by Core's own switch. Such a client can join a server with it.
        acceptableRemoteVersions = "*"
)
public final class RetroFutureCore {

    public static final String MOD_ID = "retrofuturecore";
    public static final String MOD_NAME = "RetroFutureCore";
    public static final String VERSION = "1.8.0";

    public static final Logger LOGGER = LogManager.getLogger(MOD_NAME);

    public RetroFutureCore() {
        // The "RetroFutureCore" section of crash reports (util/CrashCheck, with patch P93), for crashes while mods load.
        // Not in the coremod's injectData: FMLCommonHandler loads EventBus, too early for mixins on it.
        com.canoestudio.retrofuturecore.util.CrashCheck.register();
        ConfigImport.importOnce();
        // The backports' own biomes.weights lists into Core's one list (1.6.0), once per backport.
        com.canoestudio.retrofuturecore.config.BiomeWeightsImport.run();
    }

    @Mod.EventHandler
    public void construct(FMLConstructionEvent event) {
        // Core's own version-feel pieces (1.4.7), before any backport registers its own and before the startup reload.
        com.canoestudio.retrofuturecore.presentation.versions.CoreLooks.register();
        if (event.getSide().isClient()) {
            // P65B: Bloodmoon's lightmap tint fixed up after Bloodmoon's own transformer (Cleanroom's slots).
            com.canoestudio.retrofuturecore.asm.BloodmoonLightmapTransformer.register();
            com.canoestudio.retrofuturecore.client.ModernTextures.install();
            com.canoestudio.retrofuturecore.client.modernpacks.ModernPacks.install();
            com.canoestudio.retrofuturecore.presentation.client.VanillaAssetPack.install();
            com.canoestudio.retrofuturecore.presentation.client.HighContrastPack.install();
        }
    }

    @Mod.EventHandler
    public void preInit(FMLPreInitializationEvent event) {
        // The supplied blocks decide after every mod's lowest-priority block registration (supply/SuppliedBlocks.Late).
        com.canoestudio.retrofuturecore.supply.SuppliedBlocks.subscribeLate();
        // RLCraft Dregora's endgame biomes and sites for other world types (compat/dregora/).
        com.canoestudio.retrofuturecore.compat.dregora.DregoraWorlds.preInit();
        MinecraftForge.EVENT_BUS.register(new CoreConfig.EventHandler());
        // Blocks more than one backport needs, owned here since 1.5.1 (shared/, docs/SHARED_BLOCKS.md).
        com.canoestudio.retrofuturecore.shared.SharedBlocks.preInit();
        // Names the mods behind a world's missing blocks and items ("Backport check:", util/MissingModsCheck).
        MinecraftForge.EVENT_BUS.register(new com.canoestudio.retrofuturecore.util.MissingModsCheck());
        PoseNetwork.init();
        // 1.13's swimming as a shared rule (pose/Swimming): a backport's switch, or Core's movement.swimming.
        com.canoestudio.retrofuturecore.pose.Swimming.init();
        com.canoestudio.retrofuturecore.pose.CoreMoves.init();
        com.canoestudio.retrofuturecore.freeze.FreezeNetwork.init();
        // 1.6.0 data attachments: Core's capability on every entity, tile entity, chunk and world (attachment/).
        com.canoestudio.retrofuturecore.attachment.Attachments.init();
        com.canoestudio.retrofuturecore.speleothem.Speleothems.preInit();
        if (event.getSide().isClient()) {
            com.canoestudio.retrofuturecore.speleothem.client.SpeleothemClient.preInit();
            // 1.14's horse model with Core's 1.14 textures (horse/client/HorseLook).
            com.canoestudio.retrofuturecore.horse.client.HorseLook.preInit();
            // 1.19.3's vex model with Core's 1.19 textures (vex/client/VexLook).
            com.canoestudio.retrofuturecore.vex.client.VexLook.preInit();
            // Multi-box block outlines (shape/client/ShapeOutlines, 1.6.0).
            com.canoestudio.retrofuturecore.shape.client.ShapeOutlines.register();
            // The goat's renderer (goat/, since 1.6.0; registered only when a backport asks for the goat).
            com.canoestudio.retrofuturecore.goat.client.GoatClient.preInit();
        }
        MinecraftForge.EVENT_BUS.register(new com.canoestudio.retrofuturecore.freeze.FreezeEvents());
        com.canoestudio.retrofuturecore.settings.SettingsNetwork.init();
        com.canoestudio.retrofuturecore.presentation.CommandUsageNetwork.init();
        // The Game Rules screen's server side and Create World's chosen rules (gamerules/).
        com.canoestudio.retrofuturecore.gamerules.GameRulesNetwork.init();
        MinecraftForge.EVENT_BUS.register(new com.canoestudio.retrofuturecore.gamerules.NewWorldRules());
        MinecraftForge.EVENT_BUS.register(new com.canoestudio.retrofuturecore.gamerules.NewWorldDifficulty());
        com.canoestudio.retrofuturecore.recipe.book.SmeltingBooks.init();
        // Game events and vibrations, for every backport that requires them (gameevent/).
        com.canoestudio.retrofuturecore.gameevent.GameEventNetwork.init();
        com.canoestudio.retrofuturecore.worldgen.UndergroundBiomes.init();
        MinecraftForge.EVENT_BUS.register(new com.canoestudio.retrofuturecore.worldgen.UndergroundBiomes.Events());
        MinecraftForge.EVENT_BUS.register(new com.canoestudio.retrofuturecore.worldgen.DeferredPlacement.Events());
        net.minecraftforge.fml.common.registry.GameRegistry.registerWorldGenerator(
                new com.canoestudio.retrofuturecore.worldgen.DeferredPlacement.Generator(), Integer.MAX_VALUE);
        com.canoestudio.retrofuturecore.gameevent.AvoidVibrationTrigger.register();
        MinecraftForge.EVENT_BUS.register(new com.canoestudio.retrofuturecore.gameevent.GameEvents.Events());
        MinecraftForge.EVENT_BUS.register(new PoseEvents());
        com.canoestudio.retrofuturecore.attribute.CoreAttributes.preInit();
        if (event.getSide().isClient()) {
            com.canoestudio.retrofuturecore.attribute.client.AttributeClient.preInit();
        }
        MinecraftForge.EVENT_BUS.register(new com.canoestudio.retrofuturecore.mechanics.CreativeEating());
        MinecraftForge.EVENT_BUS.register(new com.canoestudio.retrofuturecore.mechanics.HorseFeeding());
        com.canoestudio.retrofuturecore.advancement.AdventuringTime.register();
        com.canoestudio.retrofuturecore.presentation.PingNetwork.init();
        // 1.21.6's locator bar: other players' waypoints, for the clients that ask (locator/).
        com.canoestudio.retrofuturecore.locator.LocatorBar.init();
        // 26.4: pausing cancels an item in use (a drawn bow no longer fires; mechanics/CancelUse).
        com.canoestudio.retrofuturecore.mechanics.CancelUse.init();
        // 1.20.3's /tick: the rate and the frozen state reach the client (command/tick/).
        com.canoestudio.retrofuturecore.command.tick.TickNetwork.init();
        // Today's jigsaw block: its screen's two packets (block/).
        com.canoestudio.retrofuturecore.block.JigsawNetwork.init();
        // 1.21.5's test blocks: their screens' packets, and the test runner's tick (block/, gametest/).
        com.canoestudio.retrofuturecore.block.TestBlocksNetwork.init();
        com.canoestudio.retrofuturecore.gametest.GameTestTicker.init();
        // 1.14's light update packet: light the server changes in a chunk its players have reaches them (light/).
        com.canoestudio.retrofuturecore.light.LightUpdates.init();
        MinecraftForge.EVENT_BUS.register(new com.canoestudio.retrofuturecore.light.LightUpdates.Events());
        MinecraftForge.EVENT_BUS.register(new com.canoestudio.retrofuturecore.light.LateLight.Events());
        // Core's light engine (lighting.engine, on by default; P123, light/LightEngine).
        com.canoestudio.retrofuturecore.light.LightEngine.init();
        MinecraftForge.EVENT_BUS.register(new com.canoestudio.retrofuturecore.light.LightEngine.Events());
        // 26.3's /swing: the animation and its duration reach the client (command/swing/).
        com.canoestudio.retrofuturecore.command.swing.Swings.init();
        MinecraftForge.EVENT_BUS.register(new com.canoestudio.retrofuturecore.command.tick.TickEvents());
        MinecraftForge.EVENT_BUS.register(new com.canoestudio.retrofuturecore.advancement.AdventuringTime.Events());
        // How Did We Get Here? with the effects the installed backports register (advancement/AllEffects).
        MinecraftForge.EVENT_BUS.register(new com.canoestudio.retrofuturecore.advancement.AllEffects.Events());
        MinecraftForge.EVENT_BUS.register(new com.canoestudio.retrofuturecore.advancement.MonsterHunter.Events());
        // Stone Age with 1.16's blackstone and 1.17's cobbled deepslate, whichever mod registered each (advancement/StoneAge).
        MinecraftForge.EVENT_BUS.register(new com.canoestudio.retrofuturecore.advancement.StoneAge.Events());
        MinecraftForge.EVENT_BUS.register(new SpawnProgress.Events());
        MinecraftForge.EVENT_BUS.register(new com.canoestudio.retrofuturecore.simulation.SimulationDistance.Events());
        MinecraftForge.EVENT_BUS.register(new com.canoestudio.retrofuturecore.simulation.HeldTicks.Events());
        // Vanilla's recipe unlocking for the backports' recipes (recipe/).
        MinecraftForge.EVENT_BUS.register(new com.canoestudio.retrofuturecore.recipe.RecipeUnlocks.Events());
        // Today's global loot modifiers: loot tables, block and mob drops, from code and data files (loot/, 1.6.0).
        com.canoestudio.retrofuturecore.loot.LootModifiers.init();
        // Rule 1: another backport's copies become their owner's when the owner is added to a world (ownership/).
        MinecraftForge.EVENT_BUS.register(new com.canoestudio.retrofuturecore.ownership.CopyRemapping());
        // Waterlogging, with Fluidlogged API or without it (waterlog/). Listening from here, never from inside a
        // registry event (see WaterlogMigration).
        com.canoestudio.retrofuturecore.waterlog.Waterlogging.init();
        // The overworld rules 1.13 and later share, applied by the newest installed backport (worldgen/).
        com.canoestudio.retrofuturecore.worldgen.ModernWorldgen.init();
        // Blocks another installed mod adds under its own names that the backports add too (duplicate/).
        com.canoestudio.retrofuturecore.duplicate.QuarkPairs.preInit();
        com.canoestudio.retrofuturecore.compat.DynamicTrees.preInit();
        // Every block name the structure files would place, before the block registry event (structure/ModernBlockScan).
        com.canoestudio.retrofuturecore.structure.ModernBlockScan.scan();
        // The family's boats and chest boats (boat/): the backports' old boats renamed as they load, and using one
        // places an entity (entity_place).
        com.canoestudio.retrofuturecore.boat.Boats.registerFixes();
        // 1.19's inventory key on a chest boat: the client asks for the boat's chest (boat/BoatNetwork).
        com.canoestudio.retrofuturecore.boat.BoatNetwork.init();
        // 1.15's copy_to_clipboard click action, so tellraw keeps it (presentation/CopyToClipboard).
        com.canoestudio.retrofuturecore.presentation.CopyToClipboard.init();
        com.canoestudio.retrofuturecore.gameevent.GameEventEmitters.addEntityPlacer(
                stack -> stack.getItem() instanceof com.canoestudio.retrofuturecore.boat.ItemWoodBoat);
        if (event.getSide().isClient()) {
            com.canoestudio.retrofuturecore.boat.client.RenderWoodBoat.register();
            com.canoestudio.retrofuturecore.boat.client.ChestBoatKey.init();
            // Leashed boats' ropes (boat/BoatLeash).
            com.canoestudio.retrofuturecore.boat.client.BoatLeashRender.init();
            if (com.canoestudio.retrofuturecore.waterlog.Waterlogging.isBuiltIn()) {
                // RetroFutureCore's own waterlogging, drawn and synced (waterlog/builtin/client).
                com.canoestudio.retrofuturecore.waterlog.builtin.client.WaterRender.init();
            }
            if (com.canoestudio.retrofuturecore.waterlog.Waterlogging.isAvailable()) {
                net.minecraftforge.common.MinecraftForge.EVENT_BUS.register(
                        new com.canoestudio.retrofuturecore.waterlog.builtin.client.WaterDebugLine());
            }
            com.canoestudio.retrofuturecore.pose.client.PoseClient.init();
            com.canoestudio.retrofuturecore.pose.client.SwimmingClient.init();
            com.canoestudio.retrofuturecore.freeze.client.FreezeClient.init();
            // Map decorations newer than 1.12.2, drawn from their own sprites (map/, patch P34).
            com.canoestudio.retrofuturecore.map.client.MapIconRenderer.init();
            com.canoestudio.retrofuturecore.presentation.client.PresentationClient.init();
            com.canoestudio.retrofuturecore.worldgen.client.UndergroundBiomesClient.init();
            com.canoestudio.retrofuturecore.settings.client.SettingsClient.init();
            com.canoestudio.retrofuturecore.recipe.book.client.ClientBooks.init();
            com.canoestudio.retrofuturecore.gameevent.client.VibrationClient.init();
            com.canoestudio.retrofuturecore.light.client.LightUpdatesClient.init();
            com.canoestudio.retrofuturecore.light.client.LightEngineClient.init();
            // 1.20's armor trims, worn and on item icons (smithing/).
            com.canoestudio.retrofuturecore.smithing.client.ArmorTrimsClient.init();
            // 1.21.5's spawn eggs, each its own texture (client.SpawnEggModels).
            com.canoestudio.retrofuturecore.client.SpawnEggModels.init();
            com.canoestudio.retrofuturecore.command.tick.client.ClientTicks.init();
            com.canoestudio.retrofuturecore.command.swing.client.ClientSwings.init();
            // 1.19.3's pick block on a spawner (creative/client/SpawnerPick).
            com.canoestudio.retrofuturecore.creative.client.SpawnerPick.init();
        }
    }

    @Mod.EventHandler
    public void init(FMLInitializationEvent event) {
        DuplicateBlocks.hideFromCreative();
        // The goat's natural spawning, with the settings of the backport that asked (goat/Goats).
        com.canoestudio.retrofuturecore.goat.Goats.init();
        // RLCraft Dregora made as another world type: its preset's missing content (compat/dregora/).
        com.canoestudio.retrofuturecore.compat.dregora.DregoraWorlds.init();
        if (event.getSide().isClient()) {
            com.canoestudio.retrofuturecore.presentation.client.PresentationClient.initLate();
            // The backports' items in vanilla's tabs, each by its vanilla neighbor (creative/).
            com.canoestudio.retrofuturecore.creative.client.CreativeTabsClient.install();
            // Item My Hold - Reforged holds flat block items as items, not as their blocks (compat/client/ItemMyHold).
            com.canoestudio.retrofuturecore.compat.client.ItemMyHold.init();
        }
        // Saved jigsaw pieces (bastions and the like) of every backport that uses Core's assembler.
        net.minecraft.world.gen.structure.MapGenStructureIO.registerStructureComponent(
                com.canoestudio.retrofuturecore.structure.JigsawPiece.class, "BCJigsaw");
        // Saved starts and pieces of the structures today's data files describe (structure/DataStructures).
        com.canoestudio.retrofuturecore.structure.DataStructures.registerSaveNames();
        // 1.12.2's structures under today's ids for /locate (each backport registers its own in its init).
        com.canoestudio.retrofuturecore.locate.VanillaLocate.register();
    }

    @Mod.EventHandler
    public void postInit(FMLPostInitializationEvent event) {
        com.canoestudio.retrofuturecore.pose.Swimming.postInit();
        com.canoestudio.retrofuturecore.compat.dregora.DregoraWorlds.postInit();
        DuplicateBlocks.removeLateRecipes();
        // World generators of another mod whose duplicate blocks are hidden.
        DuplicateBlocks.removeGenerators();
        // The backports' biomes to Realistic Terrain Generation, before it locks its list at load complete.
        com.canoestudio.retrofuturecore.terrain.RtgBiomes.postInit();
    }

    @Mod.EventHandler
    public void loadComplete(net.minecraftforge.fml.common.event.FMLLoadCompleteEvent event) {
        // Every backport's settings on Core's settings screen. Each backport keeps its own row in the mod list, so
        // Forge's mod-list search finds it; its Config button opens this screen on its own page.
        com.canoestudio.retrofuturecore.settings.RetroFutureSettings.build();
        // A mod that registered its own tile entity under a vanilla id (util/VanillaTileEntityIds) is named in the log.
        com.canoestudio.retrofuturecore.util.VanillaTileEntityIds.check("at load complete");
        // The other "Backport check:" lines (docs/TROUBLESHOOTING.md): block ids, replaced vanilla entries, skipped patches.
        com.canoestudio.retrofuturecore.util.IdUsage.check();
        com.canoestudio.retrofuturecore.util.VanillaReplacements.check();
        com.canoestudio.retrofuturecore.util.PatchCheck.check();
        // Structures from today's data files, after every backport registered the structures it generates itself.
        com.canoestudio.retrofuturecore.structure.DataStructures.load();
        // Other mods' structures on today's grids (spacing/), after every mod registered its world generators.
        com.canoestudio.retrofuturecore.spacing.StructureSpacing.load();
        // Today's tags (tag/Tags): each worked out once, so a missing entry is in the log now.
        com.canoestudio.retrofuturecore.tag.Tags.loadComplete();
        // What this game makes of each of those names (config/retrofuturecore/modern_blocks_report.txt).
        com.canoestudio.retrofuturecore.structure.ModernBlockScan.report();
        // Supplied tiles saved under Core's or an owner's id load as the block they belong to now (supply/tile, P97).
        com.canoestudio.retrofuturecore.supply.tile.SuppliedTiles.renames();
        if (Boolean.getBoolean("retrofuturecore.suppliedcheck")) {
            com.canoestudio.retrofuturecore.supply.SuppliedBlocks.checkLayouts();
        }
        if (event.getSide().isClient()) {
            com.canoestudio.retrofuturecore.presentation.client.PresentationClient.loadComplete();
            com.canoestudio.retrofuturecore.creative.client.CreativeTabsClient.loadComplete();
            com.canoestudio.retrofuturecore.smithing.client.ArmorTrimsClient.loadComplete();
            com.canoestudio.retrofuturecore.horse.client.HorseLook.loadComplete();
            com.canoestudio.retrofuturecore.vex.client.VexLook.loadComplete();
            com.canoestudio.retrofuturecore.client.modernpacks.ModernModels.install();
            // Which HUD mods draw bars the backports then leave alone.
            com.canoestudio.retrofuturecore.hud.HudCompat.log();
        }
    }

    @Mod.EventHandler
    public void serverAboutToStart(FMLServerAboutToStartEvent event) {
        SpawnProgress.start();
        // Again, for a mod that registers tile entities late.
        com.canoestudio.retrofuturecore.util.VanillaTileEntityIds.check("as the server starts");
        com.canoestudio.retrofuturecore.util.PatchCheck.check();
        // Generators a mod registered late get their gates too.
        com.canoestudio.retrofuturecore.spacing.WorldGenerators.apply();
        // No entity gets id 0, which 1.12.2's firework rocket cannot boost (mechanics/FirstEntityId).
        com.canoestudio.retrofuturecore.mechanics.FirstEntityId.skipZero();
        // 1.18's Simulation Distance: the client's option, or server.properties on a dedicated server (simulation/).
        com.canoestudio.retrofuturecore.simulation.SimulationDistance.serverAboutToStart(event.getServer());
        // A client applies them at its title screen; a dedicated server has none, so here.
        if (event.getSide().isServer()) {
            VersionedDefaults.apply(Presentation.installed(), null);
        }
    }

    @Mod.EventHandler
    public void serverStarting(FMLServerStartingEvent event) {
        event.registerServerCommand(new FutureMcCommand());
        com.canoestudio.retrofuturecore.recipe.RecipeUnlocks.serverStarting();
        // Today's /locate, in place of 1.12.2's (same name, so it replaces vanilla's).
        event.registerServerCommand(new com.canoestudio.retrofuturecore.locate.LocateCommand());
        // 1.15's /seed (click to copy), in place of 1.12.2's.
        event.registerServerCommand(new com.canoestudio.retrofuturecore.command.SeedCommand());
        // What scripts changed in the family's own systems (tweak/, docs/CRAFTTWEAKER.md).
        event.registerServerCommand(new com.canoestudio.retrofuturecore.tweak.TweaksCommand());
        // Today's copies of structures saved before (structure/ModernExport).
        event.registerServerCommand(new com.canoestudio.retrofuturecore.structure.StructureCommand());
        // /reload also reads the tags again (tag/ReloadCommand), as today's does.
        event.registerServerCommand(new com.canoestudio.retrofuturecore.tag.ReloadCommand());
        // Today's commands 1.12.2 lacks, each behind its own setting (command/).
        com.canoestudio.retrofuturecore.command.ModernCommands.serverStarting(event);
    }

    @Mod.EventHandler
    public void serverStopped(net.minecraftforge.fml.common.event.FMLServerStoppedEvent event) {
        com.canoestudio.retrofuturecore.command.ModernCommands.serverStopped();
        SpawnProgress.stop();
    }

    @Mod.EventHandler
    public void serverStarted(FMLServerStartedEvent event) {
        // With nothing prepared (1.21.9), a singleplayer world goes on to the chunks around the joining player.
        SpawnProgress.finish(!event.getSide().isServer());
        // RLCraft Dregora's biome quests, in a world of another world type (compat/dregora/).
        com.canoestudio.retrofuturecore.compat.dregora.DregoraWorlds.serverStarted();
        // Who generates the overworld, the nether and the end ("Backport check:", util/WorldGenCheck).
        com.canoestudio.retrofuturecore.util.WorldGenCheck.check();
        com.canoestudio.retrofuturecore.util.CrashCheck.selfTest();
        com.canoestudio.retrofuturecore.seedcheck.OverworldDump.serverStarted(
                net.minecraftforge.fml.common.FMLCommonHandler.instance().getMinecraftServerInstance());
    }
}
