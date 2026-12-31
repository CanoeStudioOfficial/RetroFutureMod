package com.canoestudio.retrofutureupdateaquatic;

import com.canoestudio.retrofuturecore.settings.Setting;

import net.minecraftforge.common.config.Config;
import net.minecraftforge.common.config.ConfigManager;
import net.minecraftforge.fml.client.event.ConfigChangedEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;

/**
 * Configuration: one category per stream, each with an {@code enabled} switch.
 *
 * <h2>Rules for streams</h2>
 * <ul>
 *   <li>A stream edits only inside its own category class.</li>
 *   <li>Category classes extend {@code Object} directly. Forge 1.12 crashes at startup ("Unknown type")
 *       on a category class that extends another one.</li>
 *   <li>{@code enabled} is read once, during registration, and needs a restart: switching a stream off
 *       means its blocks and items are never registered, so a world that has them loses them.</li>
 *   <li>A changed default never reaches an installed game (Forge keeps the value in the file), so a
 *       default that must change gets a new key.</li>
 * </ul>
 */
@Config(modid = RetroFutureUpdateAquatic.MOD_ID, name = RetroFutureUpdateAquatic.MOD_ID)
public final class ModConfig {

    @Config.LangKey("config.retrofutureupdateaquatic.woodset")
    @Config.Comment("Stripped logs and wood, the five wood trapdoors, buttons and pressure plates, and blue ice.")
    @Setting.Feature(icon = "retrofuturecore:stripped_oak_log")
    public static final Woodset woodset = new Woodset();

    @Config.LangKey("config.retrofutureupdateaquatic.kelp")
    @Config.Comment("Kelp, dried kelp and seagrass.")
    @Setting.Feature(icon = "retrofutureupdateaquatic:kelp")
    public static final Kelp kelp = new Kelp();

    @Config.LangKey("config.retrofutureupdateaquatic.coral")
    @Config.Comment("Coral, coral blocks, coral fans and coral reefs.")
    @Setting.Feature(icon = "retrofutureupdateaquatic:brain_coral")
    public static final Coral coral = new Coral();

    @Config.LangKey("config.retrofutureupdateaquatic.fish")
    @Config.Comment("Cod, salmon, pufferfish and tropical fish, and their buckets.")
    @Setting.Feature(icon = "retrofutureupdateaquatic:cod_bucket")
    public static final Fish fish = new Fish();

    @Config.LangKey("config.retrofutureupdateaquatic.turtles")
    @Config.Comment("Turtles, turtle eggs, scutes, the turtle shell and the Turtle Master potion.")
    @Setting.Feature(icon = "retrofutureupdateaquatic:scute")
    public static final Turtles turtles = new Turtles();

    @Config.LangKey("config.retrofutureupdateaquatic.dolphins")
    @Config.Comment("Dolphins and Dolphin's Grace.")
    @Setting.Feature(icon = "minecraft:fish@1")
    public static final Dolphins dolphins = new Dolphins();

    @Config.LangKey("config.retrofutureupdateaquatic.phantoms")
    @Config.Comment("Phantoms, phantom membrane and Slow Falling.")
    @Setting.Feature(icon = "retrofutureupdateaquatic:phantom_membrane")
    public static final Phantoms phantoms = new Phantoms();

    @Config.LangKey("config.retrofutureupdateaquatic.trident")
    @Config.Comment("The trident, its four enchantments, and the drowned.")
    @Setting.Feature(icon = "retrofutureupdateaquatic:trident")
    public static final Trident trident = new Trident();

    @Config.LangKey("config.retrofutureupdateaquatic.conduit")
    @Config.Comment("The conduit, Conduit Power, the nautilus shell and the heart of the sea.")
    @Setting.Feature(icon = "retrofutureupdateaquatic:conduit")
    public static final Conduit conduit = new Conduit();

