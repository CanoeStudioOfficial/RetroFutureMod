package com.canoestudio.retrofuturecore;

import com.canoestudio.retrofuturevillageandpillage.RetroFutureVillageAndPillage;

import com.canoestudio.retrofutureupdateaquatic.RetroFutureUpdateAquatic;

import com.canoestudio.retrofuturetrickytrials.RetroFutureTrickyTrials;

import com.canoestudio.retrofuturetrailsandtales.RetroFutureTrailsAndTales;

import com.canoestudio.retrofuturethewildupdate.RetroFutureWildUpdate;

import com.canoestudio.retrofuturenetherupdate.RetroFutureNetherUpdate;

import com.canoestudio.retrofuturelushcave.RetroFutureLushCave;

import com.canoestudio.retrofuturegamedrops.RetroFutureGameDrops;

import com.canoestudio.retrofuturebuzzybees.RetroFutureBuzzyBees;

import com.canoestudio.retrofuturecore.loot.LootTableDump;
import com.canoestudio.retrofuturecore.loot.DumpLootCommand;
import com.canoestudio.retrofuturecore.loot.LootTableTweaks;
import com.canoestudio.retrofuturecore.tweak.RecipeTweaks;
import com.canoestudio.retrofuturecore.advancement.AdventuringTime;
import com.canoestudio.retrofuturecore.advancement.AllEffects;
import com.canoestudio.retrofuturecore.advancement.MonsterHunter;
import com.canoestudio.retrofuturecore.advancement.PackAdvancements;
import com.canoestudio.retrofuturecore.advancement.StoneAge;
import com.canoestudio.retrofuturecore.asm.BloodmoonLightmapTransformer;
import com.canoestudio.retrofuturecore.attachment.Attachments;
import com.canoestudio.retrofuturecore.attribute.CoreAttributes;
import com.canoestudio.retrofuturecore.attribute.client.AttributeClient;
import com.canoestudio.retrofuturecore.block.JigsawNetwork;
import com.canoestudio.retrofuturecore.block.TestBlocksNetwork;
import com.canoestudio.retrofuturecore.boat.BoatNetwork;
import com.canoestudio.retrofuturecore.boat.Boats;
import com.canoestudio.retrofuturecore.boat.ItemWoodBoat;
import com.canoestudio.retrofuturecore.boat.client.BoatLeashRender;
import com.canoestudio.retrofuturecore.boat.client.ChestBoatKey;
import com.canoestudio.retrofuturecore.boat.client.RenderWoodBoat;
import com.canoestudio.retrofuturecore.client.ModernTextures;
import com.canoestudio.retrofuturecore.client.SpawnEggModels;
import com.canoestudio.retrofuturecore.client.modernpacks.ModernModels;
import com.canoestudio.retrofuturecore.client.modernpacks.ModernNamesPack;
import com.canoestudio.retrofuturecore.client.modernpacks.ModernPacks;
import com.canoestudio.retrofuturecore.client.modernpacks.PackSounds;
import com.canoestudio.retrofuturecore.command.ModernCommands;
import com.canoestudio.retrofuturecore.command.SeedCommand;
import com.canoestudio.retrofuturecore.command.swing.Swings;
import com.canoestudio.retrofuturecore.command.swing.client.ClientSwings;
import com.canoestudio.retrofuturecore.command.tick.TickEvents;
import com.canoestudio.retrofuturecore.command.tick.TickNetwork;
import com.canoestudio.retrofuturecore.command.tick.client.ClientTicks;
import com.canoestudio.retrofuturecore.compat.DelightOres;
import com.canoestudio.retrofuturecore.compat.DynamicTrees;
import com.canoestudio.retrofuturecore.compat.ProjectEValues;
import com.canoestudio.retrofuturecore.compat.client.ItemMyHold;
import com.canoestudio.retrofuturecore.compat.dregora.DregoraWorlds;
import com.canoestudio.retrofuturecore.config.BiomeWeightsImport;
import com.canoestudio.retrofuturecore.config.ConfigImport;
import com.canoestudio.retrofuturecore.creative.client.CreativeTabsClient;
import com.canoestudio.retrofuturecore.creative.client.SpawnerPick;
import com.canoestudio.retrofuturecore.datapack.DatapackCommand;
import com.canoestudio.retrofuturecore.datapack.PackFolders;
import com.canoestudio.retrofuturecore.datapack.PackRepository;
import com.canoestudio.retrofuturecore.datapack.WorldEntries;
import com.canoestudio.retrofuturecore.datapack.WorldPackSync;
import com.canoestudio.retrofuturecore.datapack.WorldPacks;
import com.canoestudio.retrofuturecore.datapack.client.PackBannerPatterns;
import com.canoestudio.retrofuturecore.datapack.dump.DumpCommand;
import com.canoestudio.retrofuturecore.datapack.registry.DataRegistries;
import com.canoestudio.retrofuturecore.datapack.registry.RegistrySync;
import com.canoestudio.retrofuturecore.duplicate.DuplicateBlocks;
import com.canoestudio.retrofuturecore.duplicate.QuarkPairs;
import com.canoestudio.retrofuturecore.emulated.EmulatedContent;
import com.canoestudio.retrofuturecore.emulated.client.EmulatedClient;
import com.canoestudio.retrofuturecore.emulated.dialog.DialogCommand;
import com.canoestudio.retrofuturecore.emulated.dialog.Dialogs;
import com.canoestudio.retrofuturecore.enchantment.ModernEnchantments;
import com.canoestudio.retrofuturecore.entity.GolemFight;
import com.canoestudio.retrofuturecore.entity.GolemStep;
import com.canoestudio.retrofuturecore.entity.HangingRules;
import com.canoestudio.retrofuturecore.entity.LeadSync;
import com.canoestudio.retrofuturecore.freeze.FreezeEvents;
import com.canoestudio.retrofuturecore.freeze.FreezeNetwork;
import com.canoestudio.retrofuturecore.freeze.client.FreezeClient;
import com.canoestudio.retrofuturecore.gameevent.AvoidVibrationTrigger;
import com.canoestudio.retrofuturecore.gameevent.GameEventEmitters;
import com.canoestudio.retrofuturecore.gameevent.GameEventNetwork;
import com.canoestudio.retrofuturecore.gameevent.GameEvents;
import com.canoestudio.retrofuturecore.gameevent.client.VibrationClient;
import com.canoestudio.retrofuturecore.gamerules.GameRulesNetwork;
import com.canoestudio.retrofuturecore.gamerules.NewWorldDifficulty;
import com.canoestudio.retrofuturecore.gamerules.NewWorldRules;
import com.canoestudio.retrofuturecore.gametest.GameTestTicker;
import com.canoestudio.retrofuturecore.goat.Goats;
import com.canoestudio.retrofuturecore.goat.client.GoatClient;
import com.canoestudio.retrofuturecore.horse.client.HorseLook;
import com.canoestudio.retrofuturecore.hud.HudCompat;
import com.canoestudio.retrofuturecore.join.ClientViews;
import com.canoestudio.retrofuturecore.light.LateLight;
import com.canoestudio.retrofuturecore.light.LightEngine;
import com.canoestudio.retrofuturecore.light.LightUpdates;
import com.canoestudio.retrofuturecore.light.client.LightEngineClient;
import com.canoestudio.retrofuturecore.light.client.LightUpdatesClient;
import com.canoestudio.retrofuturecore.locate.LocateCommand;
import com.canoestudio.retrofuturecore.locate.VanillaLocate;
import com.canoestudio.retrofuturecore.locator.LocatorBar;
import com.canoestudio.retrofuturecore.loot.LootModifiers;
import com.canoestudio.retrofuturecore.map.client.MapIconRenderer;
import com.canoestudio.retrofuturecore.mcfunction.BiomeNetwork;
import com.canoestudio.retrofuturecore.mcfunction.ModernFunctions;
import com.canoestudio.retrofuturecore.mcfunction.ModernStats;
import com.canoestudio.retrofuturecore.mcfunction.client.BiomeClient;
import com.canoestudio.retrofuturecore.mcfunction.client.ModernKeysClient;
import com.canoestudio.retrofuturecore.mcfunction.client.PostEffectsClient;
import com.canoestudio.retrofuturecore.mcfunction.entity.client.InteractionClient;
import com.canoestudio.retrofuturecore.mcfunction.text.ModernKeys;
import com.canoestudio.retrofuturecore.mechanics.CancelUse;
import com.canoestudio.retrofuturecore.mechanics.CreativeEating;
import com.canoestudio.retrofuturecore.mechanics.FirstEntityId;
import com.canoestudio.retrofuturecore.mechanics.HorseFeeding;
import com.canoestudio.retrofuturecore.mechanics.Jukeboxes;
import com.canoestudio.retrofuturecore.mechanics.QuitHang;
import com.canoestudio.retrofuturecore.mechanics.client.JukeboxClient;
import com.canoestudio.retrofuturecore.migrate.FutureMcCommand;
import com.canoestudio.retrofuturecore.ownership.CopyRemapping;
import com.canoestudio.retrofuturecore.pearl.EnderPearls;
import com.canoestudio.retrofuturecore.pose.CoreMoves;
import com.canoestudio.retrofuturecore.pose.PoseEvents;
import com.canoestudio.retrofuturecore.pose.PoseNetwork;
import com.canoestudio.retrofuturecore.pose.Swimming;
import com.canoestudio.retrofuturecore.pose.client.PoseClient;
import com.canoestudio.retrofuturecore.pose.client.SwimmingClient;
import com.canoestudio.retrofuturecore.presentation.CommandUsageNetwork;
import com.canoestudio.retrofuturecore.presentation.CopyToClipboard;
import com.canoestudio.retrofuturecore.presentation.JoinShield;
import com.canoestudio.retrofuturecore.presentation.PingNetwork;
import com.canoestudio.retrofuturecore.presentation.Presentation;
import com.canoestudio.retrofuturecore.presentation.SpawnProgress;
import com.canoestudio.retrofuturecore.presentation.VersionedDefaults;
import com.canoestudio.retrofuturecore.presentation.client.HighContrastPack;
import com.canoestudio.retrofuturecore.presentation.client.PresentationClient;
import com.canoestudio.retrofuturecore.presentation.client.VanillaAssetPack;
import com.canoestudio.retrofuturecore.presentation.versions.CoreLooks;
import com.canoestudio.retrofuturecore.presentation.versions.client.Look115Client;
import com.canoestudio.retrofuturecore.recipe.MachineRecipes;
import com.canoestudio.retrofuturecore.recipe.PackRecipes;
import com.canoestudio.retrofuturecore.recipe.RecipeOrder;
import com.canoestudio.retrofuturecore.recipe.RecipeUnlocks;
import com.canoestudio.retrofuturecore.recipe.book.SmeltingBooks;
import com.canoestudio.retrofuturecore.recipe.book.client.ClientBooks;
import com.canoestudio.retrofuturecore.seedcheck.OverworldDump;
import com.canoestudio.retrofuturecore.settings.RetroFutureSettings;
import com.canoestudio.retrofuturecore.settings.SettingsNetwork;
import com.canoestudio.retrofuturecore.settings.client.SettingsClient;
import com.canoestudio.retrofuturecore.shape.client.ShapeOutlines;
import com.canoestudio.retrofuturecore.shared.SharedBlocks;
import com.canoestudio.retrofuturecore.simulation.HeldTicks;
import com.canoestudio.retrofuturecore.simulation.SimulationDistance;
import com.canoestudio.retrofuturecore.smithing.client.ArmorTrimsClient;
import com.canoestudio.retrofuturecore.sound.client.MojangAssets;
import com.canoestudio.retrofuturecore.spacing.StructureSpacing;
import com.canoestudio.retrofuturecore.spacing.WorldGenerators;
import com.canoestudio.retrofuturecore.speleothem.Speleothems;
import com.canoestudio.retrofuturecore.speleothem.client.SpeleothemClient;
import com.canoestudio.retrofuturecore.structure.DataStructures;
import com.canoestudio.retrofuturecore.structure.JigsawPiece;
import com.canoestudio.retrofuturecore.structure.ModernBlockScan;
import com.canoestudio.retrofuturecore.structure.StructureCommand;
import com.canoestudio.retrofuturecore.supply.SuppliedBlocks;
import com.canoestudio.retrofuturecore.supply.tile.SuppliedTiles;
import com.canoestudio.retrofuturecore.tag.PackTagOres;
import com.canoestudio.retrofuturecore.tag.ReloadCommand;
import com.canoestudio.retrofuturecore.tag.Tags;
import com.canoestudio.retrofuturecore.terrain.RtgBiomes;
import com.canoestudio.retrofuturecore.tweak.TweaksCommand;
import com.canoestudio.retrofuturecore.util.CrashCheck;
import com.canoestudio.retrofuturecore.util.IdUsage;
import com.canoestudio.retrofuturecore.util.MissingModsCheck;
import com.canoestudio.retrofuturecore.util.PatchCheck;
import com.canoestudio.retrofuturecore.util.VanillaReplacements;
import com.canoestudio.retrofuturecore.util.VanillaTileEntityIds;
import com.canoestudio.retrofuturecore.util.WorldGenCheck;
import com.canoestudio.retrofuturecore.vex.client.VexLook;
import com.canoestudio.retrofuturecore.waterlog.Waterlogging;
import com.canoestudio.retrofuturecore.waterlog.builtin.client.WaterDebugLine;
import com.canoestudio.retrofuturecore.waterlog.builtin.client.WaterRender;
import com.canoestudio.retrofuturecore.worldgen.DeferredPlacement;
import com.canoestudio.retrofuturecore.worldgen.FlatGenerators;
import com.canoestudio.retrofuturecore.worldgen.ModernWorldgen;
import com.canoestudio.retrofuturecore.worldgen.UndergroundBiomes;
import com.canoestudio.retrofuturecore.worldgen.client.FlatPresetsClient;
import com.canoestudio.retrofuturecore.worldgen.client.UndergroundBiomesClient;
import com.canoestudio.retrofuturecore.worldgen.pack.host.PackWorlds;
import com.canoestudio.retrofuturecore.worldgen.pack.host.client.PackLooks;
import com.canoestudio.retrofuturecore.worn.AnimalGear;
import com.canoestudio.retrofuturecore.worn.EquipSounds;
import com.canoestudio.retrofuturecore.worn.Equippables;

