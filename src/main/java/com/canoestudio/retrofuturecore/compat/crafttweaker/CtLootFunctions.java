package com.canoestudio.retrofuturecore.compat.crafttweaker;

import com.canoestudio.retrofuturecore.tweak.RecipeTweaks;

import crafttweaker.annotations.ZenRegister;
import crafttweaker.api.data.DataMap;
import crafttweaker.api.data.IData;
import stanhebben.zenscript.annotations.Optional;
import stanhebben.zenscript.annotations.ZenClass;
import stanhebben.zenscript.annotations.ZenMethod;

/**
 * {@code mods.retrofuture.LootFunctions}: factories for today's loot functions, as maps a script passes to
 * {@code mods.retrofuture.LootPool.addItemEntry} (LootTweaker's {@code Functions}). Any other function (such as
 * {@code explosion_decay}, {@code apply_bonus} or {@code set_components}) can be written as a map literal, or as
 * JSON with {@link #json(String)}.
 */
@ZenRegister
@ZenClass("mods.retrofuture.LootFunctions")
public final class CtLootFunctions {

    private static final String SYSTEM = RecipeTweaks.LOOT_TABLES;

    private CtLootFunctions() {
    }

    /** Sets the count to a fixed number. */
    @ZenMethod
    public static IData setCount(int count) {
        return CtJson.map("function", "minecraft:set_count", "count", count);
    }

    /** Sets the count to a number from {@code min} to {@code max}. */
    @ZenMethod
    public static IData setCount(float min, float max) {
        return CtJson.map("function", "minecraft:set_count", "count", CtJson.range(min, max));
    }

    /** Sets the damage of a damageable item: 1 is undamaged, 0 is fully damaged. */
    @ZenMethod
    public static IData setDamage(float damage) {
        return CtJson.map("function", "minecraft:set_damage", "damage", damage);
    }

    /** Sets the damage of a damageable item to a number from {@code min} to {@code max}. */
    @ZenMethod
    public static IData setDamage(float min, float max) {
        return CtJson.map("function", "minecraft:set_damage", "damage", CtJson.range(min, max));
    }

    /** Sets the item's custom name. */
    @ZenMethod
    public static IData setName(String name) {
        return CtJson.map("function", "minecraft:set_name", "name", name == null ? "" : name);
    }

    /** Sets the item's NBT (a JSON-like map, as 1.13-1.20.4 wrote it). */
    @ZenMethod
    public static IData setNBT(IData tag) {
        return CtJson.map("function", "minecraft:set_nbt", "tag", tag == null ? DataMap.EMPTY : tag);
    }

    /** Enchants with a random enchantment from the list (any applicable one when none is given). */
    @ZenMethod
    public static IData enchantRandomly(@Optional String[] enchantments) {
        if (enchantments == null || enchantments.length == 0) {
            return CtJson.map("function", "minecraft:enchant_randomly");
        }
        return CtJson.map("function", "minecraft:enchant_randomly", "enchantments", enchantments);
    }

    /** Enchants as an enchanting table does, with a level from {@code min} to {@code max}, treasure allowed when {@code treasure}. */
    @ZenMethod
    public static IData enchantWithLevels(float min, float max, boolean treasure) {
        return CtJson.map("function", "minecraft:enchant_with_levels", "levels", CtJson.range(min, max),
                "treasure", treasure);
    }

    /** Enchants as an enchanting table does, without treasure enchantments. */
    @ZenMethod
    public static IData enchantWithLevels(float min, float max) {
        return enchantWithLevels(min, max, false);
    }

    /** Adds a number from {@code min} to {@code max} per level of Looting, up to {@code limit} (0 for none). */
    @ZenMethod
    public static IData lootingEnchantBonus(float min, float max, @Optional(valueLong = 0) int limit) {
        IData fn = CtJson.map("function", "minecraft:enchanted_count_increase", "count", CtJson.range(min, max));
        if (limit > 0) {
            fn = fn.add(CtJson.map("limit", limit));
        }
        return fn;
    }

    /** Smelts the item as a furnace would. */
    @ZenMethod
    public static IData smelt() {
        return CtJson.map("function", "minecraft:furnace_smelt");
    }

    /** Sets the item's potion type (e.g. {@code "minecraft:healing"}). */
    @ZenMethod
    public static IData setPotion(String id) {
        return CtJson.map("function", "minecraft:set_potion", "id", id == null ? "minecraft:empty" : id);
    }

    /** Reads a function (or a list of them) written as JSON. */
    @ZenMethod
    public static IData json(String json) {
        if (json == null) {
            Ct.error(SYSTEM, "LootFunctions.json needs JSON text.");
            return DataMap.EMPTY;
        }
        com.google.gson.JsonElement el = CtJson.parse(json);
        if (el == null) {
            Ct.error(SYSTEM, "LootFunctions.json could not read: " + json);
            return DataMap.EMPTY;
        }
        return CtJson.toData(el);
    }
}