    @Config.LangKey("config.retrofutureupdateaquatic.structures")
    @Config.Comment("Shipwrecks, ocean ruins, buried treasure and treasure maps.")
    @Setting.Feature(icon = "retrofutureupdateaquatic:heart_of_the_sea")
    public static final Structures structures = new Structures();

    @Config.LangKey("config.retrofutureupdateaquatic.oceans")
    @Config.Comment("1.13's ocean biomes, icebergs, and underwater caves and ravines.")
    @Setting.Feature(icon = "retrofuturecore:blue_ice")
    public static final Oceans oceans = new Oceans();

    @Config.LangKey("config.retrofutureupdateaquatic.bubbles")
    @Config.Comment("Bubble columns over soul sand and magma blocks.")
    @Setting.Feature(icon = "minecraft:soul_sand")
    public static final Bubbles bubbles = new Bubbles();

    @Config.LangKey("config.retrofutureupdateaquatic.blocks")
    @Config.Comment("Smaller 1.13 block and item changes: prismarine stairs and slabs, carved pumpkins, wood blocks and more.")
    @Setting.Feature(icon = "retrofutureupdateaquatic:prismarine_stairs")
    public static final Blocks blocks = new Blocks();

    @Config.LangKey("config.retrofutureupdateaquatic.mobs")
    @Config.Comment("1.13's changes to existing mobs.")
    @Setting.Feature(icon = "retrofutureupdateaquatic:nautilus_shell")
    public static final Mobs mobs = new Mobs();

    @Config.LangKey("config.retrofutureupdateaquatic.water")
    @Config.Comment("How water looks and feels: biome water colors, underwater fog, air refilling, floating items.")
    @Setting.Feature(icon = "minecraft:water_bucket")
    public static final Water water = new Water();

    @Config.LangKey("config.retrofutureupdateaquatic.swimming")
    @Config.Comment("Swimming and crawling: sprint under water to swim, and crawl where there is no room to stand.")
    @Setting.Feature(icon = "minecraft:trapdoor")
    public static final Swimming swimming = new Swimming();

    @Config.LangKey("config.retrofutureupdateaquatic.mechanics")
    @Config.Comment("1.13's changes to how existing blocks and mobs behave: leaf decay, squid spawning, item frames and smaller rules.")
    @Setting.Feature(icon = "minecraft:leaves")
    public static final Mechanics mechanics = new Mechanics();

    // ------------------------------------------------------------------------------------------
    // Categories. Each stream owns exactly one.
    // ------------------------------------------------------------------------------------------

    public static final class Woodset {
        // No "enabled" since 1.3.1: these blocks are RetroFutureCore's (its shared blocks), in every game.

        // RetroFutureCore strips the logs; Village & Pillage has the same switch, and either one off turns it off.
        @Config.Comment("Right-clicking a log with any axe strips it.")
        @Config.LangKey("config.retrofutureupdateaquatic.woodset.axeStripping")
        public boolean axeStripping = true;
    }

    public static final class Kelp {
        @Config.RequiresMcRestart
        @Config.Comment("Kelp, dried kelp, the dried kelp block and seagrass. Off, nothing is registered.")
        @Config.LangKey("config.retrofutureupdateaquatic.kelp.enabled")
        public boolean enabled = true;

        @Setting.NewChunks
        @Config.Comment("Kelp and seagrass generate in oceans and rivers in newly generated chunks.")
        @Config.LangKey("config.retrofutureupdateaquatic.kelp.generate")
        public boolean generate = true;

        @Config.Comment({"Kelp and seagrass sway, as in 1.13 (animated textures). Off, they stand still, which is faster",
                "on some graphics cards. Client only."})
        @Config.LangKey("config.retrofutureupdateaquatic.kelp.animated")
        public boolean animated = true;
    }

    public static final class Coral {
        @Config.RequiresMcRestart
        @Config.Comment("Coral blocks, coral, coral fans and their dead forms. Off, nothing is registered.")
        @Config.LangKey("config.retrofutureupdateaquatic.coral.enabled")
        public boolean enabled = true;

