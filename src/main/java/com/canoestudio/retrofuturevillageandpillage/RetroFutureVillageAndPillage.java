package com.canoestudio.retrofuturevillageandpillage;

import com.canoestudio.retrofuturecore.worldgen.BiomeWeights;
import com.canoestudio.retrofuturevillageandpillage.compat.VillagerAccess;
import com.canoestudio.retrofuturevillageandpillage.network.NetworkHandler;
import com.canoestudio.retrofuturevillageandpillage.restock.RestockHandler;
import com.canoestudio.retrofuturevillageandpillage.trade.PricingHandler;

import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.event.FMLPreInitializationEvent;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

/**
 * Villager Trading Revamp - 1.14's village trading behaviour, rebuilt for 1.12.2.
 *
 * <p>Covers restocking on 1.14's clock, supply-and-demand pricing, villager experience and levels,
 * 1.14's trade screen and villager appearance, employment from workstations, and the twelve
 * workstation blocks themselves.
 *
 * <p>Nothing here patches a class or replaces an entity. Villager behaviour is reached through
 * events and reflection into the fields vanilla already keeps, so trades contributed by any other
 * mod are restocked and priced on the same terms without this mod knowing they exist - which is what
 * lets it sit in a pack of two hundred mods without arguing with any of them.
 *
 * <p>The blocks are its own rather than borrowed from mods that already back-port them, so it runs
 * on a bare 1.12.2 install with nothing else present.
 */
@Mod(
        modid = RetroFutureVillageAndPillage.MOD_ID,
        name = RetroFutureVillageAndPillage.MOD_NAME,
        version = RetroFutureVillageAndPillage.VERSION,
        acceptedMinecraftVersions = "[1.12.2]",
        // RetroFutureCore holds the code the backports share: textures, Future MC migration, duplicate
        // hiding, smithing upgrades and the terrain the villages are planned on.
        dependencies = "required-after:retrofuturecore@[1.9.1,)",
        // A client without the mod can still join a server that has it: the trading changes are all
        // server-side, and the server sends the resulting trade list the way it always does. Such a
        // client will not see this mod's blocks, so a server using them should expect it installed.
        acceptableRemoteVersions = "*"
)
public final class RetroFutureVillageAndPillage {

    public static final String MOD_ID = "retrofuturevillageandpillage";
    public static final String MOD_NAME = "RetroFuture Village & Pillage";
    public static final String VERSION = "2.11.0";

    public static final Logger LOGGER = LogManager.getLogger(MOD_NAME);

    /**
     * How often the bamboo jungle generates: its line in RetroFutureCore's {@code biomes.weights} list (Core 1.6.0), set on
     * Core's Biome Weights page. It scales the one-in-{@code bambooJungleRarity} roll (see BambooJungleLayers).
     */
    public static final BiomeWeights BIOME_WEIGHTS = BiomeWeights.of(MOD_ID)
            .register("bamboo_jungle", 1.0D, "retrofuturevillageandpillage:bamboo");

    /** Required by Forge's GUI system, which keys screens on the owning mod instance. */
    @Mod.Instance(MOD_ID)
    public static RetroFutureVillageAndPillage instance;

