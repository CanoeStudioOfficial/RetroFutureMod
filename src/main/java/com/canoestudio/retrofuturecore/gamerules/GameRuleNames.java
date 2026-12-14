package com.canoestudio.retrofuturecore.gamerules;

import com.canoestudio.retrofuturecore.RetroFutureCore;
import com.canoestudio.retrofuturecore.CoreConfig;
import com.canoestudio.retrofuturecore.presentation.Presentation;

import net.minecraft.world.GameRules;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeSet;
import java.util.concurrent.ConcurrentHashMap;

public final class GameRuleNames {

    public static final String SINCE = "1.21.11";
    public static final String NAMESPACE = "minecraft:";

    public static final String FIRE = "fire_spread_radius_around_player";
    public static final String DO_FIRE_TICK = "doFireTick";
    public static final String FIRE_AWAY = "allowFireTicksAwayFromPlayer";
    public static final String FIRE_RADIUS_KEY = "fireSpreadRadiusAroundPlayer";
    public static final int FIRE_DEFAULT = 128;

    public static final class Alias {
        public final String current;
        @Nullable
        public final String old;
        public final boolean inverted;

        Alias(String current, @Nullable String old, boolean inverted) {
            this.current = current;
            this.old = old;
            this.inverted = inverted;
        }
    }

    private static final Map<String, Alias> BY_NAME = new HashMap<String, Alias>();
    private static final Map<String, String> CURRENT_OF = new LinkedHashMap<String, String>();
    private static final Map<String, String> PAIRED = new ConcurrentHashMap<String, String>();
    private static final Map<String, String> ADDED = new ConcurrentHashMap<String, String>();
    private static volatile boolean checked;

    static {
        // 26.4-pre-1's GameRuleRegistryFix (unchanged since 1.21.11), minus pvp (the same name in both).
        alias("advance_time", "doDaylightCycle");
        alias("advance_weather", "doWeatherCycle");
        alias("allow_entering_nether_using_portals", "allowEnteringNetherUsingPortals");
        alias("block_drops", "doTileDrops");
        alias("block_explosion_drop_decay", "blockExplosionDropDecay");
        alias("command_block_output", "commandBlockOutput");
        alias("command_blocks_work", "commandBlocksEnabled");
        alias("drowning_damage", "drowningDamage");
        inverted("elytra_movement_check", "disableElytraMovementCheck");
        alias("ender_pearls_vanish_on_death", "enderPearlsVanishOnDeath");
        alias("entity_drops", "doEntityDrops");
        alias("fall_damage", "fallDamage");
        alias("fire_damage", "fireDamage");
        add(new Alias(FIRE, null, false));
        alias("forgive_dead_players", "forgiveDeadPlayers");
        alias("freeze_damage", "freezeDamage");
        alias("global_sound_events", "globalSoundEvents");
        alias("immediate_respawn", "doImmediateRespawn");
        alias("keep_inventory", "keepInventory");
        alias("lava_source_conversion", "lavaSourceConversion");
        alias("limited_crafting", "doLimitedCrafting");
        alias("locator_bar", "locatorBar");
        alias("log_admin_commands", "logAdminCommands");
        alias("max_block_modifications", "commandModificationBlockLimit");
        alias("max_command_forks", "maxCommandForkCount");
        alias("max_command_sequence_length", "maxCommandChainLength");
        alias("max_entity_cramming", "maxEntityCramming");
        alias("max_minecart_speed", "minecartMaxSpeed");
        alias("max_snow_accumulation_height", "snowAccumulationHeight");
        alias("mob_drops", "doMobLoot");
        alias("mob_explosion_drop_decay", "mobExplosionDropDecay");
        alias("mob_griefing", "mobGriefing");
        alias("natural_health_regeneration", "naturalRegeneration");
        inverted("player_movement_check", "disablePlayerMovementCheck");
        alias("players_nether_portal_creative_delay", "playersNetherPortalCreativeDelay");
        alias("players_nether_portal_default_delay", "playersNetherPortalDefaultDelay");
        alias("players_sleeping_percentage", "playersSleepingPercentage");
        alias("projectiles_can_break_blocks", "projectilesCanBreakBlocks");
        inverted("raids", "disableRaids");
        alias("random_tick_speed", "randomTickSpeed");
        alias("reduced_debug_info", "reducedDebugInfo");
        alias("respawn_radius", "spawnRadius");
        alias("send_command_feedback", "sendCommandFeedback");
        alias("show_advancement_messages", "announceAdvancements");
        alias("show_death_messages", "showDeathMessages");
        alias("spawn_mobs", "doMobSpawning");
        alias("spawn_monsters", "spawnMonsters");
        alias("spawn_patrols", "doPatrolSpawning");
        alias("spawn_phantoms", "doInsomnia");
        alias("spawn_wandering_traders", "doTraderSpawning");
        alias("spawn_wardens", "doWardenSpawning");
        alias("spawner_blocks_work", "spawnerBlocksEnabled");
        alias("spectators_generate_chunks", "spectatorsGenerateChunks");
        alias("spread_vines", "doVinesSpread");
        alias("tnt_explodes", "tntExplodes");
        alias("tnt_explosion_drop_decay", "tntExplosionDropDecay");
        alias("universal_anger", "universalAnger");
        alias("water_source_conversion", "waterSourceConversion");
        CURRENT_OF.put(DO_FIRE_TICK, FIRE);
        CURRENT_OF.put(FIRE_AWAY, FIRE);
        CURRENT_OF.put(FIRE_RADIUS_KEY, FIRE);
        // 1.20.5 to 1.21.10's other name for command_blocks_work.
        CURRENT_OF.put("enableCommandBlocks", "command_blocks_work");
    }

