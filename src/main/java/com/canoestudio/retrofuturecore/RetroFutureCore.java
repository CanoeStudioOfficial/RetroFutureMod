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

/**
 * Backport Core - the code and assets the update backports share.
 *
 * <p>Its own blocks are only today's jigsaw block ({@code block.CoreBlocks}); its entities are the family's boats.
 * What it holds (see {@code docs/API.md}):
 * <ul>
 * <li>{@code client.ModernTextures} - vanilla's textures as the newest installed backport's version has them, and the switch back to
 * 1.12.2's look ({@code textures.modernTextures}).</li>
 * <li>{@code duplicate.DuplicateBlocks} - hiding one half of each block pair two mods both add.</li>
 * <li>{@code migrate} - turning another mod's blocks and items into the backports' own, in a world
 * that still has that mod or one it has been taken out of. Each backport adds its own pairs.</li>
 * <li>{@code ownership.BlockOwnership} - which backport owns each shared block.</li>
 * <li>{@code smithing.SmithingUpgrades} - the netherite-style upgrades a smithing table reads.</li>
 * <li>{@code trade.TradeRegistry} - villager and wandering trader trades other mods add.</li>
 * <li>{@code terrain} - where the ground will be, before a chunk exists, on vanilla, superflat and
 * modded terrain: for laying out structures ahead of generation.</li>
 * <li>{@code structure} - today's structure files read into 1.12.2 blocks, structures scattered the
 * way today's game scatters them, and finding the nearest of a kind.</li>
 * <li>{@code waterlog} - 1.13's waterlogging for the family's blocks, through Fluidlogged API when it is installed.</li>
 * <li>{@code pose} - 1.14's player poses: the swimming pose and crawling, their hitbox and eyes, sent to
 * other players and drawn; and the movement hooks a backport's swimming rules use.</li>
 * <li>{@code worldgen} - seed parity: the structure placement table each backport fills with its version's
 * numbers (newest wins), and the overworld rules 1.13 and later share (biome search, hills seeding, 1.15's
 * biome zoom, temples on four grids).</li>
 * <li>{@code creative} - the backports' blocks and items in vanilla's creative tabs, each next to its vanilla
 * neighbor.</li>
 * <li>{@code presentation} - each version's look and feel (panorama, world-loading screen, options screens,
 * splashes, menu music, F3 keys, fog), following the newest installed backport.</li>
 * </ul>
 *
 * <p>Its own small coremod ({@code asm}, every patch in {@code docs/PATCHES.md}) gives the pose engine the
 * hooks 1.12.2 lacks; each patch does exactly what vanilla does until a backport turns its rules on. No
 * Mixin. It requires no other mod. Waterlogging is built in (waterlog/builtin); Fluidlogged API, when installed,
 * gives the blocks their water instead; it and every other mod are reached by name, behind a {@code Loader.isModLoaded} check.
 */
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
    public static final String VERSION = "1.9.1";

    public static final Logger LOGGER = LogManager.getLogger(MOD_NAME);

    /**
     * FML builds this before it reads this mod's config for the first time, which is the one moment
     * an older mod's setting can become this one's default (see {@link ConfigImport}).
     */
    public RetroFutureCore() {
        // The "RetroFutureCore" section of crash reports (util/CrashCheck, with patch P93), for crashes while mods load.
        // Not in the coremod's injectData: FMLCommonHandler loads EventBus, too early for mixins on it.
        com.canoestudio.retrofuturecore.util.CrashCheck.register();
        ConfigImport.importOnce();
        ConfigImport.keepResourcePacksOff();
        // The backports' own biomes.weights lists into Core's one list (1.6.0), once per backport.
        com.canoestudio.retrofuturecore.config.BiomeWeightsImport.run();
    }

    /**
     * The texture packs go in before FML's one resource load ahead of pre-init - see ModernTextures.
     * The call names no client type, so a dedicated server never loads that class.
     */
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
            com.canoestudio.retrofuturecore.sound.client.MojangAssets.install();
            com.canoestudio.retrofuturecore.client.modernpacks.ModernNamesPack.install();
            com.canoestudio.retrofuturecore.datapack.client.PackBannerPatterns.install();
            com.canoestudio.retrofuturecore.presentation.versions.client.Look115Client.start();
            com.canoestudio.retrofuturecore.presentation.client.HighContrastPack.install();
        }
    }

    @Mod.EventHandler
    public void preInit(FMLPreInitializationEvent event) {
        net.minecraftforge.common.MinecraftForge.EVENT_BUS.register(new com.canoestudio.retrofuturecore.recipe.PackRecipes());
        com.canoestudio.retrofuturecore.advancement.PackAdvancements.preInit();
        // Data pack enchantments (enchantment/ModernEnchantments): new ones register after every mod's, effects run on events.
        com.canoestudio.retrofuturecore.enchantment.ModernEnchantments.preInit();
        // Pack functions and today's command engine (mcfunction/): the tick hook and /forceload's chunk tickets.
        com.canoestudio.retrofuturecore.mcfunction.ModernFunctions.preInit();
        // The supplied blocks decide after every mod's lowest-priority block registration (supply/SuppliedBlocks.Late).
        com.canoestudio.retrofuturecore.supply.SuppliedBlocks.subscribeLate();
        // RLCraft Dregora's endgame biomes and sites for other world types (compat/dregora/).
        com.canoestudio.retrofuturecore.compat.dregora.DregoraWorlds.preInit();
        MinecraftForge.EVENT_BUS.register(new CoreConfig.EventHandler());
        // Blocks more than one backport needs, owned here since 1.5.1 (shared/, docs/SHARED_BLOCKS.md).
        com.canoestudio.retrofuturecore.shared.SharedBlocks.preInit();
        // Names the mods behind a world's missing blocks and items ("RetroFuture check:", util/MissingModsCheck).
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
            // Data packs' display entities and light block (emulated/, since 1.9.0).
            com.canoestudio.retrofuturecore.emulated.client.EmulatedClient.preInit();
            // 1.19.4's interaction entity, for pack functions (mcfunction/entity).
            com.canoestudio.retrofuturecore.mcfunction.entity.client.InteractionClient.preInit();
            // 1.14's horse model with Core's 1.14 textures (horse/client/HorseLook).
            com.canoestudio.retrofuturecore.horse.client.HorseLook.preInit();
            // 1.19.3's vex model with Core's 1.19 textures (vex/client/VexLook).
            com.canoestudio.retrofuturecore.vex.client.VexLook.preInit();
            // Multi-box block outlines (shape/client/ShapeOutlines, 1.6.0).
            com.canoestudio.retrofuturecore.shape.client.ShapeOutlines.register();
            // The goat's renderer (goat/, since 1.6.0; registered only when a backport asks for the goat).
            com.canoestudio.retrofuturecore.goat.client.GoatClient.preInit();
            // Data packs' biomes and dimensions: fog, sky, water, particles, sounds, music.
            com.canoestudio.retrofuturecore.worldgen.pack.host.client.PackLooks.preInit();
            com.canoestudio.retrofuturecore.mcfunction.client.BiomeClient.init();
        }
        MinecraftForge.EVENT_BUS.register(new com.canoestudio.retrofuturecore.freeze.FreezeEvents());
        MinecraftForge.EVENT_BUS.register(new com.canoestudio.retrofuturecore.entity.GolemStep());
        MinecraftForge.EVENT_BUS.register(new com.canoestudio.retrofuturecore.entity.GolemFight());
        MinecraftForge.EVENT_BUS.register(new com.canoestudio.retrofuturecore.entity.HangingRules());
        MinecraftForge.EVENT_BUS.register(new com.canoestudio.retrofuturecore.entity.LeadSync());
        MinecraftForge.EVENT_BUS.register(new com.canoestudio.retrofuturecore.worn.Equippables());
        MinecraftForge.EVENT_BUS.register(new com.canoestudio.retrofuturecore.worn.EquipSounds());
        com.canoestudio.retrofuturecore.worn.AnimalGear.init();
        com.canoestudio.retrofuturecore.settings.SettingsNetwork.init();
        com.canoestudio.retrofuturecore.presentation.CommandUsageNetwork.init();
        // The Game Rules screen's server side and Create World's chosen rules (gamerules/).
        com.canoestudio.retrofuturecore.gamerules.GameRulesNetwork.init();
        // World data packs' recipes and tags to clients with Core (datapack/WorldPackSync, Phase 9).
        com.canoestudio.retrofuturecore.datapack.WorldPackSync.init();
        com.canoestudio.retrofuturecore.datapack.WorldEntries.init();
        com.canoestudio.retrofuturecore.worldgen.pack.host.PackWorlds.init();
        // Players without Core, or with an older one, in a world whose packs add entries (join/, since 1.9.0).
        com.canoestudio.retrofuturecore.join.ClientViews.init();
        com.canoestudio.retrofuturecore.enchantment.ModernEnchantments.initSync();
        com.canoestudio.retrofuturecore.datapack.registry.RegistrySync.init();
        com.canoestudio.retrofuturecore.tag.PackTagOres.init();
        com.canoestudio.retrofuturecore.recipe.MachineRecipes.init();
        // Dialogs from data packs and /dialog (emulated/dialog, since 1.9.0).
        com.canoestudio.retrofuturecore.emulated.dialog.Dialogs.init();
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
        com.canoestudio.retrofuturecore.mcfunction.BiomeNetwork.init();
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
        // 1.21.4: the joining player is not ticked or hurt while the client's join screen covers the view.
        MinecraftForge.EVENT_BUS.register(new com.canoestudio.retrofuturecore.presentation.JoinShield.Events());
        MinecraftForge.EVENT_BUS.register(new com.canoestudio.retrofuturecore.simulation.SimulationDistance.Events());
        MinecraftForge.EVENT_BUS.register(new com.canoestudio.retrofuturecore.simulation.HeldTicks.Events());
        // Vanilla's recipe unlocking for the backports' recipes (recipe/).
        MinecraftForge.EVENT_BUS.register(new com.canoestudio.retrofuturecore.recipe.RecipeUnlocks.Events());
        // The family's modern items under the Farmer's Delight Legacy family's ore names (compat/DelightOres).
        MinecraftForge.EVENT_BUS.register(new com.canoestudio.retrofuturecore.compat.DelightOres.Events());
        // Today's global loot modifiers: loot tables, block and mob drops, from code and data files (loot/, 1.6.0).
        com.canoestudio.retrofuturecore.loot.LootModifiers.init();
        // The modern loot tables scripts can change (loot/LootTableTweaks, mods.retrofuture.LootTables).
        com.canoestudio.retrofuturecore.tweak.RecipeTweaks.register(
                com.canoestudio.retrofuturecore.tweak.RecipeTweaks.LOOT_TABLES, RetroFutureCore.MOD_ID,
                com.canoestudio.retrofuturecore.loot.LootTableTweaks::probe);
        // Rule 1: another backport's copies become their owner's when the owner is added to a world (ownership/).
        MinecraftForge.EVENT_BUS.register(new com.canoestudio.retrofuturecore.ownership.CopyRemapping());
        // Waterlogging, with Fluidlogged API or without it (waterlog/). Listening from here, never from inside a
        // registry event (see WaterlogMigration).
        com.canoestudio.retrofuturecore.waterlog.Waterlogging.init();
        // The overworld rules 1.13 and later share, applied by the newest installed backport (worldgen/).
        com.canoestudio.retrofuturecore.worldgen.ModernWorldgen.init();
        com.canoestudio.retrofuturecore.worldgen.FlatGenerators.init();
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
        // Jukeboxes that play data packs' songs from any item (mechanics/Jukeboxes).
        com.canoestudio.retrofuturecore.mechanics.Jukeboxes.init();
        com.canoestudio.retrofuturecore.gameevent.GameEventEmitters.addEntityPlacer(
                stack -> stack.getItem() instanceof com.canoestudio.retrofuturecore.boat.ItemWoodBoat);
        if (event.getSide().isClient()) {
            com.canoestudio.retrofuturecore.boat.client.RenderWoodBoat.register();
            com.canoestudio.retrofuturecore.boat.client.ChestBoatKey.init();
            // Leashed boats' ropes (boat/BoatLeash).
            com.canoestudio.retrofuturecore.boat.client.BoatLeashRender.init();
            if (com.canoestudio.retrofuturecore.waterlog.Waterlogging.isBuiltIn()) {
                // Backport Core's own waterlogging, drawn and synced (waterlog/builtin/client).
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
            com.canoestudio.retrofuturecore.worldgen.client.FlatPresetsClient.init();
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
            // 26.3's /posteffect, drawn with 1.12.2's shader group (mcfunction/client/PostEffectsClient).
            com.canoestudio.retrofuturecore.mcfunction.client.PostEffectsClient.init();
            com.canoestudio.retrofuturecore.mechanics.client.JukeboxClient.init();
            // 1.19.3's pick block on a spawner (creative/client/SpawnerPick).
            com.canoestudio.retrofuturecore.creative.client.SpawnerPick.init();
        }
    }

    /** Every mod's blocks are registered and none has been listed anywhere yet. */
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

    /** Recipes another mod added after the recipe registry event. */
    @Mod.EventHandler
    public void postInit(FMLPostInitializationEvent event) {
        com.canoestudio.retrofuturecore.pose.Swimming.postInit();
        com.canoestudio.retrofuturecore.compat.dregora.DregoraWorlds.postInit();
        DuplicateBlocks.removeLateRecipes();
        // Data packs' c:, forge: and vanilla item tags into the Ore Dictionary, before pack smelting reads ore names.
        com.canoestudio.retrofuturecore.tag.PackTagOres.postInit();
        com.canoestudio.retrofuturecore.recipe.PackRecipes.postInit();
        // World generators of another mod whose duplicate blocks are hidden.
        DuplicateBlocks.removeGenerators();
        // The backports' biomes to Realistic Terrain Generation, before it locks its list at load complete.
        com.canoestudio.retrofuturecore.terrain.RtgBiomes.postInit();
        // The backports' items get EMC in ProjectE.
        com.canoestudio.retrofuturecore.compat.ProjectEValues.postInit();
    }

    /** Every mod has loaded: the backports' vanilla text and assets go into the client's languages and textures. */
    @Mod.EventHandler
    public void loadComplete(net.minecraftforge.fml.common.event.FMLLoadCompleteEvent event) {
        // Every backport's settings on Core's settings screen. Each backport keeps its own row in the mod list, so
        // Forge's mod-list search finds it; its Config button opens this screen on its own page.
        com.canoestudio.retrofuturecore.settings.RetroFutureSettings.build();
        // A mod that registered its own tile entity under a vanilla id (util/VanillaTileEntityIds) is named in the log.
        com.canoestudio.retrofuturecore.util.VanillaTileEntityIds.check("at load complete");
        // The other "RetroFuture check:" lines (docs/TROUBLESHOOTING.md): block ids, replaced vanilla entries, skipped patches.
        com.canoestudio.retrofuturecore.util.IdUsage.check();
        com.canoestudio.retrofuturecore.util.VanillaReplacements.check();
        com.canoestudio.retrofuturecore.util.PatchCheck.check();
        // Structures from today's data files, after every backport registered the structures it generates itself.
        // Each of these reads the drop-in packs through: their folders are read once for all (datapack/PackFolders).
        com.canoestudio.retrofuturecore.datapack.PackFolders.<RuntimeException>once(() -> {
            com.canoestudio.retrofuturecore.structure.DataStructures.load();
            // Other mods' structures on today's grids (spacing/), after every mod registered its world generators.
            com.canoestudio.retrofuturecore.spacing.StructureSpacing.load();
            // Today's tags (tag/Tags): each worked out once, so a missing entry is in the log now.
            com.canoestudio.retrofuturecore.tag.Tags.loadComplete();
            // Data-driven registries (datapack/registry): variants, trims, paintings, banners, songs, damage types,
            // trades. Before the client's trim atlas below.
            com.canoestudio.retrofuturecore.datapack.registry.DataRegistries.load();
            // Data pack enchantment values from the global packs, once the tags are known.
            com.canoestudio.retrofuturecore.enchantment.ModernEnchantments.load(false);
        });
        // Today's translation keys for vanilla's names, which packs write in text (mcfunction/text/ModernKeys).
        if (event.getSide().isClient()) {
            com.canoestudio.retrofuturecore.mcfunction.client.ModernKeysClient.loadComplete();
        } else {
            com.canoestudio.retrofuturecore.mcfunction.text.ModernKeys.apply();
        }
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

    /** The world-loading grid records the spawn area from here (integrated and dedicated servers alike). */
    @Mod.EventHandler
    public void serverAboutToStart(FMLServerAboutToStartEvent event) {
        SpawnProgress.start();
        com.canoestudio.retrofuturecore.recipe.RecipeOrder.reset();
        // Smithing and stonecutter recipes for ProjectE, which works out its values when the server starts.
        com.canoestudio.retrofuturecore.compat.ProjectEValues.tableRecipes();
        // Again, for a mod that registers tile entities late.
        com.canoestudio.retrofuturecore.util.VanillaTileEntityIds.check("as the server starts");
        com.canoestudio.retrofuturecore.util.PatchCheck.check();
        // Generators a mod registered late get their gates too.
        com.canoestudio.retrofuturecore.spacing.WorldGenerators.apply();
        // This world's data packs, before its first chunks (datapack/WorldPacks).
        com.canoestudio.retrofuturecore.datapack.WorldPacks.serverAboutToStart(event.getServer());
        // No entity gets id 0, which 1.12.2's firework rocket cannot boost (mechanics/FirstEntityId).
        com.canoestudio.retrofuturecore.mechanics.FirstEntityId.skipZero();
        // Mined statistics for blocks 1.12.2 keeps none for, before the scoreboard loads.
        com.canoestudio.retrofuturecore.mcfunction.ModernStats.serverAboutToStart();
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
        // Data pack enchantment values, with this world's packs.
        com.canoestudio.retrofuturecore.enchantment.ModernEnchantments.load(true);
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
        // The server-only data-driven registries (trades, damage types) with this world's packs.
        com.canoestudio.retrofuturecore.datapack.registry.DataRegistries.reloadServer();
        // Canonical dumps of recipes, loot, tags, trades and advancements, for comparing builds (datapack/dump).
        event.registerServerCommand(new com.canoestudio.retrofuturecore.datapack.dump.DumpCommand());
        // LootTableTweaker's /dumploot: every modern and 1.12.2 table as a pool/entry/item/weight table (loot/LootTableDump).
        event.registerServerCommand(new com.canoestudio.retrofuturecore.loot.DumpLootCommand());
        // Today's /datapack over Core's data packs (datapack/), with dataPacks.enabled.
        if (com.canoestudio.retrofuturecore.datapack.PackRepository.active()) {
            event.registerServerCommand(new com.canoestudio.retrofuturecore.datapack.DatapackCommand());
        }
        // Today's commands 1.12.2 lacks, each behind its own setting (command/).
        com.canoestudio.retrofuturecore.command.ModernCommands.serverStarting(event);
        // The world's own data packs' recipes and tags (datapack/WorldPacks, Phase 9).
        com.canoestudio.retrofuturecore.datapack.WorldPacks.serverStarting(event.getServer());
        if (com.canoestudio.retrofuturecore.emulated.EmulatedContent.active()) {
            event.registerServerCommand(new com.canoestudio.retrofuturecore.emulated.dialog.DialogCommand());
        }
        // /function, /reload, /trigger and /modern for pack functions (mcfunction/); the engine starts in serverStarted.
        com.canoestudio.retrofuturecore.mcfunction.ModernFunctions.serverStarting(event);
    }

    /** Before the server saves its players and worlds: online players' ender pearls go into their data (pearl/EnderPearls). */
    @Mod.EventHandler
    public void serverStopping(net.minecraftforge.fml.common.event.FMLServerStoppingEvent event) {
        com.canoestudio.retrofuturecore.pearl.EnderPearls.serverStopping();
    }

    @Mod.EventHandler
    public void serverStopped(net.minecraftforge.fml.common.event.FMLServerStoppedEvent event) {
        com.canoestudio.retrofuturecore.command.ModernCommands.serverStopped();
        com.canoestudio.retrofuturecore.loot.LootTableDump.clear();
        com.canoestudio.retrofuturecore.datapack.WorldPacks.serverStopped();
        com.canoestudio.retrofuturecore.mcfunction.ModernFunctions.serverStopped();
        com.canoestudio.retrofuturecore.datapack.PackRepository.reload();
        com.canoestudio.retrofuturecore.enchantment.ModernEnchantments.load(false);
        SpawnProgress.stop();
        // Last: the client may be waiting for this server (mechanics/QuitHang).
        com.canoestudio.retrofuturecore.mechanics.QuitHang.serverStopped(
                net.minecraftforge.fml.common.FMLCommonHandler.instance().getMinecraftServerInstance());
    }

    /** Also starts {@code -Dretrofuturecore.seeddump=<folder>}: the overworld's seed-parity dump (a dev tool). */
    @Mod.EventHandler
    public void serverStarted(FMLServerStartedEvent event) {
        com.canoestudio.retrofuturecore.compat.ProjectEValues.serverStarted();
        // With nothing prepared (1.21.9), a singleplayer world goes on to the chunks around the joining player.
        SpawnProgress.finish(!event.getSide().isServer());
        // RLCraft Dregora's biome quests, in a world of another world type (compat/dregora/).
        com.canoestudio.retrofuturecore.compat.dregora.DregoraWorlds.serverStarted();
        // Who generates the overworld, the nether and the end ("RetroFuture check:", util/WorldGenCheck).
        com.canoestudio.retrofuturecore.util.WorldGenCheck.check();
        com.canoestudio.retrofuturecore.util.CrashCheck.selfTest();
        // Today's command engine, once every mod's commands exist; then the packs' functions (mcfunction/).
        com.canoestudio.retrofuturecore.mcfunction.ModernFunctions.serverStarted(
                net.minecraftforge.fml.common.FMLCommonHandler.instance().getMinecraftServerInstance());
        com.canoestudio.retrofuturecore.datapack.WorldPacks.serverStarted();
        com.canoestudio.retrofuturecore.seedcheck.OverworldDump.serverStarted(
                net.minecraftforge.fml.common.FMLCommonHandler.instance().getMinecraftServerInstance());
    }
}