    /**
     * The systems this mod applies CraftTweaker's {@code mods.retrofuture.*} changes to (RetroFutureCore keeps them; see
     * Core's docs/CRAFTTWEAKER.md), each with what {@code /backporttweaks} prints. Lambdas, not method references,
     * so no system class loads before its content is registered.
     */
    private static void registerTweaks() {
        com.canoestudio.retrofuturecore.tweak.RecipeTweaks.register(com.canoestudio.retrofuturecore.tweak.RecipeTweaks.STONECUTTER,
                MOD_ID, args -> com.canoestudio.retrofuturevillageandpillage.block.StonecutterRecipes.probe(
                        com.canoestudio.retrofuturevillageandpillage.block.CutterKind.STONE, args));
        com.canoestudio.retrofuturecore.tweak.RecipeTweaks.register(com.canoestudio.retrofuturecore.tweak.RecipeTweaks.FLETCHING,
                MOD_ID, args -> com.canoestudio.retrofuturevillageandpillage.block.StonecutterRecipes.probe(
                        com.canoestudio.retrofuturevillageandpillage.block.CutterKind.WOOD, args));
        com.canoestudio.retrofuturecore.tweak.RecipeTweaks.register(com.canoestudio.retrofuturecore.tweak.RecipeTweaks.FLETCHING_ARROWS,
                MOD_ID, com.canoestudio.retrofuturevillageandpillage.block.FletchingArrowRecipes::probe);
        com.canoestudio.retrofuturecore.tweak.RecipeTweaks.register(com.canoestudio.retrofuturecore.tweak.RecipeTweaks.SMOKER,
                MOD_ID, args -> com.canoestudio.retrofuturevillageandpillage.block.CookingBooks.probe(
                        com.canoestudio.retrofuturevillageandpillage.block.FurnaceKind.SMOKER, args));
        com.canoestudio.retrofuturecore.tweak.RecipeTweaks.register(com.canoestudio.retrofuturecore.tweak.RecipeTweaks.BLAST_FURNACE,
                MOD_ID, args -> com.canoestudio.retrofuturevillageandpillage.block.CookingBooks.probe(
                        com.canoestudio.retrofuturevillageandpillage.block.FurnaceKind.BLAST_FURNACE, args));
        com.canoestudio.retrofuturecore.tweak.RecipeTweaks.register(com.canoestudio.retrofuturecore.tweak.RecipeTweaks.CAMPFIRE,
                MOD_ID, args -> com.canoestudio.retrofuturecore.shared.campfire.CampfireRecipes.probe(args));
        // The campfire is RetroFutureCore's since 2.8.1; its cooking settings and statistic stay here.
        com.canoestudio.retrofuturecore.shared.campfire.CampfireContent.settings(MOD_ID, () -> ModConfig.campfire.cookTime,
                () -> ModConfig.campfire.extraFoods, () -> ModConfig.campfire.excludedFoods);
        com.canoestudio.retrofuturecore.shared.campfire.CampfireContent.cookStat(player ->
                com.canoestudio.retrofuturevillageandpillage.block.ModStats.award(player, com.canoestudio.retrofuturevillageandpillage.block.ModStats.campfire));
        com.canoestudio.retrofuturecore.tweak.RecipeTweaks.register(com.canoestudio.retrofuturecore.tweak.RecipeTweaks.COMPOSTER,
                MOD_ID, args -> com.canoestudio.retrofuturevillageandpillage.block.Compostables.probe(args));
        com.canoestudio.retrofuturecore.tweak.RecipeTweaks.register(com.canoestudio.retrofuturecore.tweak.RecipeTweaks.VILLAGER_TRADES,
                MOD_ID, args -> com.canoestudio.retrofuturevillageandpillage.trade.ModernTrades.probe(args));
        com.canoestudio.retrofuturecore.tweak.RecipeTweaks.register(com.canoestudio.retrofuturecore.tweak.RecipeTweaks.WANDERING_TRADER,
                MOD_ID, args -> com.canoestudio.retrofuturevillageandpillage.trader.TraderTrades.probe(args));
        com.canoestudio.retrofuturecore.tweak.RecipeTweaks.register(com.canoestudio.retrofuturecore.tweak.RecipeTweaks.LOOM,
                MOD_ID, args -> com.canoestudio.retrofuturevillageandpillage.block.BannerPatterns.probe());
    }

