package com.canoestudio.retrofuturegamedrops;

import com.canoestudio.retrofuturecore.settings.Setting;
import net.minecraftforge.common.config.Config;
import net.minecraftforge.common.config.ConfigManager;
import net.minecraftforge.fml.client.event.ConfigChangedEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;

/**
 * Configuration: one category per stream (docs/PLAN.md), each with an {@code enabled} switch.
 *
 * <h2>Rules for streams</h2>
 * <ul>
 *   <li>A stream edits only inside its own category class, between its markers.</li>
 *   <li>Category classes extend {@code Object} directly. Forge 1.12 crashes at startup ("Unknown type")
 *       on a category class that extends another one.</li>
 *   <li>{@code enabled} is read once, during registration, and needs a restart: switching a stream off
 *       means its blocks and items are never registered, so a world that has them loses them.</li>
 *   <li>A changed default never reaches an installed game (Forge keeps the value in the file), so a
 *       default that must change gets a new key.</li>
 *   <li>Every field has an explicit {@code @Config.LangKey}; its name and {@code .tooltip} lines are in
 *       en_us.lang (family Rule 4; tooltips from {@code tools/lang/build_langs.py config}).</li>
 *   <li>Each category's icon names the stream's own item first and a vanilla stand-in after the {@code |}, so
 *       the settings screen shows something before the stream is built.</li>
 * </ul>
 */
@Config(modid = RetroFutureGameDrops.MOD_ID, name = RetroFutureGameDrops.MOD_ID)
public final class ModConfig {

    @Setting.Feature(icon = "retrofuturegamedrops:golden_dandelion|minecraft:yellow_flower")
    @Config.LangKey("config.retrofuturegamedrops.babies")
    @Config.Comment("The golden dandelion, the new babies, name tag recipes and the adult sound variants.")
    public static final Babies babies = new Babies();

    @Setting.Feature(icon = "retrofuturegamedrops:sulfur|minecraft:gunpowder")
    @Config.LangKey("config.retrofuturegamedrops.sulfur")
    @Config.Comment("Sulfur and cinnabar blocks, potent sulfur, sulfur spikes and the music disc Bounce.")
    public static final Sulfur sulfur = new Sulfur();

    @Setting.Feature(icon = "retrofuturegamedrops:sulfur_cube_bucket|minecraft:slime_ball")
    @Config.LangKey("config.retrofuturegamedrops.sulfurCube")
    @Config.Comment("The sulfur cube.")
    public static final SulfurCube sulfurCube = new SulfurCube();

    @Setting.Feature(icon = "retrofuturegamedrops:potent_sulfur|minecraft:magma")
    @Config.LangKey("config.retrofuturegamedrops.sulfurCaves")
    @Config.Comment("The sulfur caves and sulfur springs.")
    public static final SulfurCaves sulfurCaves = new SulfurCaves();

    @Setting.Feature(icon = "retrofuturegamedrops:poplar_sapling|minecraft:sapling@2")
    @Config.LangKey("config.retrofuturegamedrops.poplar")
    @Config.Comment("Poplar wood, the red shrub, shelf mushrooms and the dappled forest.")
    public static final Poplar poplar = new Poplar();

    @Setting.Feature(icon = "retrofuturegamedrops:straw_bed|minecraft:hay_block")
    @Config.LangKey("config.retrofuturegamedrops.softBlocks")
    @Config.Comment("Wool and concrete stairs and slabs, cushions and straw beds.")
    public static final SoftBlocks softBlocks = new SoftBlocks();

    @Setting.Feature(icon = "minecraft:map")
    @Config.LangKey("config.retrofuturegamedrops.camps")
    @Config.Comment("Abandoned camps and explorer maps.")
    public static final Camps camps = new Camps();