import net.minecraft.server.MinecraftServer;
import net.minecraft.world.gen.structure.MapGenStructureIO;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.fml.common.FMLCommonHandler;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.event.FMLConstructionEvent;
import net.minecraftforge.fml.common.event.FMLInitializationEvent;
import net.minecraftforge.fml.common.event.FMLLoadCompleteEvent;
import net.minecraftforge.fml.common.event.FMLPostInitializationEvent;
import net.minecraftforge.fml.common.event.FMLPreInitializationEvent;
import net.minecraftforge.fml.common.event.FMLServerAboutToStartEvent;
import net.minecraftforge.fml.common.event.FMLServerStartedEvent;
import net.minecraftforge.fml.common.event.FMLServerStartingEvent;
import net.minecraftforge.fml.common.event.FMLServerStoppedEvent;
import net.minecraftforge.fml.common.event.FMLServerStoppingEvent;
import net.minecraftforge.fml.common.registry.GameRegistry;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

/**
 * RetroFutureCore's mod class: starts every part of the library, in the phases FML calls. What the parts are is in
 * {@code docs/API.md} and in each package's own description.
 *
 * <ul>
 *   <li>Constructor: the crash report section, and settings taken over from other mods' files, before this mod's own
 *       settings are read for the first time.</li>
 *   <li>{@link #construct}: Core's own version looks and, on a client, its resource packs, before FML loads the
 *       resources.</li>
 *   <li>{@link #preInit}: blocks, network channels, event handlers and renderers.</li>
 *   <li>{@link #init}: creative tabs, natural spawns, and the names worlds save structures under. Every block is
 *       registered by now.</li>
 *   <li>{@link #postInit}: recipes, ore names and generators, other mods' included.</li>
 *   <li>{@link #loadComplete}: data packs' structures, tags and registries, the settings screen, and the checks that
 *       write "RetroFuture check:" lines. Every mod has loaded.</li>
 *   <li>{@link #serverAboutToStart} to {@link #serverStopped}: the world's own data packs, the commands and the function
 *       engine, for a dedicated server and for each singleplayer world.</li>
 * </ul>
 *
 * <p>Client code runs only behind a check of the side, and no field or method signature here names a client class: a
 * dedicated server has none of them, and Java looks a class up only when the call that needs it runs.
 *
 * <p>No other mod is required. Fluidlogged API and every other mod are reached by name, behind a
 * {@code Loader.isModLoaded} check. The patches 1.12.2 needs are in {@code asm} ({@code docs/PATCHES.md}); no Mixin.
 */