    @Mod.EventHandler
    public void preInit(FMLPreInitializationEvent event) {
        // 1.14's structure placement numbers, for RetroFutureCore's table (seed parity with 1.14).
        com.canoestudio.retrofuturevillageandpillage.worldgen.Placement114.register();
        // This mod's spawn eggs in Miscellaneous where vanilla lists each mob's (RetroFutureCore's creative placement).
        com.canoestudio.retrofuturecore.creative.CreativePlacement.placeSpawnEggs(MOD_ID);
        // Dynamic Trees' jungle trees in the bamboo jungles where it is installed (assets/retrofuturevillageandpillage/worldgen).
        com.canoestudio.retrofuturecore.compat.DynamicTrees.biomeData(new net.minecraft.util.ResourceLocation(MOD_ID, "worldgen/dynamictrees.json"));
        // Resolve the private villager fields once, up front. If this fails the handler below
        // still registers but every villager check short-circuits, so the pack loads normally
        // and the failure is one log line rather than an exception per villager per tick.
        VillagerAccess.init();

        NetworkHandler.init();

        // 1.14 (and 1.18) behavior changes to things 1.12.2 already has (mechanics/).
        com.canoestudio.retrofuturevillageandpillage.mechanics.Mechanics.preInit();
        // Today's triggers pack advancements may use; RetroFutureCore tests their conditions.
        com.canoestudio.retrofuturecore.advancement.ModernTrigger.handles("minecraft:shot_crossbow", "minecraft:voluntary_exile",
                "minecraft:hero_of_the_village");

        // 1.14's look and feel (panorama, splashes, options, F3 keys) for RetroFutureCore's presentation module.
        com.canoestudio.retrofuturevillageandpillage.lookfeel.LookAndFeel.preInit();

        // What this mod tells RetroFutureCore: its Future MC pairs, both for hiding duplicates and for
        // converting worlds; how the smithing table is set up; and this mod's switch for axe stripping, which
        // RetroFutureCore does since 2.8.1 (the stripped logs are Core's shared blocks).
        com.canoestudio.retrofuturevillageandpillage.compat.FutureMc.register();
        com.canoestudio.retrofuturevillageandpillage.migrate.FutureMcPairs.register();
        com.canoestudio.retrofuturecore.smithing.SmithingUpgrades.configure(
                () -> ModConfig.workstations.netheriteUpgrades,
                () -> ModConfig.workstations.netheriteNameMatching,
                () -> ModConfig.workstations.removeCraftingUpgrades);
        registerTweaks();
        // Data packs' merchant_predicate minecraft:villager/variant reads this mod's biome types (Core 1.9.0).
        com.canoestudio.retrofuturecore.datapack.registry.PackTrades.villagerType(
                com.canoestudio.retrofuturevillageandpillage.data.VillagerTypes::of);
        com.canoestudio.retrofuturecore.shared.SharedBlocks.axeStripping(() -> ModConfig.villageBlocks.axeStripping);
        net.minecraftforge.fml.common.network.NetworkRegistry.INSTANCE.registerGuiHandler(this, new GuiHandler());

        MinecraftForge.EVENT_BUS.register(new RestockHandler());
        MinecraftForge.EVENT_BUS.register(new PricingHandler());
        MinecraftForge.EVENT_BUS.register(new ModConfig.EventHandler());
        com.canoestudio.retrofuturevillageandpillage.mechanics.VanillaSounds.init();
        MinecraftForge.EVENT_BUS.register(new com.canoestudio.retrofuturevillageandpillage.trade.LevelSyncHandler());
        MinecraftForge.EVENT_BUS.register(new com.canoestudio.retrofuturevillageandpillage.trade.ReputationEvents());
        MinecraftForge.EVENT_BUS.register(new com.canoestudio.retrofuturevillageandpillage.trade.Zombification());
        MinecraftForge.EVENT_BUS.register(new com.canoestudio.retrofuturevillageandpillage.compat.ConvertedVillagers());
        MinecraftForge.EVENT_BUS.register(new com.canoestudio.retrofuturevillageandpillage.compat.TradeStagesCompat());
        com.canoestudio.retrofuturevillageandpillage.compat.VillageNamesCompat.register();
        MinecraftForge.EVENT_BUS.register(new com.canoestudio.retrofuturevillageandpillage.home.HomeClaims());
        MinecraftForge.EVENT_BUS.register(new com.canoestudio.retrofuturevillageandpillage.home.SleepSync());
        MinecraftForge.EVENT_BUS.register(new com.canoestudio.retrofuturevillageandpillage.home.BedInteraction());
        MinecraftForge.EVENT_BUS.register(new com.canoestudio.retrofuturevillageandpillage.home.VillageWatch());
        MinecraftForge.EVENT_BUS.register(new com.canoestudio.retrofuturevillageandpillage.home.PanicWatch());
        MinecraftForge.EVENT_BUS.register(new com.canoestudio.retrofuturevillageandpillage.home.SleepPose());
        MinecraftForge.EVENT_BUS.register(new com.canoestudio.retrofuturevillageandpillage.trade.RefusalHandler());
        MinecraftForge.EVENT_BUS.register(new com.canoestudio.retrofuturevillageandpillage.job.SpawnSource());
        MinecraftForge.EVENT_BUS.register(new com.canoestudio.retrofuturevillageandpillage.home.Persistence());
        MinecraftForge.EVENT_BUS.register(new com.canoestudio.retrofuturevillageandpillage.trade.TradeExperience());
        MinecraftForge.EVENT_BUS.register(new com.canoestudio.retrofuturevillageandpillage.trade.ShowWares());
        MinecraftForge.EVENT_BUS.register(new com.canoestudio.retrofuturevillageandpillage.home.BedBreeding());
        MinecraftForge.EVENT_BUS.register(new com.canoestudio.retrofuturevillageandpillage.job.JobSiteAttacher());
        MinecraftForge.EVENT_BUS.register(new com.canoestudio.retrofuturevillageandpillage.job.JobSiteClaims());
        MinecraftForge.EVENT_BUS.register(new com.canoestudio.retrofuturevillageandpillage.job.PoiTickets.Events());
        MinecraftForge.EVENT_BUS.register(new com.canoestudio.retrofuturevillageandpillage.job.MobGriefingExemption());
        MinecraftForge.EVENT_BUS.register(new com.canoestudio.retrofuturevillageandpillage.data.VillagerTypes());
        MinecraftForge.EVENT_BUS.register(com.canoestudio.retrofuturevillageandpillage.job.WorkstationIndex.class);
        MinecraftForge.EVENT_BUS.register(new com.canoestudio.retrofuturevillageandpillage.raid.Raids());
        MinecraftForge.EVENT_BUS.register(new com.canoestudio.retrofuturevillageandpillage.raid.RaidEvents());
        MinecraftForge.EVENT_BUS.register(new com.canoestudio.retrofuturevillageandpillage.illager.PatrolSpawner());
        MinecraftForge.EVENT_BUS.register(new com.canoestudio.retrofuturevillageandpillage.crossbow.CrossbowAdvancements());
        // Before anything can load a world: the piece names have to be known to the save format
        // ahead of a village being read back, and the creation handlers ahead of one being laid out.
        com.canoestudio.retrofuturevillageandpillage.village.VillagePieces.register();
        com.canoestudio.retrofuturevillageandpillage.village.modern.MapGenModernVillage.register();
        com.canoestudio.retrofuturevillageandpillage.village.modern.OutpostGenerator.register();

        // Client-only rendering lives in a class of its own that a server never loads. The call
        // itself is safe to compile in here because it names no client type - see ClientSetup for
        // why a guarded method on this class was not enough, and crashed dedicated servers.
        if (event.getSide().isClient()) {
            com.canoestudio.retrofuturevillageandpillage.client.ClientSetup.init();
        }

        if (VillagerAccess.isAvailable()) {
            LOGGER.info("Villager restocking active (max {}/day, {} tick cooldown).",
                    ModConfig.restock.maxRestocksPerDay, ModConfig.restock.cooldownTicks);
        }
    }