        @Setting.NewChunks
        @Config.Comment("Coral reefs generate in warm oceans in newly generated chunks.")
        @Config.LangKey("config.retrofutureupdateaquatic.coral.generate")
        public boolean generate = true;
    }

    public static final class Fish {
        @Config.RequiresMcRestart
        @Config.Comment("Cod, salmon, pufferfish and tropical fish as mobs, and their buckets. Off, nothing is registered.")
        @Config.LangKey("config.retrofutureupdateaquatic.fish.enabled")
        public boolean enabled = true;

        @Config.Comment({"Fish spawn on their own in oceans and rivers, under their own mob cap of 20. Off, they come",
                "only from spawn eggs, spawners, commands and buckets."})
        @Config.LangKey("config.retrofutureupdateaquatic.fish.spawn")
        public boolean spawn = true;
    }

    public static final class Turtles {
        @Config.RequiresMcRestart
        @Config.Comment("Turtles, turtle eggs, scutes, the turtle shell and Turtle Master. Off, nothing is registered.")
        @Config.LangKey("config.retrofutureupdateaquatic.turtles.enabled")
        public boolean enabled = true;

        @Config.RequiresMcRestart
        @Config.RangeInt(min = 0, max = 100)
        @Config.Comment({"How often turtles spawn on sandy beaches, against the other animals there (1.13: 5). 0 stops them",
                "spawning naturally."})
        @Config.LangKey("config.retrofutureupdateaquatic.turtles.spawnWeight")
        public int spawnWeight = 5;
    }

    public static final class Dolphins {
        @Config.RequiresMcRestart
        @Config.Comment("Dolphins and Dolphin's Grace. Off, nothing is registered.")
        @Config.LangKey("config.retrofutureupdateaquatic.dolphins.enabled")
        public boolean enabled = true;

        @Config.RequiresMcRestart
        @Config.RangeInt(min = 0, max = 100)
        @Config.Comment({"How often dolphins spawn in oceans, against the squid's 10. 0 stops natural spawning.",
                "Lukewarm and warm oceans get a fifth of this; cold and frozen oceans none."})
        @Config.LangKey("config.retrofutureupdateaquatic.dolphins.spawnWeight")
        public int spawnWeight = 10;
    }

    public static final class Phantoms {
        @Config.RequiresMcRestart
        @Config.Comment("Phantoms, phantom membrane and Slow Falling. Off, nothing is registered.")
        @Config.LangKey("config.retrofutureupdateaquatic.phantoms.enabled")
        public boolean enabled = true;

        @Config.Comment({"Phantoms spawn at night over players who have not slept for three days. Off, they never spawn",
                "on their own in any world; the doInsomnia game rule turns them off in one world."})
        @Config.LangKey("config.retrofutureupdateaquatic.phantoms.insomnia")
        public boolean insomnia = true;
    }

    public static final class Trident {
        @Config.RequiresMcRestart
        @Config.Comment("The trident, Loyalty, Riptide, Impaling, Channeling and the drowned. Off, nothing is registered.")
        @Config.LangKey("config.retrofutureupdateaquatic.trident.enabled")
        public boolean enabled = true;

        @Config.RequiresMcRestart
        @Config.Comment("Drowned spawn in oceans and rivers. Off, they come only from zombies that drown and from spawn eggs.")
        @Config.LangKey("config.retrofutureupdateaquatic.trident.drownedSpawn")
        public boolean drownedSpawn = true;

        @Config.Comment("A zombie underwater for 30 seconds turns into a drowned, and a husk into a zombie.")
        @Config.LangKey("config.retrofutureupdateaquatic.trident.zombiesConvert")
        public boolean zombiesConvert = true;