    @Setting.Feature(icon = "minecraft:painting")
    @Config.LangKey("config.retrofuturegamedrops.lookAndFeel")
    @Config.Comment("26.x's menus and screens. Backport Core's Look & Feel page has the same switches.")
    public static final LookAndFeel lookAndFeel = new LookAndFeel();
    @Setting.Feature(icon = "minecraft:clock")
    @Config.LangKey("config.retrofuturegamedrops.changes")
    @Config.Comment("26.x's changes to commands, mobs, blocks and items 1.12.2 already has.")
    public static final Changes changes = new Changes();

    // ------------------------------------------------------------------------------------------

    @Setting.Feature(icon = "retrofuturegamedrops:packed_ice_bricks|minecraft:packed_ice")
    @Config.LangKey("config.retrofuturegamedrops.iceBlocks")
    @Config.Comment("26.4's packed ice bricks, chiseled packed ice and snow bricks; the calcite set with Caves & Cliffs; chiseled soulshale with Wild Update.")
    public static final IceBlocks iceBlocks = new IceBlocks();

    @Setting.Feature(icon = "retrofuturegamedrops:icicle|minecraft:packed_ice")
    @Config.LangKey("config.retrofuturegamedrops.iceCaves")
    @Config.Comment("26.4's ice caves: icicles, ice crystals, brittle ice, crevasses and the biome under cold land.")
    public static final IceCaves iceCaves = new IceCaves();

    @Setting.Feature(icon = "retrofuturegamedrops:ice_ball|minecraft:snowball")
    @Config.LangKey("config.retrofuturegamedrops.frostbite")
    @Config.Comment("26.4's frostbite, ice balls, the Freezing effect and its potions, and the zombie, husk and drowned conversions in powder snow.")
    public static final Frostbite frostbite = new Frostbite();

    @Setting.Feature(icon = "retrofuturegamedrops:music_disc_flurry|minecraft:jukebox")
    @Config.LangKey("config.retrofuturegamedrops.jukebox")
    @Config.Comment("26.4's jukebox playlists (the discs in a chest on top) and the music disc Flurry.")
    public static final Jukebox jukebox = new Jukebox();


    public static final class Jukebox {
        @Config.RequiresMcRestart
        @Config.Comment("Off, nothing is registered, and a world that has them loses them.")
        @Config.LangKey("config.retrofuturegamedrops.jukebox.enabled")
        public boolean enabled = true;
    }

    public static final class Frostbite {
        @Config.RequiresMcRestart
        @Config.Comment("Off, nothing is registered, and a world that has them loses them.")
        @Config.LangKey("config.retrofuturegamedrops.frostbite.enabled")
        public boolean enabled = true;
    }

    public static final class IceCaves {
        @Config.RequiresMcRestart
        @Config.Comment("Off, nothing is registered, and a world that has them loses them.")
        @Config.LangKey("config.retrofuturegamedrops.iceCaves.enabled")
        public boolean enabled = true;
    }

    public static final class IceBlocks {
        @Config.RequiresMcRestart
        @Config.Comment("Off, nothing is registered, and a world that has them loses them.")
        @Config.LangKey("config.retrofuturegamedrops.iceBlocks.enabled")
        public boolean enabled = true;
    }

    public static final class Babies {
        @Config.RequiresMcRestart
        @Config.Comment("Off, nothing is registered, and a world that has them loses them.")
        @Config.LangKey("config.retrofuturegamedrops.babies.enabled")
        public boolean enabled = true;

        // --- Babies fields ---
        @Setting.Look("backports")
        @Config.Comment("26.1's baby models and textures for 1.12.2's babies and the other backports' (Trails & Tales' camels, snifflets and armadillos). Off, babies are shrunken adults.")
        @Config.LangKey("config.retrofuturegamedrops.babies.babyModels")
        public boolean babyModels = true;

        @Setting.Look("backports")
        @Config.Comment("26.1's adult rabbit: its model, textures and animations, the hop and a resting rabbit sitting up to look around. Off, adult rabbits are 1.12.2's.")
        @Config.LangKey("config.retrofuturegamedrops.babies.adultRabbit")
        public boolean adultRabbit = true;
        // --- end Babies ---
    }