    private GameRuleNames() {
    }

    private static void alias(String current, String old) {
        add(new Alias(current, old, false));
    }

    private static void inverted(String current, String old) {
        add(new Alias(current, old, true));
    }

    private static void add(Alias alias) {
        BY_NAME.put(alias.current, alias);
        BY_NAME.put(NAMESPACE + alias.current, alias);
        if (alias.old != null) {
            CURRENT_OF.put(alias.old, alias.current);
        }
    }

    // ------------------------------------------------------------------------------------------
    // Names
    // ------------------------------------------------------------------------------------------

    public static boolean showCurrent() {
        Boolean forced = forcedForTests;
        if (forced != null) {
            return forced;
        }
        return CoreConfig.commands.gameRuleNames && Presentation.isAtLeast(SINCE);
    }

    @Nullable
    private static volatile Boolean forcedForTests;

    public static void showCurrentForTests(@Nullable Boolean shown) {
        forcedForTests = shown;
    }

    public static boolean isAlias(@Nullable String name) {
        return name != null && (BY_NAME.containsKey(name) || (!PAIRED.isEmpty() && PAIRED.containsKey(name)));
    }

    @Nullable
    public static Alias alias(String name) {
        Alias a = BY_NAME.get(name);
        if (a == null && !PAIRED.isEmpty()) {
            String to = PAIRED.get(name);
            a = to == null ? null : BY_NAME.get(to);
        }
        return a;
    }

    @Nullable
    public static String currentOf(String old) {
        return CURRENT_OF.get(old);
    }

    public static String storedName(String name) {
        Alias a = alias(name);
        if (a == null) {
            return name;
        }
        return a.old != null ? a.old : DO_FIRE_TICK;
    }

    public static List<String> shownNames(GameRules rules, boolean qualified) {
        TreeSet<String> out = new TreeSet<String>();
        boolean current = showCurrent();
        for (String id : rules.getRules()) {
            if (PAIRED.containsKey(id)) {
                continue;
            }
            String now = current ? CURRENT_OF.get(id) : null;
            if (now == null) {
                if (!FIRE_RADIUS_KEY.equals(id)) {
                    out.add(id);
                }
                continue;
            }
            out.add(now);
            if (qualified) {
                out.add(NAMESPACE + now);
            }
        }
        return new ArrayList<String>(out);
    }

    public static String shownName(String typed) {
        return showCurrent() ? shownNameAlways(typed) : typed;
    }

    public static String shownNameAlways(String typed) {
        Alias a = alias(typed);
        if (a != null) {
            return a.current;
        }
        String now = CURRENT_OF.get(typed);
        return now != null ? now : typed;
    }

    // ------------------------------------------------------------------------------------------
    // Pairing (another mod's own rule that is a current one)
    // ------------------------------------------------------------------------------------------

    public static void pair(String modRule, String current, String mod) {
        if (!BY_NAME.containsKey(current) || BY_NAME.containsKey(modRule) || CURRENT_OF.containsKey(modRule)) {
            throw new IllegalArgumentException(modRule + " -> " + current);
        }
        PAIRED.put(modRule, current);
        RetroFutureCore.LOGGER.info("Backport check: game rule {} ({}) paired with {} ({})", modRule, mod, current, storedName(current));
    }

    public static Map<String, String> paired() {
        return Collections.unmodifiableMap(PAIRED);
    }

    // ------------------------------------------------------------------------------------------
    // P96's hooks: this GameRules, under the old name
    // ------------------------------------------------------------------------------------------

    public static String getString(GameRules rules, String name) {
        Alias a = alias(name);
        if (a.old == null) {
            return String.valueOf(fireSpreadRadius(rules));
        }
        String v = rules.getString(a.old);
        return a.inverted ? invert(v) : v;
    }

    public static boolean getBoolean(GameRules rules, String name) {
        Alias a = alias(name);
        if (a.old == null) {
            return false;
        }
        boolean v = rules.getBoolean(a.old);
        return a.inverted != v;
    }