        @Setting.ListOf(Setting.Kind.ENTITY)
        @Config.Comment({"Mobs Impaling counts as aquatic, by entity id, besides squid, guardians and every other water mob.",
                "Ids of mods that are not installed are ignored."})
        @Config.LangKey("config.retrofutureupdateaquatic.trident.impalingMobs")
        public String[] impalingMobs = {
                "retrofutureupdateaquatic:cod", "retrofutureupdateaquatic:salmon", "retrofutureupdateaquatic:pufferfish",
                "retrofutureupdateaquatic:tropical_fish", "retrofutureupdateaquatic:dolphin", "retrofutureupdateaquatic:turtle"};
    }

    public static final class Conduit {
        @Config.RequiresMcRestart
        @Config.Comment("The conduit, Conduit Power, the nautilus shell and the heart of the sea. Off, nothing is registered.")
        @Config.LangKey("config.retrofutureupdateaquatic.conduit.enabled")
        public boolean enabled = true;
    }

    public static final class Structures {
        @Config.RequiresMcRestart
        @Config.Comment("Shipwrecks, ocean ruins, buried treasure and buried treasure maps. Off, none generate.")
        @Config.LangKey("config.retrofutureupdateaquatic.structures.enabled")
        public boolean enabled = true;
    }

    public static final class Oceans {
        @Config.RequiresMcRestart
        @Config.Comment("1.13's warm, lukewarm, cold and frozen oceans, icebergs, and underwater caves and ravines.")
        @Config.LangKey("config.retrofutureupdateaquatic.oceans.enabled")
        public boolean enabled = true;

        @Setting.NewChunks
        @Config.Comment("Underwater caves and ravines cut through ocean floors in newly generated chunks.")
        @Config.LangKey("config.retrofutureupdateaquatic.oceans.underwaterCaves")
        public boolean underwaterCaves = true;

        @Setting.NewChunks
        @Config.Comment({"Kelp, seagrass, coral, bubble columns, underwater caves, fish, dolphins, turtles and drowned also appear by",
                "themselves in other mods' dimensions with oceans, rivers or beaches. Off: only in vanilla's and data packs' dimensions."})
        @Config.LangKey("config.retrofutureupdateaquatic.oceans.moddedDimensions")
        public boolean moddedDimensions = false;
    }

    public static final class Bubbles {
        @Config.RequiresMcRestart
        @Config.Comment("Bubble columns over soul sand (upward) and magma blocks (downward). Off, nothing is registered.")
        @Config.LangKey("config.retrofutureupdateaquatic.bubbles.enabled")
        public boolean enabled = true;

        @Setting.NewChunks
        @Config.Comment("Bubble columns start over soul sand and magma blocks that world generation leaves under water, in newly generated chunks.")
        @Config.LangKey("config.retrofutureupdateaquatic.bubbles.generate")
        public boolean generate = true;
    }

    public static final class Blocks {
        @Config.RequiresMcRestart
        @Config.Comment("Prismarine stairs and slabs, carved pumpkins, wood blocks from logs and the other small changes.")
        @Config.LangKey("config.retrofutureupdateaquatic.blocks.enabled")
        public boolean enabled = true;

        @Config.Comment({"1.13's looser placement: pumpkins, jack o'lanterns and fence gates need no block under them,",
                "and doors can be placed against the side of a block."})
        @Config.LangKey("config.retrofutureupdateaquatic.blocks.placementRules")
        public boolean placementRules = true;
    }

    public static final class Mobs {
        @Config.RequiresMcRestart
        @Config.Comment("1.13's changes to existing mobs: undead sinking, squid ink, polar bears on ice and the rest.")
        @Config.LangKey("config.retrofutureupdateaquatic.mobs.enabled")
        public boolean enabled = true;

        @Config.Comment({"Zombies, skeletons and their kinds, and skeleton and zombie horses, sink in water instead of",
                "swimming to the surface, and no undead mob drowns."})
        @Config.LangKey("config.retrofutureupdateaquatic.mobs.undeadSink")
        public boolean undeadSink = true;