@Mod(
        modid = RetroFutureCore.MOD_ID,
        name = RetroFutureCore.MOD_NAME,
        version = RetroFutureCore.VERSION,
        acceptedMinecraftVersions = "[1.12.2]",
        // Optional: this only loads Fluidlogged API first when it is installed. It does the waterlogging then, on both
        // sides; without it Core's own does (waterlog/).
        dependencies = "after:fluidlogged_api@[3.3.3,)",
        // A client without the library, or with an older one, can join a server that has it. It gets no poses, and never
        // swims by Core's own switch (only clients with 1.6.0 or later are told of it).
        acceptableRemoteVersions = "*"
)
public final class RetroFutureCore {

    public static final String MOD_ID = "retrofuturecore";
    public static final String MOD_NAME = "RetroFutureCore";
    public static final String VERSION = "1.9.5";

    public static final Logger LOGGER = LogManager.getLogger(MOD_NAME);

    @Mod.Instance(MOD_ID)
    public static RetroFutureCore instance;

    /**
     * FML builds this before it reads this mod's config for the first time, which is the one moment
     * an older mod's setting can become this one's default (see {@link ConfigImport}).
     */
    public RetroFutureCore() {
        // First, for crashes while mods load. Not in the coremod's injectData: FMLCommonHandler loads EventBus, too
        // early for mixins on it.
        CrashCheck.register();
        ConfigImport.importOnce();
        ConfigImport.keepResourcePacksOff();
        BiomeWeightsImport.run();
    }

