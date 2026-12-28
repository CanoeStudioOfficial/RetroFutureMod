package com.canoestudio.retrofuturecore.compat.crafttweaker;

import com.canoestudio.retrofuturecore.tweak.RecipeTweaks;

import crafttweaker.annotations.ZenRegister;
import crafttweaker.api.data.DataMap;
import crafttweaker.api.data.IData;
import stanhebben.zenscript.annotations.ZenClass;
import stanhebben.zenscript.annotations.ZenMethod;

/**
 * {@code mods.retrofuture.LootConditions}: factories for today's loot conditions, as maps a script passes to
 * {@code mods.retrofuture.LootPool.addItemEntry}, {@code addConditions} and the like (LootTweaker's {@code Conditions}).
 * Any other condition can be written as a map literal, or as JSON with {@link #json(String)}.
 */
@ZenRegister
@ZenClass("mods.retrofuture.LootConditions")
public final class CtLootConditions {

    private static final String SYSTEM = RecipeTweaks.LOOT_TABLES;

    private CtLootConditions() {
    }

    /** Passes with that chance, 0 to 1. */
    @ZenMethod
    public static IData randomChance(float chance) {
        return CtJson.map("condition", "minecraft:random_chance", "chance", chance);
    }

    /** Passes with {@code chance} plus {@code multiplier} per level of Looting. */
    @ZenMethod
    public static IData randomChanceWithLooting(float chance, float multiplier) {
        return CtJson.map("condition", "minecraft:random_chance_with_looting", "chance", chance,
                "looting_multiplier", multiplier);
    }

    /** Passes when a player killed the mob. */
    @ZenMethod
    public static IData killedByPlayer() {
        return CtJson.map("condition", "minecraft:killed_by_player");
    }

    /** Passes when no player killed the mob. */
    @ZenMethod
    public static IData killedByNonPlayer() {
        return CtJson.map("condition", "minecraft:killed_by_player", "inverse", true);
    }

    /** Passes when the block or container was not blown up. */
    @ZenMethod
    public static IData survivesExplosion() {
        return CtJson.map("condition", "minecraft:survives_explosion");
    }

    /** Passes when the condition does not. */
    @ZenMethod
    public static IData inverted(IData condition) {
        if (condition == null) {
            Ct.error(SYSTEM, "LootConditions.inverted needs a condition.");
            return DataMap.EMPTY;
        }
        return CtJson.map("condition", "minecraft:inverted", "term", condition);
    }

    /** Passes when any of the conditions does. */
    @ZenMethod
    public static IData anyOf(IData[] conditions) {
        if (conditions == null || conditions.length == 0) {
            Ct.error(SYSTEM, "LootConditions.anyOf needs at least one condition.");
            return DataMap.EMPTY;
        }
        return CtJson.map("condition", "minecraft:any_of", "terms", conditions);
    }

    /** Passes when all of the conditions do. */
    @ZenMethod
    public static IData allOf(IData[] conditions) {
        if (conditions == null || conditions.length == 0) {
            Ct.error(SYSTEM, "LootConditions.allOf needs at least one condition.");
            return DataMap.EMPTY;
        }
        return CtJson.map("condition", "minecraft:all_of", "terms", conditions);
    }

    /** Reads a condition (or a list of them) written as JSON. */
    @ZenMethod
    public static IData json(String json) {
        if (json == null) {
            Ct.error(SYSTEM, "LootConditions.json needs JSON text.");
            return DataMap.EMPTY;
        }
        com.google.gson.JsonElement el = CtJson.parse(json);
        if (el == null) {
            Ct.error(SYSTEM, "LootConditions.json could not read: " + json);
            return DataMap.EMPTY;
        }
        return CtJson.toData(el);
    }
}