    public static int getInt(GameRules rules, String name) {
        Alias a = alias(name);
        if (a.old == null) {
            return fireSpreadRadius(rules);
        }
        return rules.getInt(a.old);
    }

    public static boolean hasRule(GameRules rules, String name) {
        return rules.hasRule(storedName(name));
    }

    public static boolean areSameType(GameRules rules, String name, GameRules.ValueType type) {
        Alias a = alias(name);
        if (a.old == null) {
            return type == GameRules.ValueType.NUMERICAL_VALUE;
        }
        return rules.areSameType(a.old, type);
    }

    public static void setOrCreateGameRule(GameRules rules, String name, String value) {
        Alias a = alias(name);
        if (a.old == null) {
            setFireSpreadRadius(rules, value);
            return;
        }
        rules.setOrCreateGameRule(a.old, a.inverted ? invert(value) : value);
    }

    public static void addGameRule(GameRules rules, String name, String value, GameRules.ValueType type) {
        Alias a = alias(name);
        String stored = storedName(name);
        if (!rules.hasRule(stored)) {
            if (a.old == null) {
                rules.addGameRule(DO_FIRE_TICK, "true", GameRules.ValueType.BOOLEAN_VALUE);
                setFireSpreadRadius(rules, value);
            } else {
                rules.addGameRule(a.old, a.inverted ? invert(value) : value, type);
            }
        }
        if (!ADDED.containsKey(name)) {
            ADDED.put(name, caller());
        }
    }

    private static String caller() {
        for (StackTraceElement e : new Throwable().getStackTrace()) {
            String c = e.getClassName();
            if (!c.equals(GameRuleNames.class.getName()) && !c.equals("net.minecraft.world.GameRules")) {
                return c;
            }
        }
        return "unknown";
    }

    public static Map<String, String> addedUnderCurrentNames() {
        return Collections.unmodifiableMap(ADDED);
    }

    public static void logCheck(GameRules rules) {
        if (checked) {
            return;
        }
        checked = true;
        List<String> under = new ArrayList<String>();
        for (Map.Entry<String, String> e : new java.util.TreeMap<String, String>(ADDED).entrySet()) {
            under.add(e.getKey() + " (" + e.getValue() + ") = " + storedName(e.getKey()));
        }
        List<String> own = new ArrayList<String>();
        for (String id : rules.getRules()) {
            if (!CURRENT_OF.containsKey(id) && !"pvp".equals(id) && !PAIRED.containsKey(id)) {
                own.add(id);
            }
        }
        Collections.sort(own);
        RetroFutureCore.LOGGER.info("Backport check: game rule names: 1.21.11's {}; added by other mods under a current name, one rule with the old name: {};"
                        + " paired: {}; keeping their own name (current Java has no rule for them): {}. Nothing to do.",
                showCurrent() ? "shown" : "taken but not shown (look before 1.21.11, or Game Rule Names off)",
                under.isEmpty() ? "none" : under, PAIRED.isEmpty() ? "none" : PAIRED, own.isEmpty() ? "none" : own);
    }

    private static String invert(String value) {
        if ("true".equals(value)) {
            return "false";
        }
        if ("false".equals(value)) {
            return "true";
        }
        return value;
    }

    // ------------------------------------------------------------------------------------------
    // fire_spread_radius_around_player
    // ------------------------------------------------------------------------------------------

    public static int fireSpreadRadius(GameRules rules) {
        if (!rules.getBoolean(DO_FIRE_TICK)) {
            return 0;
        }
        if (!rules.hasRule(FIRE_AWAY) || rules.getBoolean(FIRE_AWAY)) {
            return -1;
        }
        if (rules.hasRule(FIRE_RADIUS_KEY)) {
            int r = rules.getInt(FIRE_RADIUS_KEY);
            if (r > 0) {
                return r;
            }
        }
        return FIRE_DEFAULT;
    }

    static void setFireSpreadRadius(GameRules rules, String value) {
        int r;
        try {
            r = Integer.parseInt(value);
        } catch (NumberFormatException e) {
            return;
        }
        if (r < -1) {
            return;
        }
        if (r == 0) {
            rules.setOrCreateGameRule(DO_FIRE_TICK, "false");
            return;
        }
        rules.setOrCreateGameRule(DO_FIRE_TICK, "true");
        if (rules.hasRule(FIRE_AWAY)) {
            rules.setOrCreateGameRule(FIRE_AWAY, String.valueOf(r < 0));
        }
        if (r > 0 && (r != FIRE_DEFAULT || rules.hasRule(FIRE_RADIUS_KEY))) {
            if (rules.hasRule(FIRE_RADIUS_KEY)) {
                rules.setOrCreateGameRule(FIRE_RADIUS_KEY, String.valueOf(r));
            } else {
                rules.addGameRule(FIRE_RADIUS_KEY, String.valueOf(r), GameRules.ValueType.NUMERICAL_VALUE);
            }
        }
    }
}