    public static final class Sulfur {
        @Config.RequiresMcRestart
        @Config.Comment("Off, nothing is registered, and a world that has them loses them.")
        @Config.LangKey("config.retrofuturegamedrops.sulfur.enabled")
        public boolean enabled = true;

        // --- Sulfur fields ---
        // --- end Sulfur ---
    }

    public static final class SulfurCube {
        @Config.RequiresMcRestart
        @Config.Comment("Off, nothing is registered, and a world that has them loses them.")
        @Config.LangKey("config.retrofuturegamedrops.sulfurCube.enabled")
        public boolean enabled = true;

        // --- SulfurCube fields ---
        @Config.RequiresMcRestart
        @Config.Comment("More blocks a sulfur cube swallows, one per line: modid:block=kind or modid:block@meta=kind. "
                + "The kinds are bouncy, cold, explosive, fast_flat, fast_sliding, high_resistance, hot, light, regular, "
                + "slow_bouncy, slow_flat, slow_sliding and sticky. Blocks another mod lists in the ore dictionary as "
                + "stone, cobblestone, logs, planks, wool, ores or metal blocks are swallowed already.")
        @Config.LangKey("config.retrofuturegamedrops.sulfurCube.extraBlocks")
        public String[] extraBlocks = {};
        // --- end SulfurCube ---
    }

    public static final class SulfurCaves {
        @Config.RequiresMcRestart
        @Setting.NewChunks
        @Config.Comment("Sulfur caves and sulfur springs generate in newly generated chunks.")
        @Config.LangKey("config.retrofuturegamedrops.sulfurCaves.enabled")
        public boolean enabled = true;

        // --- SulfurCaves fields ---
        // --- end SulfurCaves ---
    }

    public static final class Poplar {
        @Config.RequiresMcRestart
        @Config.Comment("Off, nothing is registered, and a world that has them loses them.")
        @Config.LangKey("config.retrofuturegamedrops.poplar.enabled")
        public boolean enabled = true;

        // --- Poplar fields ---
        @Config.RequiresMcRestart
        @Setting.NewChunks
        @Config.Comment("Dappled forests generate in newly generated chunks. Off, the biome is not registered.")
        @Config.LangKey("config.retrofuturegamedrops.poplar.generateBiome")
        public boolean generateBiome = true;
        // --- end Poplar ---
    }

    public static final class SoftBlocks {
        @Config.RequiresMcRestart
        @Config.Comment("Off, nothing is registered, and a world that has them loses them.")
        @Config.LangKey("config.retrofuturegamedrops.softBlocks.enabled")
        public boolean enabled = true;

        // --- SoftBlocks fields ---
        // --- end SoftBlocks ---
    }

    public static final class Camps {
        @Config.RequiresMcRestart
        @Setting.NewChunks
        @Config.Comment("Abandoned camps generate in newly generated chunks.")
        @Config.LangKey("config.retrofuturegamedrops.camps.enabled")
        public boolean enabled = true;

        // --- Camps fields ---
        // --- end Camps ---
    }

    public static final class LookAndFeel {
        @Config.RequiresMcRestart
        @Config.Comment("Off, this mod adds none of 26.x's menus and screens, and an older backport's stay.")
        @Config.LangKey("config.retrofuturegamedrops.lookAndFeel.enabled")
        public boolean enabled = true;

        // --- LookAndFeel fields ---
        @Config.RequiresMcRestart
        @Setting.Look("title")
        @Config.Comment("26.3's title screen panorama: the dappled forest with an abandoned camp.")
        @Config.LangKey("config.retrofuturegamedrops.lookAndFeel.panorama")
        public boolean panorama = true;