    /**
     * Careers are added here rather than in preInit because the vanilla profession they attach to has
     * to exist first, and registries are only populated once preInit is over.
     */
    @Mod.EventHandler
    public void init(net.minecraftforge.fml.common.event.FMLInitializationEvent event) {
        com.canoestudio.retrofuturevillageandpillage.job.MasonCareer.register();
        com.canoestudio.retrofuturevillageandpillage.fox.FoxContent.init();
        // Sea pickles compost at 65% (1.14); they are RetroFutureCore's shared block since 2.8.1.
        net.minecraft.block.Block pickle = com.canoestudio.retrofuturecore.shared.SharedBlocks.seaPickle();
        if (pickle != null) {
            com.canoestudio.retrofuturevillageandpillage.block.Compostables.register(0.65F, net.minecraft.item.Item.getItemFromBlock(pickle));
        }
        com.canoestudio.retrofuturevillageandpillage.mechanics.Parity114.init();
        // Villages and outposts for RetroFutureCore's /locate structure, under today's ids.
        com.canoestudio.retrofuturevillageandpillage.village.modern.VillageLocate.register();
    }

    /** Catches recipes for hidden duplicates that were added after the recipe registry event. */
    @Mod.EventHandler
    public void postInit(net.minecraftforge.fml.common.event.FMLPostInitializationEvent event) {
        com.canoestudio.retrofuturevillageandpillage.compat.FutureMc.removeLateRecipes();
        com.canoestudio.retrofuturevillageandpillage.block.CropSounds.apply();
        com.canoestudio.retrofuturevillageandpillage.mechanics.Mechanics.init();
        com.canoestudio.retrofuturevillageandpillage.block.CookingBooks.init();
        com.canoestudio.retrofuturecore.smithing.SmithingUpgrades.registerIngots();
        com.canoestudio.retrofuturevillageandpillage.raid.Raids.init();
        if (event.getSide().isClient()) {
            com.canoestudio.retrofuturevillageandpillage.babies.client.VillagerBabies.install();
        }
    }