        @Config.Comment("Baby zombies burn in daylight like adult ones.")
        @Config.LangKey("config.retrofutureupdateaquatic.mobs.babyZombiesBurn")
        public boolean babyZombiesBurn = true;

        @Config.Comment("A squid that is hurt squirts a cloud of ink and swims away from whatever hurt it.")
        @Config.LangKey("config.retrofutureupdateaquatic.mobs.squidInk")
        public boolean squidInk = true;

        @Config.RequiresMcRestart
        @Config.Comment("Polar bears spawn on the ice of frozen oceans.")
        @Config.LangKey("config.retrofutureupdateaquatic.mobs.polarBearsOnIce")
        public boolean polarBearsOnIce = true;

        @Config.RequiresMcRestart
        @Config.Comment("Parrots imitate phantoms and drowned when those mobs are in the game.")
        @Config.LangKey("config.retrofutureupdateaquatic.mobs.parrotsImitate")
        public boolean parrotsImitate = true;

        @Config.Comment({"Skeleton horses keep their rider under water, move faster there than other horses, and make",
                "their own sounds under water."})
        @Config.LangKey("config.retrofutureupdateaquatic.mobs.skeletonHorsesUnderwater")
        public boolean skeletonHorsesUnderwater = true;
    }

    public static final class Water {
        @Config.RequiresMcRestart
        @Config.Comment("Biome water colors, underwater fog, gradual air refill and the rest of 1.13's water changes.")
        @Config.LangKey("config.retrofutureupdateaquatic.water.enabled")
        public boolean enabled = true;

        @Setting.Client
        @Config.RequiresMcRestart
        @Config.Comment({"1.13's water texture and its colors by biome: blue in most places, darker in cold biomes,",
                "purple in frozen ones, light green-gray in swamps, teal in warm oceans."})
        @Config.LangKey("config.retrofutureupdateaquatic.water.biomeColors")
        public boolean biomeColors = true;

        @Setting.Client
        @Setting.ListOf(Setting.Kind.BIOME)
        @Config.Comment({"Water and underwater fog colors of your own, ahead of the built-in ones: biome=water or biome=water,fog,",
                "in hex, e.g. biomesoplenty:bayou=0x4C6559,0x232317. modid:* covers every biome of a mod. Needs Biome",
                "Water Colors on. Bad entries are skipped and logged."})
        @Config.LangKey("config.retrofutureupdateaquatic.water.colorOverrides")
        public String[] colorOverrides = {};

        @Setting.Client
        @Config.Comment({"1.13's view under water: fog in the biome's water color, darker deeper down, and clearer",
                "the longer you stay under."})
        @Config.LangKey("config.retrofutureupdateaquatic.water.underwaterFog")
        public boolean underwaterFog = true;

        @Setting.Client
        @Config.Comment("Underwater ambience: a soft loop with bubbles and the odd distant sound while your head is under water.")
        @Config.LangKey("config.retrofutureupdateaquatic.water.ambience")
        public boolean ambience = true;

        @Config.RequiresMcRestart
        @Config.Comment({"Water dims light by 1 level per block instead of 3, so the sea floor is not pitch black.",
                "Light already worked out in existing chunks changes only where blocks change."})
        @Config.LangKey("config.retrofutureupdateaquatic.water.lightThroughWater")
        public boolean lightThroughWater = true;

        @Config.Comment("Air comes back a little at a time after you surface, instead of all at once.")
        @Config.LangKey("config.retrofutureupdateaquatic.water.gradualAir")
        public boolean gradualAir = true;

        @Config.Comment({"Dropped items and experience orbs float up in water instead of sinking. Checks every loaded",
                "item and orb once a tick."})
        @Config.LangKey("config.retrofutureupdateaquatic.water.floatingItems")
        public boolean floatingItems = true;

        @Setting.Client
        @Config.Comment("Jumping in shallow flowing water is a normal jump instead of swimming up slowly.")
        @Config.LangKey("config.retrofutureupdateaquatic.water.shallowJump")
        public boolean shallowJump = true;
    }