        @Config.RequiresMcRestart
        @Setting.Look("title")
        @Config.Comment("26.1 to 26.3's splash text changes.")
        @Config.LangKey("config.retrofuturegamedrops.lookAndFeel.splashes")
        public boolean splashes = true;

        @Config.RequiresMcRestart
        @Setting.Look("music")
        @Config.Comment("26.2's menu music: fingerspit's Ebb, Home, Memories, Nightly and Shores in place of 1.21.6's five.")
        @Config.LangKey("config.retrofuturegamedrops.lookAndFeel.menuMusic")
        public boolean menuMusic = true;

        @Config.RequiresMcRestart
        @Setting.Look("music")
        @Config.Comment("26.2's game music: fingerspit's Ebb, Home, Memories, Nightly and Shores play among the other tracks in survival and creative.")
        @Config.LangKey("config.retrofuturegamedrops.lookAndFeel.gameMusic")
        public boolean gameMusic = true;

        @Config.RequiresMcRestart
        @Setting.Look("menus")
        @Config.Comment("26.2's pause menu: Report Bugs, Give Feedback, Friends and Player Reporting as one row of icon buttons.")
        @Config.LangKey("config.retrofuturegamedrops.lookAndFeel.pauseMenu")
        public boolean pauseMenu = true;

        @Config.RequiresMcRestart
        @Setting.Look("title")
        @Config.Comment("26.2's title screen: Friends, Language and Accessibility as one row of icon buttons under Realms.")
        @Config.LangKey("config.retrofuturegamedrops.lookAndFeel.titleScreen")
        public boolean titleScreen = true;

        @Setting.Look("menus")
        @Config.Comment("26.3's World Options screen on the pause menu, in place of Open to LAN; Difficulty leaves the Options screen.")
        @Config.LangKey("config.retrofuturegamedrops.lookAndFeel.worldOptions")
        public boolean worldOptions = true;
        // --- end LookAndFeel ---
    }

    public static final class Changes {
        @Config.Comment("Off, every change below is off and 1.12.2's behavior is back.")
        @Config.LangKey("config.retrofuturegamedrops.changes.enabled")
        public boolean enabled = true;

        // --- Changes fields ---
        @Config.Comment("Snow layers can be placed and fall on packed ice (26.4).")
        @Config.LangKey("config.retrofuturegamedrops.changes.snowOnPackedIce")
        public boolean snowOnPackedIce = true;

        @Config.Comment({"Mushrooms stay on any block whose top supports their middle, in any light; they still spread only in",
                "light under 13 (26.4). World generation keeps 1.12.2's rule."})
        @Config.LangKey("config.retrofuturegamedrops.changes.mushroomsAnyLight")
        public boolean mushroomsAnyLight = true;

        @Config.Comment("Ice, packed ice, frosted ice and blue ice sound as 26.4's own sets, and ice in a frozen lake resonates (26.4).")
        @Config.LangKey("config.retrofuturegamedrops.changes.iceSounds")
        public boolean iceSounds = true;

        @Config.Comment("Ice and frosted ice hide their faces against ice, frosted ice and brittle ice (26.4).")
        @Config.LangKey("config.retrofuturegamedrops.changes.iceFaces")
        public boolean iceFaces = true;

        @Config.Comment("Frosted ice sends a vibration each time it cracks (26.4).")
        @Config.LangKey("config.retrofuturegamedrops.changes.frostedIceVibrations")
        public boolean frostedIceVibrations = true;

        @Config.Comment("Snowballs knock players back (26.4).")
        @Config.LangKey("config.retrofuturegamedrops.changes.snowballKnockback")
        public boolean snowballKnockback = true;

        @Config.Comment("A carrot on a stick boosts a pig for 7 to 35 seconds instead of 7 to 49 (26.4).")
        @Config.LangKey("config.retrofuturegamedrops.changes.steeringBoost")
        public boolean steeringBoost = true;

