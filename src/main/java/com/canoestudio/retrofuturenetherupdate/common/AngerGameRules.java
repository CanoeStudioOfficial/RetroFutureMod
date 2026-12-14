package com.canoestudio.retrofuturenetherupdate.common;

import com.canoestudio.retrofuturenetherupdate.ModConfig;

import net.minecraft.world.GameRules;
import net.minecraft.world.World;
import net.minecraftforge.event.world.WorldEvent;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;

public final class AngerGameRules {

    public static final String FORGIVE_DEAD_PLAYERS = "forgiveDeadPlayers";
    public static final String UNIVERSAL_ANGER = "universalAnger";

    @SubscribeEvent
    public void load(WorldEvent.Load event) {
        World world = event.getWorld();
        if (world.isRemote || !active()) {
            return;
        }
        GameRules rules = world.getGameRules();
        add(rules, FORGIVE_DEAD_PLAYERS, "true");
        add(rules, UNIVERSAL_ANGER, "false");
    }

    private static void add(GameRules rules, String rule, String fallback) {
        if (!rules.hasRule(rule)) {
            rules.addGameRule(rule, fallback, GameRules.ValueType.BOOLEAN_VALUE);
        } else if (!rules.areSameType(rule, GameRules.ValueType.BOOLEAN_VALUE)) {
            String saved = rules.getString(rule);
            rules.addGameRule(rule, "true".equals(saved) || "false".equals(saved) ? saved : fallback, GameRules.ValueType.BOOLEAN_VALUE);
        }
    }

    private static boolean active() {
        return ModConfig.mobs.enabled && ModConfig.mobs.angerGameRules;
    }

    public static boolean forgiveDeadPlayers(World world) {
        if (!active() || !world.getGameRules().hasRule(FORGIVE_DEAD_PLAYERS)) {
            return true;
        }
        return world.getGameRules().getBoolean(FORGIVE_DEAD_PLAYERS);
    }

    public static boolean universalAnger(World world) {
        return active() && world.getGameRules().hasRule(UNIVERSAL_ANGER) && world.getGameRules().getBoolean(UNIVERSAL_ANGER);
    }
}