    public static final class Swimming {
        @Config.Comment({"Sprint with your head under water to swim: you lie flat in a 0.6-block-tall shape, move faster",
                "and follow where you look, and fit through one-block gaps. On a server, the server's setting counts."})
        @Config.LangKey("config.retrofutureupdateaquatic.swimming.enabled")
        public boolean enabled = true;

        @Config.Comment({"With no room to stand or sneak, you crawl instead, flat on the ground at sneaking speed, until",
                "there is room again: after swimming into a one-block gap, or under a closed trapdoor."})
        @Config.LangKey("config.retrofutureupdateaquatic.swimming.crawling")
        public boolean crawling = true;
    }

    public static final class Mechanics {
        @Config.Comment({"Leaves stay while a log is up to 6 blocks away through other leaves (1.12.2: 4), so large trees",
                "keep their whole canopy. Applies to every leaves block that uses vanilla's decay."})
        @Config.LangKey("config.retrofutureupdateaquatic.mechanics.leafDistance")
        public boolean leafDistance = true;

        @Config.RequiresMcRestart
        @Config.Comment("Squid spawn only in oceans and rivers, not in swamps, ponds or any other water.")
        @Config.LangKey("config.retrofutureupdateaquatic.mechanics.squidBiomes")
        public boolean squidBiomes = true;

        @Config.Comment("Item frames can be placed on floors and ceilings.")
        @Config.LangKey("config.retrofutureupdateaquatic.mechanics.floorItemFrames")
        public boolean floorItemFrames = true;

        @Setting.Client
        @Config.Comment({"The outline of the block you look at follows its shape: stairs, fences, panes, iron bars, hoppers,",
                "cauldrons, brewing stands and others are no longer outlined as a plain box."})
        @Config.LangKey("config.retrofutureupdateaquatic.mechanics.shapedOutlines")
        public boolean shapedOutlines = true;

        @Config.Comment("Signs and banners can be placed beside a cactus, which breaks it.")
        @Config.LangKey("config.retrofutureupdateaquatic.mechanics.cactusBreaksSigns")
        public boolean cactusBreaksSigns = true;

        @Config.Comment("Signs, banners, heads and redstone dust make a sound when placed.")
        @Config.LangKey("config.retrofutureupdateaquatic.mechanics.placementSounds")
        public boolean placementSounds = true;

        @Setting.NewChunks
        @Config.Comment("The flower pot in a witch hut holds a red mushroom, in newly generated chunks.")
        @Config.LangKey("config.retrofutureupdateaquatic.mechanics.witchHutMushroom")
        public boolean witchHutMushroom = true;

        @Config.Comment("Players in Creative can sleep with monsters nearby.")
        @Config.LangKey("config.retrofutureupdateaquatic.mechanics.creativeSleep")
        public boolean creativeSleep = true;

        @Config.Comment({"Chests join as in 1.13: a chest placed while sneaking stays single, so two chests can stand side by",
                "side, and a chest can be placed beside a double chest. A double chest stays as it is."})
        @Config.LangKey("config.retrofutureupdateaquatic.mechanics.chestPairing")
        public boolean chestPairing = true;

        @Config.Comment({"Furnaces keep the experience from what they smelt, items a hopper takes out included, and give all of",
                "it to the next player who takes from the output, or drop it when broken."})
        @Config.LangKey("config.retrofutureupdateaquatic.mechanics.furnaceXp")
        public boolean furnaceXp = true;

        @Config.Comment({"Using a filled map on a banner marks it on the map in the banner's color, with its name if it was",
                "named. Using the map on it again removes the mark."})
        @Config.LangKey("config.retrofutureupdateaquatic.mechanics.bannerMarkers")
        public boolean bannerMarkers = true;

        @Config.RequiresMcRestart
        @Config.Comment("Flowing water and lava spread only when a block next to them changes, not also at random times.")
        @Config.LangKey("config.retrofutureupdateaquatic.mechanics.liquidsSpreadOnUpdate")
        public boolean liquidsSpreadOnUpdate = true;