        @Config.Comment("A perching ender dragon takes no damage from snowballs, eggs, ice balls or other thrown things (26.4).")
        @Config.LangKey("config.retrofuturegamedrops.changes.dragonPerchThrown")
        public boolean dragonPerchThrown = true;

        @Config.Comment({"/time runs on world clocks: set day, noon, night and midnight go forward to the next one; pause,",
                "resume and rate; of <clock>; query time and timelines; 26.1's messages (26.1)."})
        @Config.LangKey("config.retrofuturegamedrops.changes.timeCommand")
        public boolean timeCommand = true;

        @Config.Comment("/gamerule answers with 26.x's messages, and setting a rule to its current value is an error (26.3).")
        @Config.LangKey("config.retrofuturegamedrops.changes.gameRuleMessages")
        public boolean gameRuleMessages = true;

        @Config.Comment("Team colors take only their lowercase names with underscores, such as dark_purple (26.2).")
        @Config.LangKey("config.retrofuturegamedrops.changes.teamColorNames")
        public boolean teamColorNames = true;

        @Config.Comment("Beds send what falls on them back up at 75% of its speed instead of 66% (26.2).")
        @Config.LangKey("config.retrofuturegamedrops.changes.bedBounce")
        public boolean bedBounce = true;

        @Config.RequiresMcRestart
        @Config.Comment("Mushroom stew is made from a bowl and any two mushrooms (26.3).")
        @Config.LangKey("config.retrofuturegamedrops.changes.mushroomStew")
        public boolean mushroomStew = true;

        @Config.Comment({"With a shield in the off hand, using a hoe or shovel raises the shield; sneak to till or make paths",
                "(26.3)."})
        @Config.LangKey("config.retrofuturegamedrops.changes.shieldBeforeTools")
        public boolean shieldBeforeTools = true;

        @Config.Comment("Endermen riding something take damage from projectiles and never teleport (26.3).")
        @Config.LangKey("config.retrofuturegamedrops.changes.endermenRiding")
        public boolean endermenRiding = true;

        @Config.Comment({"Endermen never teleport onto bedrock, signs or waterlogged blocks, or into fire, cactus, magma and the",
                "like; shulkers never onto bedrock (26.3)."})
        @Config.LangKey("config.retrofuturegamedrops.changes.teleportTargets")
        public boolean teleportTargets = true;

        @Config.Comment("An arrow an enderman dodges flies on, instead of bouncing back or sticking in it (26.3).")
        @Config.LangKey("config.retrofuturegamedrops.changes.endermenArrows")
        public boolean endermenArrows = true;

        @Config.Comment("Endermen never put their block down on bedrock or where an entity, such as an item frame, is (26.3).")
        @Config.LangKey("config.retrofuturegamedrops.changes.endermenPlacing")
        public boolean endermenPlacing = true;

        @Config.Comment("A dark oak sapling without the other three of its 2x2 cannot be bone mealed (26.3).")
        @Config.LangKey("config.retrofuturegamedrops.changes.saplingBonemeal")
        public boolean saplingBonemeal = true;

        @Config.Comment("Players cannot trample farmland inside a server's spawn protection (26.3).")
        @Config.LangKey("config.retrofuturegamedrops.changes.spawnTrampling")
        public boolean spawnTrampling = true;

        @Config.Comment("Mobs on a lead or riding something never despawn (26.1).")
        @Config.LangKey("config.retrofuturegamedrops.changes.leashedMobsStay")
        public boolean leashedMobsStay = true;

        @Config.Comment("Endermen, shulkers and chorus fruit eaters leave a trail of portal particles where they teleport (26.3).")
        @Config.LangKey("config.retrofuturegamedrops.changes.teleportTrails")
        public boolean teleportTrails = true;

        @Config.Comment("A persistent skeleton trap horse (a named one, for example) never vanishes (26.1).")
        @Config.LangKey("config.retrofuturegamedrops.changes.persistentTrapHorses")
        public boolean persistentTrapHorses = true;