    /** Every mod's recipes are in by now, so the smithing table's upgrades can be gathered. */
    @Mod.EventHandler
    public void loadComplete(net.minecraftforge.fml.common.event.FMLLoadCompleteEvent event) {
        com.canoestudio.retrofuturecore.smithing.SmithingUpgrades.isActive();
        com.canoestudio.retrofuturevillageandpillage.compat.LittleMaidCompat.install();
    }

    /**
     * Drops both saws' tables so the next use rebuilds them.
     *
     * <p>It is worked out from the crafting recipes in the registry, and a client's copy of that
     * registry belongs to whatever server it last joined - so a table built against the previous one
     * would offer shapes this world has never heard of.
     */
    @Mod.EventHandler
    public void serverStarting(net.minecraftforge.fml.common.event.FMLServerAboutToStartEvent event) {
        // Belt and braces: if another JEI plugin crashed JEI's startup, its runtime never arrived and
        // the careers' own trades were never put back. No world may build trades from the 1.14 view.
        com.canoestudio.retrofuturevillageandpillage.compat.JeiTradeLists.restore();

        com.canoestudio.retrofuturevillageandpillage.block.StonecutterRecipes.invalidate();
        com.canoestudio.retrofuturevillageandpillage.block.FletchingArrowRecipes.invalidate();
    }

    /**
     * Starts the headless self-test when a test build asks for one ({@code -Pselftest=all}). Reached by name,
     * so a release jar, which has no test classes, never links against them.
     */
    @Mod.EventHandler
    public void selfTest(net.minecraftforge.fml.common.event.FMLServerStartedEvent event) {
        String selftest = System.getProperty(MOD_ID + ".selftest");
        if (selftest == null || selftest.isEmpty() || selftest.startsWith("client")) {
            return;
        }
        try {
            Class.forName("com.canoestudio.retrofuturevillageandpillage.selftest.SelfTestRunner").getMethod("start", String.class).invoke(null, selftest);
        } catch (ReflectiveOperationException e) {
            LOGGER.error("SELFTEST DONE pass=0 fail=1: '{}' requested but the test classes are not in this build.", selftest, e);
            net.minecraftforge.fml.common.FMLCommonHandler.instance().getMinecraftServerInstance().initiateShutdown();
        }
    }

    /** Registers the commands this mod adds: the one that draws a village, /forgive, /librarian and /discount. */
    @Mod.EventHandler
    public void serverStarted(net.minecraftforge.fml.common.event.FMLServerStartingEvent event) {
        event.registerServerCommand(new com.canoestudio.retrofuturevillageandpillage.home.VillageCommand());
        event.registerServerCommand(new com.canoestudio.retrofuturevillageandpillage.trade.ForgiveCommand());
        event.registerServerCommand(new com.canoestudio.retrofuturevillageandpillage.trade.LibrarianCommand());
        event.registerServerCommand(new com.canoestudio.retrofuturevillageandpillage.trade.RollMessagesCommand());
        event.registerServerCommand(new com.canoestudio.retrofuturevillageandpillage.trade.DiscountCommand());
        event.registerServerCommand(new com.canoestudio.retrofuturevillageandpillage.raid.RaidCommand());
        if (com.canoestudio.retrofuturevillageandpillage.trader.TraderContent.enabled()) {
            event.registerServerCommand(new com.canoestudio.retrofuturevillageandpillage.trader.TraderCommand());
        }
    }

}