        @Config.Comment({"Tools, weapons and armor break on the use that brings their durability to 0, so the durability shown is the uses left.",
                "Other mods' items keep 1.12.2's rule."})
        @Config.LangKey("config.retrofutureupdateaquatic.mechanics.toolsBreakOnLastUse")
        public boolean toolsBreakOnLastUse = true;

        @Config.Comment("Only players can push a minecart they ride by walking forward; mobs riding one no longer steer it.")
        @Config.LangKey("config.retrofutureupdateaquatic.mechanics.minecartSteering")
        public boolean minecartSteering = true;

        @Setting.Client
        @Config.Comment("Levers that are on give off a small redstone particle now and then.")
        @Config.LangKey("config.retrofutureupdateaquatic.mechanics.leverParticles")
        public boolean leverParticles = true;

        @Config.Comment("Silk Touch on snow layers drops the snow layers, one for each layer.")
        @Config.LangKey("config.retrofutureupdateaquatic.mechanics.silkTouchSnow")
        public boolean silkTouchSnow = true;

        @Config.RequiresMcRestart
        @Config.Comment("Infested blocks break instantly and use up no tool durability. Left as they are with a 1.17 or later backport installed, which changes them again.")
        @Config.LangKey("config.retrofutureupdateaquatic.mechanics.infestedBlocks")
        public boolean infestedBlocks = true;

        @Config.Comment("A 2x2 spruce grown from saplings turns the ground around it to podzol.")
        @Config.LangKey("config.retrofutureupdateaquatic.mechanics.sprucePodzol")
        public boolean sprucePodzol = true;

        @Config.Comment("Beacons hum while they work, and make a sound when they start or stop working and when a player picks their powers.")
        @Config.LangKey("config.retrofutureupdateaquatic.mechanics.beaconSounds")
        public boolean beaconSounds = true;

        @Config.Comment("Dying to a bed that explodes in the Nether or the End shows its own death message, with a link to the bug report it comes from.")
        @Config.LangKey("config.retrofutureupdateaquatic.mechanics.bedDeathMessage")
        public boolean bedDeathMessage = true;

        @Config.Comment("Maps color each spot by its highest block, so stained glass, shulker boxes, cauldrons and other blocks that let light through show.")
        @Config.LangKey("config.retrofutureupdateaquatic.mechanics.mapsShowHighestBlock")
        public boolean mapsShowHighestBlock = true;

        @Config.Comment("Hovering an advancement's name in chat shows its description in the advancement's color too: green, or dark purple for a challenge.")
        @Config.LangKey("config.retrofutureupdateaquatic.mechanics.advancementColors")
        public boolean advancementColors = true;

        @Setting.Client
        @Config.Comment("The player list (Tab) sorts names without regard to capital letters.")
        @Config.LangKey("config.retrofutureupdateaquatic.mechanics.playerListOrder")
        public boolean playerListOrder = true;

        @Setting.Client
        @Config.Comment("Clicking an item in the Creative inventory selects the search text, so the next typing replaces it.")
        @Config.LangKey("config.retrofutureupdateaquatic.mechanics.creativeSearchSelect")
        public boolean creativeSearchSelect = true;
    }

    // ------------------------------------------------------------------------------------------

    /** Saves edits made in the in-game config screen. */
    @Mod.EventBusSubscriber(modid = RetroFutureUpdateAquatic.MOD_ID)
    public static final class EventHandler {
        private EventHandler() {
        }

        @SubscribeEvent
        public static void onConfigChanged(ConfigChangedEvent.OnConfigChangedEvent event) {
            if (RetroFutureUpdateAquatic.MOD_ID.equals(event.getModID())) {
                ConfigManager.sync(RetroFutureUpdateAquatic.MOD_ID, Config.Type.INSTANCE);
            }
        }
    }

    private ModConfig() {
    }
}
