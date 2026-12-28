package com.canoestudio.retrofuturecore.compat.crafttweaker;

import com.canoestudio.retrofuturecore.loot.LootTableTweaks;
import com.canoestudio.retrofuturecore.tweak.RecipeTweaks;

import com.google.gson.JsonObject;

import crafttweaker.annotations.ZenRegister;
import stanhebben.zenscript.annotations.ZenClass;
import stanhebben.zenscript.annotations.ZenGetter;
import stanhebben.zenscript.annotations.ZenMethod;

/**
 * {@code mods.retrofuture.LootTable}: one loot table a script changes (LootTweaker's {@code LootTable}), modern or
 * 1.12.2. Returned by {@code mods.retrofuture.LootTables.getTable(id)} and {@code newTable(id)}.
 */
@ZenRegister
@ZenClass("mods.retrofuture.LootTable")
public final class CtLootTable {

    private static final String SYSTEM = RecipeTweaks.LOOT_TABLES;

    /** Normalized id, or null for a table the script named badly. */
    private final String id;

    CtLootTable(String id) {
        this.id = id == null ? null : LootTableTweaks.normalize(id);
    }

    @ZenGetter("id")
    public String getId() {
        return this.id;
    }

    /** The pool of that name ({@code "main"} for the first pool), ready to change. */
    @ZenMethod
    public CtLootPool getPool(String poolName) {
        if (this.id == null || !CtLootTables.valid(poolName)) {
            Ct.error(SYSTEM, "getPool needs a pool name.");
            return new CtLootPool(null, null);
        }
        return new CtLootPool(this.id, poolName);
    }

    /** Adds a pool with rolls and bonus rolls from min to max, and returns it. */
    @ZenMethod
    public CtLootPool addPool(String poolName, float minRolls, float maxRolls, float minBonusRolls, float maxBonusRolls) {
        if (this.id == null || !CtLootTables.valid(poolName) || minRolls < 0.0F || maxRolls < minRolls
                || minBonusRolls < 0.0F || maxBonusRolls < minBonusRolls) {
            Ct.error(SYSTEM, "addPool needs a pool name, rolls from min to max (0 or more), and bonus rolls from min to max.");
            return new CtLootPool(null, null);
        }
        final String name = poolName;
        final float minR = minRolls;
        final float maxR = maxRolls;
        final float minB = minBonusRolls;
        final float maxB = maxBonusRolls;
        CtLootTables.edit(this.id, "add pool " + name, table -> {
            if (!table.exists()) {
                return;
            }
            for (String existing : table.poolNames()) {
                if (existing.equalsIgnoreCase(name)) {
                    Ct.error(SYSTEM, "Cannot add pool '" + name + "' to table '" + table.id + "': pool names must be unique within their table.");
                    return;
                }
            }
            JsonObject pool = table.addPool(name);
            LootTableTweaks.setRolls(pool, minR, maxR);
            LootTableTweaks.setBonusRolls(pool, minB, maxB);
        }, table -> {
            if (!table.exists()) {
                return;
            }
            for (String existing : table.poolNames()) {
                if (existing.equalsIgnoreCase(name)) {
                    Ct.error(SYSTEM, "Cannot add pool '" + name + "' to table '" + table.id + "': pool names must be unique within their table.");
                    return;
                }
            }
            table.addPool(name, minR, maxR, minB, maxB);
        });
        return new CtLootPool(this.id, name);
    }

    /** Removes the pool of that name. */
    @ZenMethod
    public void removePool(String poolName) {
        if (this.id == null || !CtLootTables.valid(poolName)) {
            Ct.error(SYSTEM, "removePool needs a pool name.");
            return;
        }
        final String name = poolName;
        CtLootTables.edit(this.id, "remove pool " + name, table -> {
            if (!table.exists()) {
                return;
            }
            if (!table.removePool(name)) {
                Ct.error(SYSTEM, "No loot pool named '" + name + "' exists in table " + table.id + ".");
            }
        }, table -> {
            if (!table.removePool(name)) {
                Ct.error(SYSTEM, "No loot pool named '" + name + "' exists in table " + table.id + ".");
            }
        });
    }

    /** Empties the table: every pool is removed. */
    @ZenMethod
    public void clear() {
        if (this.id == null) {
            return;
        }
        CtLootTables.edit(this.id, "clear all pools", table -> {
            if (!table.exists()) {
                return;
            }
            table.clearPools();
        }, table -> table.clearPools());
    }

    /** Logs the table's JSON (or, for a loaded 1.12.2 table, its pools and entries) to {@code crafttweaker.log}. */
    @ZenMethod
    public void dump() {
        if (this.id != null) {
            CtLootTables.dump(this.id);
        }
    }
}