    @Mod.EventHandler
    public void construct(FMLConstructionEvent event) {
        // Before any backport registers its own looks, and before the first resource load.
        CoreLooks.register();
        if (event.getSide().isClient()) {
            // After Bloodmoon's own transformer, which is registered by now (on Cleanroom, see the class).
            BloodmoonLightmapTransformer.register();
            installResourcePacks();
        }
    }

    /** Client only, and before FML's one resource load ahead of pre-init. */
    private static void installResourcePacks() {
        ModernTextures.install();
        ModernPacks.install();
        VanillaAssetPack.install();
        MojangAssets.install();
        ModernNamesPack.install();
        PackBannerPatterns.install();
        Look115Client.start();
        HighContrastPack.install();
    }

    @Mod.EventHandler
    public void preInit(FMLPreInitializationEvent event) {
        boolean client = event.getSide().isClient();
        prepareContent();
        registerMovement();
        if (client) {
            registerRenderers();
        }
        registerMobsAndEquipment();
        registerPackSync();
        registerNewWorldChoices();
        registerGameEvents();
        registerAttributes(client);
        registerNetworks();
        registerLight();
        registerPlayEvents();
        registerWorldRules();
        registerBoatsAndJukeboxes();
        if (client) {
            startClient();
        }
            RetroFutureBuzzyBees.preInit(event);
        RetroFutureGameDrops.preInit(event);
        RetroFutureLushCave.preInit(event);
        RetroFutureNetherUpdate.preInit(event);
        RetroFutureWildUpdate.preInit(event);
        RetroFutureTrailsAndTales.preInit(event);
        RetroFutureTrickyTrials.preInit(event);
        RetroFutureUpdateAquatic.preInit(event);
        RetroFutureVillageAndPillage.preInit(event);
}