        @Config.Comment("Persistent mobs (named ones, for example) stop wandering when no player is within 32 blocks (26.3).")
        @Config.LangKey("config.retrofuturegamedrops.changes.persistentMobsIdle")
        public boolean persistentMobsIdle = true;

        @Config.Comment("Leader zombies spawn with their raised maximum health filled (26.1).")
        @Config.LangKey("config.retrofuturegamedrops.changes.leaderZombieHealth")
        public boolean leaderZombieHealth = true;

        @Config.Comment("Witches throw their potions more slowly within 2 blocks, so they no longer miss up close (26.1).")
        @Config.LangKey("config.retrofuturegamedrops.changes.witchCloseThrows")
        public boolean witchCloseThrows = true;

        @Config.Comment("On Peaceful, dispensers keep the spawn eggs of monsters instead of using them up (26.2).")
        @Config.LangKey("config.retrofuturegamedrops.changes.peacefulSpawnEggs")
        public boolean peacefulSpawnEggs = true;

        @Config.Comment("Unbreaking works on the helmet a zombie or skeleton wears against the sun (26.3).")
        @Config.LangKey("config.retrofuturegamedrops.changes.sunDamageEnchantments")
        public boolean sunDamageEnchantments = true;

        @Config.Comment("Spectators go through nether portals, end portals and end gateways (26.3).")
        @Config.LangKey("config.retrofuturegamedrops.changes.spectatorPortals")
        public boolean spectatorPortals = true;

        @Config.Comment("Ocelots spawn in jungles on Peaceful too: the monster spawn pass runs, its monsters refused (26.2).")
        @Config.LangKey("config.retrofuturegamedrops.changes.ocelotsPeaceful")
        public boolean ocelotsPeaceful = true;

        @Config.Comment({"Chat and commands have their own spam counters, set by chat-spam-threshold-seconds and",
                "command-spam-threshold-seconds in server.properties (10 each; 0 never kicks). Open to LAN never kicks (26.2)."})
        @Config.LangKey("config.retrofuturegamedrops.changes.spamThresholds")
        public boolean spamThresholds = true;

        @Config.Comment({"The host changing their own game mode with /gamemode (or F3 + N) also changes the world's default",
                "game mode (26.2; 26.3 took this back out, so it is off by default)."})
        @Config.LangKey("config.retrofuturegamedrops.changes.hostGameModeDefault")
        public boolean hostGameModeDefault = false;

        @Config.Comment({"/advancement grant and revoke take several players and answer as 26.3 does: how many players",
                "and advancements, and an error only when nothing changed (26.2, 26.3)."})
        @Config.LangKey("config.retrofuturegamedrops.changes.advancementCounts")
        public boolean advancementCounts = true;

        @Config.Comment({"/scoreboard teams join and leave answer as 26.3's /team does: the members that joined or left,",
                "and no error for those already out of a team (26.3)."})
        @Config.LangKey("config.retrofuturegamedrops.changes.teamJoinCounts")
        public boolean teamJoinCounts = true;

        @Config.Comment("/unpublish closes a world opened to LAN: other players leave and it stops being listed (26.2).")
        @Config.LangKey("config.retrofuturegamedrops.changes.unpublish")
        public boolean unpublish = true;
        // --- end Changes ---
    }

    // ------------------------------------------------------------------------------------------

    /** Saves edits made in the in-game config screen. */
    @Mod.EventBusSubscriber(modid = RetroFutureGameDrops.MOD_ID)
    public static final class EventHandler {
        private EventHandler() {
        }

        @SubscribeEvent
        public static void onConfigChanged(ConfigChangedEvent.OnConfigChangedEvent event) {
            if (RetroFutureGameDrops.MOD_ID.equals(event.getModID())) {
                ConfigManager.sync(RetroFutureGameDrops.MOD_ID, Config.Type.INSTANCE);
            }
        }
    }

    private ModConfig() {
    }
}