    /** What data packs, other mods and the backports share: recipes, enchantments, functions and blocks. */
    private static void prepareContent() {
        RetroFutureSettings.register(RetroFutureCore.MOD_ID, CoreConfig.class);
        MinecraftForge.EVENT_BUS.register(new PackRecipes());
        PackAdvancements.preInit();
        ModernEnchantments.preInit();
        ModernFunctions.preInit();
        // Its handler has to run after every mod's lowest-priority block registration (SuppliedBlocks.Late).
        SuppliedBlocks.subscribeLate();
        DregoraWorlds.preInit();
        MinecraftForge.EVENT_BUS.register(new CoreConfig.EventHandler());
        SharedBlocks.preInit();
        MinecraftForge.EVENT_BUS.register(new MissingModsCheck());
    }

    /** Poses, swimming and freezing, the data kept on entities, tiles, chunks and worlds, and pointed dripstone. */
    private static void registerMovement() {
        PoseNetwork.init();
        Swimming.init();
        CoreMoves.init();
        FreezeNetwork.init();
        Attachments.init();
        Speleothems.preInit();
    }

    /** Client only: renderers and models, which 1.12.2 takes in pre-init. */
    private static void registerRenderers() {
        SpeleothemClient.preInit();
        EmulatedClient.preInit();
        InteractionClient.preInit();
        HorseLook.preInit();
        VexLook.preInit();
        ShapeOutlines.register();
        GoatClient.preInit();
        PackLooks.preInit();
        BiomeClient.init();
    }

    private static void registerMobsAndEquipment() {
        MinecraftForge.EVENT_BUS.register(new FreezeEvents());
        MinecraftForge.EVENT_BUS.register(new GolemStep());
        MinecraftForge.EVENT_BUS.register(new GolemFight());
        MinecraftForge.EVENT_BUS.register(new HangingRules());
        MinecraftForge.EVENT_BUS.register(new LeadSync());
        MinecraftForge.EVENT_BUS.register(new Equippables());
        MinecraftForge.EVENT_BUS.register(new EquipSounds());
        AnimalGear.init();
    }

    /** Settings, and what a world's data packs add, sent to clients. */
    private static void registerPackSync() {
        SettingsNetwork.init();
        CommandUsageNetwork.init();
        GameRulesNetwork.init();
        WorldPackSync.init();
        WorldEntries.init();
        PackWorlds.init();
        ClientViews.init();
        ModernEnchantments.initSync();
        RegistrySync.init();
        PackTagOres.init();
        MachineRecipes.init();
        Dialogs.init();
    }

    private static void registerNewWorldChoices() {
        MinecraftForge.EVENT_BUS.register(new NewWorldRules());
        MinecraftForge.EVENT_BUS.register(new NewWorldDifficulty());
        SmeltingBooks.init();
    }

    /** Game events and vibrations, and the two parts of world generation that write past a chunk's own bounds. */
    private static void registerGameEvents() {
        GameEventNetwork.init();
        UndergroundBiomes.init();
        MinecraftForge.EVENT_BUS.register(new UndergroundBiomes.Events());
        MinecraftForge.EVENT_BUS.register(new DeferredPlacement.Events());
        // The highest weight: after every other mod's generator.
        GameRegistry.registerWorldGenerator(new DeferredPlacement.Generator(), Integer.MAX_VALUE);
        AvoidVibrationTrigger.register();
        MinecraftForge.EVENT_BUS.register(new GameEvents.Events());
        MinecraftForge.EVENT_BUS.register(new PoseEvents());
    }

    private static void registerAttributes(boolean client) {
        CoreAttributes.preInit();
        if (client) {
            AttributeClient.preInit();
        }
        MinecraftForge.EVENT_BUS.register(new CreativeEating());
        MinecraftForge.EVENT_BUS.register(new HorseFeeding());
        AdventuringTime.register();
    }

    private static void registerNetworks() {
        PingNetwork.init();
        LocatorBar.init();
        CancelUse.init();
        TickNetwork.init();
        BiomeNetwork.init();
        JigsawNetwork.init();
        TestBlocksNetwork.init();
        GameTestTicker.init();
    }

    private static void registerLight() {
        LightUpdates.init();
        MinecraftForge.EVENT_BUS.register(new LightUpdates.Events());
        MinecraftForge.EVENT_BUS.register(new LateLight.Events());
        LightEngine.init();
        MinecraftForge.EVENT_BUS.register(new LightEngine.Events());
    }

    /** Handlers for a running game: /swing and /tick, advancements, joining, recipes and loot. */
    private static void registerPlayEvents() {
        Swings.init();
        MinecraftForge.EVENT_BUS.register(new TickEvents());
        MinecraftForge.EVENT_BUS.register(new AdventuringTime.Events());
        MinecraftForge.EVENT_BUS.register(new AllEffects.Events());
        MinecraftForge.EVENT_BUS.register(new MonsterHunter.Events());
        MinecraftForge.EVENT_BUS.register(new StoneAge.Events());
        MinecraftForge.EVENT_BUS.register(new SpawnProgress.Events());
        MinecraftForge.EVENT_BUS.register(new JoinShield.Events());
        MinecraftForge.EVENT_BUS.register(new SimulationDistance.Events());
        MinecraftForge.EVENT_BUS.register(new HeldTicks.Events());
        MinecraftForge.EVENT_BUS.register(new RecipeUnlocks.Events());
        MinecraftForge.EVENT_BUS.register(new DelightOres.Events());
        LootModifiers.init();
        // The modern loot tables scripts can change (loot/LootTableTweaks, mods.retrofuture.LootTables).
        RecipeTweaks.register(RecipeTweaks.LOOT_TABLES, RetroFutureCore.MOD_ID, LootTableTweaks::probe);
        MinecraftForge.EVENT_BUS.register(new CopyRemapping());
    }

    /** Waterlogging, world generation and the blocks several mods add. */
    private static void registerWorldRules() {
        // Its handlers are registered here, never from inside a registry event (see WaterlogMigration).
        Waterlogging.init();
        ModernWorldgen.init();
        FlatGenerators.init();
        QuarkPairs.preInit();
        DynamicTrees.preInit();
        // Every block name the structure files would place, before the block registry event.
        ModernBlockScan.scan();
    }

    private static void registerBoatsAndJukeboxes() {
        Boats.registerFixes();
        BoatNetwork.init();
        CopyToClipboard.init();
        Jukeboxes.init();
        // Using a boat places an entity, which vibrations hear.
        GameEventEmitters.addEntityPlacer(stack -> stack.getItem() instanceof ItemWoodBoat);
    }

    /** Client only: drawing, screens, keys and the client's side of each network channel. */
    private static void startClient() {
        RenderWoodBoat.register();
        ChestBoatKey.init();
        BoatLeashRender.init();
        if (Waterlogging.isBuiltIn()) {
            WaterRender.init();
        }
        if (Waterlogging.isAvailable()) {
            MinecraftForge.EVENT_BUS.register(new WaterDebugLine());
        }
        PoseClient.init();
        SwimmingClient.init();
        FreezeClient.init();
        MapIconRenderer.init();
        PresentationClient.init();
        UndergroundBiomesClient.init();
        FlatPresetsClient.init();
        SettingsClient.init();
        ClientBooks.init();
        VibrationClient.init();
        LightUpdatesClient.init();
        LightEngineClient.init();
        ArmorTrimsClient.init();
        SpawnEggModels.init();
        ClientTicks.init();
        ClientSwings.init();
        PostEffectsClient.init();
        JukeboxClient.init();
        PackSounds.init();
        SpawnerPick.init();
    }

    @Mod.EventHandler
    public void init(FMLInitializationEvent event) {
        // Every mod's blocks are registered, and none has been listed in a creative tab yet.
        DuplicateBlocks.hideFromCreative();
        Goats.init();
        DregoraWorlds.init();
        if (event.getSide().isClient()) {
            PresentationClient.initLate();
            CreativeTabsClient.install();
            ItemMyHold.init();
        }
        registerStructureNames();
            RetroFutureBuzzyBees.init(event);
        RetroFutureGameDrops.init(event);
        RetroFutureLushCave.init(event);
        RetroFutureNetherUpdate.init(event);
        RetroFutureWildUpdate.init(event);
        RetroFutureTrailsAndTales.init(event);
        RetroFutureTrickyTrials.init(event);
        RetroFutureUpdateAquatic.init(event);
        RetroFutureVillageAndPillage.init(event);
}

    /** The names worlds save structures under, and the ones /locate finds 1.12.2's own by. */
    private static void registerStructureNames() {
        MapGenStructureIO.registerStructureComponent(JigsawPiece.class, "BCJigsaw");
        DataStructures.registerSaveNames();
        VanillaLocate.register();
    }

    @Mod.EventHandler
    public void postInit(FMLPostInitializationEvent event) {
        Swimming.postInit();
        DregoraWorlds.postInit();
        // Recipes another mod added after the recipe registry event.
        DuplicateBlocks.removeLateRecipes();
        // Data packs' item tags go into the Ore Dictionary before pack smelting reads ore names.
        PackTagOres.postInit();
        PackRecipes.postInit();
        DuplicateBlocks.removeGenerators();
        // Before Realistic Terrain Generation locks its list of biomes at load complete.
        RtgBiomes.postInit();
        ProjectEValues.postInit();
            RetroFutureBuzzyBees.postInit(event);
        RetroFutureGameDrops.postInit(event);
        RetroFutureLushCave.postInit(event);
        RetroFutureNetherUpdate.postInit(event);
        RetroFutureWildUpdate.postInit(event);
        RetroFutureTrailsAndTales.postInit(event);
        RetroFutureTrickyTrials.postInit(event);
        RetroFutureUpdateAquatic.postInit(event);
        RetroFutureVillageAndPillage.postInit(event);
}

    @Mod.EventHandler
    public void loadComplete(FMLLoadCompleteEvent event) {
        RetroFutureBuzzyBees.loadComplete(event);
        RetroFutureLushCave.loadComplete(event);
        RetroFutureNetherUpdate.loadComplete(event);
        RetroFutureWildUpdate.loadComplete(event);
        RetroFutureTrickyTrials.loadComplete(event);
        RetroFutureUpdateAquatic.loadComplete(event);
        RetroFutureVillageAndPillage.loadComplete(event);

        boolean client = event.getSide().isClient();
        RetroFutureSettings.build();
        checkInstallation();
        // Each of these reads the drop-in packs through: their folders are read once for all.
        PackFolders.<RuntimeException>once(RetroFutureCore::loadPackData);
        // The translation keys of today's names, which packs write in text.
        if (client) {
            ModernKeysClient.loadComplete();
        } else {
            ModernKeys.apply();
        }
        ModernBlockScan.report();
        SuppliedTiles.renames();
        if (Boolean.getBoolean("retrofuturecore.suppliedcheck")) {
            SuppliedBlocks.checkLayouts();
        }
        if (client) {
            finishClient();
        }
    }

    /** The "RetroFuture check:" lines of the log (docs/TROUBLESHOOTING.md). */
    private static void checkInstallation() {
        VanillaTileEntityIds.check("at load complete");
        IdUsage.check();
        VanillaReplacements.check();
        PatchCheck.check();
    }

    private static void loadPackData() {
        // After every backport registered the structures it generates itself.
        DataStructures.load();
        // After every mod registered its world generators.
        StructureSpacing.load();
        // Each tag is worked out once here, so a missing entry is in the log now.
        Tags.loadComplete();
        // Before the client's armor trim atlas (finishClient), which draws the trims read here.
        DataRegistries.load();
        // After the tags, which enchantments name.
        ModernEnchantments.load(false);
    }

    /** Client only: the backports' text and textures, now that every mod has added its own. */
    private static void finishClient() {
        PresentationClient.loadComplete();
        CreativeTabsClient.loadComplete();
        ArmorTrimsClient.loadComplete();
        HorseLook.loadComplete();
        VexLook.loadComplete();
        ModernModels.install();
        HudCompat.log();
    }

    /** Before the world is loaded, on integrated and dedicated servers alike. */
    @Mod.EventHandler
    public void serverAboutToStart(FMLServerAboutToStartEvent event) {
        // The world-loading screen's grid records the spawn area from here.
        SpawnProgress.start();
        RecipeOrder.reset();
        // ProjectE works out its values when the server starts, so smithing and stonecutter recipes go in before.
        ProjectEValues.tableRecipes();
        // Both a second time: some mods register tile entities late, and some classes are patched only by now.
        VanillaTileEntityIds.check("as the server starts");
        PatchCheck.check();
        // For generators a mod registered late.
        WorldGenerators.apply();
        // Before the world's first chunks.
        WorldPacks.serverAboutToStart(event.getServer());
        FirstEntityId.skipZero();
        // Before the scoreboard loads.
        ModernStats.serverAboutToStart();
        SimulationDistance.serverAboutToStart(event.getServer());
        // A client applies them at its title screen; a dedicated server has none, so here.
        if (event.getSide().isServer()) {
            VersionedDefaults.apply(Presentation.installed(), null);
        }
            RetroFutureWildUpdate.serverAboutToStart(event);
        RetroFutureTrickyTrials.serverAboutToStart(event);
        RetroFutureVillageAndPillage.serverStarting(event);
}

    /**
     * The commands, between the data they answer about. A command with the name of one of 1.12.2's replaces it.
     * ModernFunctions comes last, since its {@code /reload} calls the one registered before it (ReloadCommand).
     */
    @Mod.EventHandler
    public void serverStarting(FMLServerStartingEvent event) {
        event.registerServerCommand(new FutureMcCommand());
        // Again, with this world's packs.
        ModernEnchantments.load(true);
        RecipeUnlocks.serverStarting();
        registerCommands(event);
        // The registries only a server reads (trades, damage types), with this world's packs.
        DataRegistries.reloadServer();
        registerPackCommands(event);
        ModernCommands.serverStarting(event);
        WorldPacks.serverStarting(event.getServer());
        if (EmulatedContent.active()) {
            event.registerServerCommand(new DialogCommand());
        }
        // The function engine itself starts in serverStarted, once every mod's commands exist.
        ModernFunctions.serverStarting(event);
            RetroFutureBuzzyBees.serverStarting(event);
        RetroFutureGameDrops.serverStarting(event);
        RetroFutureLushCave.serverStarting(event);
        RetroFutureNetherUpdate.serverStarting(event);
        RetroFutureWildUpdate.serverStarting(event);
        RetroFutureTrailsAndTales.serverStarting(event);
        RetroFutureTrickyTrials.serverStarting(event);
        RetroFutureUpdateAquatic.serverStarting(event);
        RetroFutureVillageAndPillage.serverStarted(event);
}

    private static void registerCommands(FMLServerStartingEvent event) {
        event.registerServerCommand(new LocateCommand());
        event.registerServerCommand(new SeedCommand());
        event.registerServerCommand(new TweaksCommand());
        event.registerServerCommand(new StructureCommand());
        event.registerServerCommand(new ReloadCommand());
    }

    private static void registerPackCommands(FMLServerStartingEvent event) {
        event.registerServerCommand(new DumpCommand());
        // LootTableTweaker's /dumploot: every modern and 1.12.2 table as a pool/entry/item/weight table (loot/LootTableDump).
        event.registerServerCommand(new DumpLootCommand());
        if (PackRepository.active()) {
            event.registerServerCommand(new DatapackCommand());
        }
    }

    /** Also starts {@code -Dretrofuturecore.seeddump=<folder>}: the overworld's seed-parity dump (a dev tool). */
    @Mod.EventHandler
    public void serverStarted(FMLServerStartedEvent event) {
        MinecraftServer server = FMLCommonHandler.instance().getMinecraftServerInstance();
        ProjectEValues.serverStarted();
        // With nothing prepared (1.21.9), a singleplayer world goes on to the chunks around the joining player.
        SpawnProgress.finish(!event.getSide().isServer());
        DregoraWorlds.serverStarted();
        WorldGenCheck.check();
        CrashCheck.selfTest();
        // Every mod's commands exist by now, which the packs' functions call.
        ModernFunctions.serverStarted(server);
        WorldPacks.serverStarted();
        OverworldDump.serverStarted(server);
            RetroFutureBuzzyBees.serverStarted(event);
        RetroFutureGameDrops.serverStarted(event);
        RetroFutureLushCave.serverStarted(event);
        RetroFutureNetherUpdate.serverStarted(event);
        RetroFutureWildUpdate.serverStarted(event);
        RetroFutureTrailsAndTales.serverStarted(event);
        RetroFutureTrickyTrials.serverStarted(event);
        RetroFutureUpdateAquatic.serverStarted(event);
        RetroFutureVillageAndPillage.selfTest(event);
}

    @Mod.EventHandler
    public void serverStopping(FMLServerStoppingEvent event) {
        // Before the server saves its players: online players' ender pearls go into their data.
        EnderPearls.serverStopping();
    }

    @Mod.EventHandler
    public void serverStopped(FMLServerStoppedEvent event) {
        ModernCommands.serverStopped();
        LootTableDump.clear();
        WorldPacks.serverStopped();
        ModernFunctions.serverStopped();
        PackRepository.reload();
        ModernEnchantments.load(false);
        SpawnProgress.stop();
        // Last: the client may be waiting for this server.
        QuitHang.serverStopped(FMLCommonHandler.instance().getMinecraftServerInstance());
            RetroFutureNetherUpdate.serverStopped(event);
}
}
