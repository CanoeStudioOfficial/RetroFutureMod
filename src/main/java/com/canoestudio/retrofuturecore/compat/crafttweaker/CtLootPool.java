package com.canoestudio.retrofuturecore.compat.crafttweaker;

import com.canoestudio.retrofuturecore.datapack.component.Components;
import com.canoestudio.retrofuturecore.datapack.component.Nbt;
import com.canoestudio.retrofuturecore.loot.LegacyLootTweaks;
import com.canoestudio.retrofuturecore.loot.LootTableTweaks;
import com.canoestudio.retrofuturecore.tweak.RecipeTweaks;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;

import crafttweaker.annotations.ZenRegister;
import crafttweaker.api.data.IData;
import crafttweaker.api.item.IItemStack;
import net.minecraft.item.ItemStack;
import stanhebben.zenscript.annotations.Optional;
import stanhebben.zenscript.annotations.ZenClass;
import stanhebben.zenscript.annotations.ZenMethod;

import javax.annotation.Nullable;

/**
 * {@code mods.retrofuture.LootPool}: one pool of a loot table (LootTweaker's {@code LootPool}), modern or 1.12.2.
 * Entries are added in today's JSON shape ({@code item}, {@code loot_table}, {@code empty}), with their weights,
 * qualities, functions and conditions; the pool's conditions and rolls can be changed too. On a 1.12.2 table the
 * same calls become 1.12.2 entries, conditions and functions.
 *
 * <p>An item entry's id is today's id for the stack ({@code Components.modernId}), and its stack size, damage and
 * NBT become {@code set_count}, {@code set_damage} and {@code set_nbt} functions when the given functions do not
 * already set them.
 */
@ZenRegister
@ZenClass("mods.retrofuture.LootPool")
public final class CtLootPool {

    private static final String SYSTEM = RecipeTweaks.LOOT_TABLES;

    @Nullable
    private final String table;
    @Nullable
    private final String pool;

    CtLootPool(@Nullable String table, @Nullable String pool) {
        this.table = table;
        this.pool = pool;
    }

    // ---- entries

    /** Adds an item entry of {@code weight} (and quality 0). */
    @ZenMethod
    public void addItemEntry(IItemStack stack, int weight, @Optional String name) {
        addItemEntry(stack, weight, 0, name);
    }

    /** Adds an item entry of {@code weight} and {@code quality}. */
    @ZenMethod
    public void addItemEntry(IItemStack stack, int weight, int quality, @Optional String name) {
        addItemEntryInternal(stack, weight, quality, null, null, name);
    }

    /** Adds an item entry with today's loot functions and conditions, each a JSON-like map. */
    @ZenMethod
    public void addItemEntry(IItemStack stack, int weight, int quality, IData[] functions, IData[] conditions, @Optional String name) {
        addItemEntryInternal(stack, weight, quality, functions, conditions, name);
    }

    private void addItemEntryInternal(@Nullable IItemStack stack, int weight, int quality, @Nullable IData[] functions,
                                      @Nullable IData[] conditions, @Nullable String name) {
        if (this.table == null || this.pool == null) {
            return;
        }
        if (stack == null || weight < 0 || quality < 0) {
            Ct.error(SYSTEM, "addItemEntry needs an item, a weight of 0 or more and a quality of 0 or more.");
            return;
        }
        ItemStack item = Ct.stack(stack);
        if (item.isEmpty() || item.getItem() == net.minecraft.init.Items.AIR) {
            Ct.error(SYSTEM, "addItemEntry: the item is empty.");
            return;
        }
        final String entryName = CtLootTables.valid(name) ? name : null;
        final JsonObject entry = itemEntry(item, weight, quality, functions, conditions, entryName);
        final JsonArray fns = entry.has("functions") ? entry.getAsJsonArray("functions") : new JsonArray();
        final JsonArray conds = entry.has("conditions") ? entry.getAsJsonArray("conditions") : new JsonArray();
        final ItemStack legacyItem = item.copy();
        addEntry(entry, entryName, "item entry " + entry.get("name").getAsString(),
                pool -> pool.addItemEntry(legacyItem, weight, quality, fns, conds, entryName));
    }

    /** Adds an entry that rolls another table. */
    @ZenMethod
    public void addLootTableEntry(String tableName, int weight, @Optional String name) {
        addLootTableEntry(tableName, weight, 0, name);
    }

    /** Adds an entry that rolls another table. */
    @ZenMethod
    public void addLootTableEntry(String tableName, int weight, int quality, @Optional String name) {
        addLootTableEntryInternal(tableName, weight, quality, null, name);
    }

    /** Adds an entry that rolls another table, under conditions. */
    @ZenMethod
    public void addLootTableEntry(String tableName, int weight, int quality, IData[] conditions, @Optional String name) {
        addLootTableEntryInternal(tableName, weight, quality, conditions, name);
    }

    private void addLootTableEntryInternal(@Nullable String tableName, int weight, int quality,
                                           @Nullable IData[] conditions, @Nullable String name) {
        if (this.table == null || this.pool == null) {
            return;
        }
        if (!CtLootTables.valid(tableName) || weight < 0 || quality < 0) {
            Ct.error(SYSTEM, "addLootTableEntry needs a table id, a weight of 0 or more and a quality of 0 or more.");
            return;
        }
        final String entryName = CtLootTables.valid(name) ? name : null;
        final String target = LootTableTweaks.normalize(tableName);
        JsonObject entry = new JsonObject();
        entry.addProperty("type", "loot_table");
        entry.addProperty("value", target);
        entry.addProperty("weight", weight);
        if (quality != 0) {
            entry.addProperty("quality", quality);
        }
        if (entryName != null) {
            entry.addProperty("entry_name", entryName);
        }
        JsonArray conds = CtJson.array(conditions);
        if (conds.size() > 0) {
            entry.add("conditions", conds);
        }
        addEntry(entry, entryName, "loot table entry " + target,
                pool -> pool.addLootTableEntry(target, weight, quality, conds, entryName));
    }

    /** Adds an entry that gives nothing (a weight to fill a pool). */
    @ZenMethod
    public void addEmptyEntry(int weight, @Optional String name) {
        addEmptyEntry(weight, 0, name);
    }

    /** Adds an entry that gives nothing (a weight to fill a pool). */
    @ZenMethod
    public void addEmptyEntry(int weight, int quality, @Optional String name) {
        addEmptyEntryInternal(weight, quality, null, name);
    }

    /** Adds an entry that gives nothing, under conditions. */
    @ZenMethod
    public void addEmptyEntry(int weight, int quality, IData[] conditions, @Optional String name) {
        addEmptyEntryInternal(weight, quality, conditions, name);
    }

    private void addEmptyEntryInternal(int weight, int quality, @Nullable IData[] conditions, @Nullable String name) {
        if (this.table == null || this.pool == null) {
            return;
        }
        if (weight < 0 || quality < 0) {
            Ct.error(SYSTEM, "addEmptyEntry needs a weight of 0 or more and a quality of 0 or more.");
            return;
        }
        final String entryName = CtLootTables.valid(name) ? name : null;
        JsonObject entry = new JsonObject();
        entry.addProperty("type", "empty");
        entry.addProperty("weight", weight);
        if (quality != 0) {
            entry.addProperty("quality", quality);
        }
        if (entryName != null) {
            entry.addProperty("entry_name", entryName);
        }
        JsonArray conds = CtJson.array(conditions);
        if (conds.size() > 0) {
            entry.add("conditions", conds);
        }
        addEntry(entry, entryName, "empty entry",
                pool -> pool.addEmptyEntry(weight, quality, conds, entryName));
    }

    /** What adding an entry does on a 1.12.2 pool. */
    private interface LegacyAdd {
        boolean add(LegacyLootTweaks.Pool pool);
    }

    private void addEntry(final JsonObject entry, @Nullable final String entryName, final String what, final LegacyAdd legacyAdd) {
        final String poolName = this.pool;
        CtLootTables.edit(this.table, "add " + what + " to pool " + poolName, table -> {
            if (!table.exists()) {
                return;
            }
            JsonObject pool = table.pool(poolName);
            if (pool == null) {
                Ct.error(SYSTEM, "No loot pool named '" + poolName + "' exists in table " + table.id + ".");
                return;
            }
            if (entryName != null && LootTableTweaks.hasEntryName(pool, entryName)) {
                Ct.error(SYSTEM, "Cannot add entry '" + entryName + "' to pool '" + poolName + "': entry names must be unique within their pool.");
                return;
            }
            LootTableTweaks.addEntry(pool, entry);
        }, table -> {
            LegacyLootTweaks.Pool pool = table.pool(poolName);
            if (pool == null) {
                Ct.error(SYSTEM, "No loot pool named '" + poolName + "' exists in table " + table.id + ".");
                return;
            }
            if (entryName != null && pool.hasEntryName(entryName)) {
                Ct.error(SYSTEM, "Cannot add entry '" + entryName + "' to pool '" + poolName + "': entry names must be unique within their pool.");
                return;
            }
            if (!legacyAdd.add(pool)) {
                Ct.error(SYSTEM, "The 1.12.2 table " + table.id + " could not take the entry (its pools are out of reach).");
            }
        });
    }

    private static JsonObject itemEntry(ItemStack stack, int weight, int quality, @Nullable IData[] functions,
                                        @Nullable IData[] conditions, @Nullable String entryName) {
        JsonObject entry = new JsonObject();
        entry.addProperty("type", "item");
        entry.addProperty("name", Components.modernId(stack));
        entry.addProperty("weight", weight);
        if (quality != 0) {
            entry.addProperty("quality", quality);
        }
        if (entryName != null) {
            entry.addProperty("entry_name", entryName);
        }
        JsonArray fns = CtJson.array(functions);
        if (stack.getCount() > 1 && !hasFunction(fns, "set_count")) {
            JsonObject fn = new JsonObject();
            fn.addProperty("function", "minecraft:set_count");
            fn.addProperty("count", stack.getCount());
            fns.add(fn);
        }
        if (stack.isItemStackDamageable() && stack.getItemDamage() > 0 && !hasFunction(fns, "set_damage")) {
            JsonObject fn = new JsonObject();
            fn.addProperty("function", "minecraft:set_damage");
            fn.addProperty("damage", 1.0F - (float) stack.getItemDamage() / (float) stack.getMaxDamage());
            fns.add(fn);
        }
        if (stack.getTagCompound() != null && !stack.getTagCompound().isEmpty() && !hasFunction(fns, "set_nbt")) {
            JsonObject fn = new JsonObject();
            fn.addProperty("function", "minecraft:set_nbt");
            fn.add("tag", Nbt.toJson(stack.getTagCompound()));
            fns.add(fn);
        }
        if (fns.size() > 0) {
            entry.add("functions", fns);
        }
        JsonArray conds = CtJson.array(conditions);
        if (conds.size() > 0) {
            entry.add("conditions", conds);
        }
        return entry;
    }

    private static boolean hasFunction(JsonArray functions, String name) {
        String full = "minecraft:" + name;
        for (int i = 0; i < functions.size(); i++) {
            if (functions.get(i).isJsonObject()) {
                JsonObject fn = functions.get(i).getAsJsonObject();
                for (String key : new String[] {"function", "type"}) {
                    if (fn.has(key) && fn.get(key).isJsonPrimitive() && LootTableTweaks.normalize(fn.get(key).getAsString()).equals(full)) {
                        return true;
                    }
                }
            }
        }
        return false;
    }

    // ---- the pool itself

    /** Removes an entry by its entry name, item/tag id or loot table id. */
    @ZenMethod
    public void removeEntry(String entryName) {
        if (this.table == null || this.pool == null || !CtLootTables.valid(entryName)) {
            Ct.error(SYSTEM, "removeEntry needs an entry name.");
            return;
        }
        final String poolName = this.pool;
        final String entry = entryName;
        final String normalized = LootTableTweaks.normalize(entryName);
        CtLootTables.edit(this.table, "remove entry " + entry + " from pool " + poolName, table -> {
            if (!table.exists()) {
                return;
            }
            JsonObject pool = table.pool(poolName);
            if (pool == null) {
                Ct.error(SYSTEM, "No loot pool named '" + poolName + "' exists in table " + table.id + ".");
                return;
            }
            int n = LootTableTweaks.removeEntries(pool, name -> LootTableTweaks.normalize(name).equals(normalized));
            if (n == 0) {
                Ct.error(SYSTEM, "No entry named '" + entry + "' exists in pool '" + poolName + "' of table " + table.id + ".");
            }
        }, table -> {
            LegacyLootTweaks.Pool pool = table.pool(poolName);
            if (pool == null) {
                Ct.error(SYSTEM, "No loot pool named '" + poolName + "' exists in table " + table.id + ".");
                return;
            }
            int n = pool.removeEntries(LegacyLootTweaks.nameMatcher(entry));
            if (n == 0) {
                Ct.error(SYSTEM, "No entry named '" + entry + "' exists in pool '" + poolName + "' of table " + table.id + ".");
            }
        });
    }

    /** Removes every entry of the pool. */
    @ZenMethod
    public void clearEntries() {
        if (this.table == null || this.pool == null) {
            return;
        }
        final String poolName = this.pool;
        CtLootTables.edit(this.table, "clear entries of pool " + poolName, table -> {
            if (!table.exists()) {
                return;
            }
            JsonObject pool = table.pool(poolName);
            if (pool == null) {
                Ct.error(SYSTEM, "No loot pool named '" + poolName + "' exists in table " + table.id + ".");
                return;
            }
            LootTableTweaks.clearEntries(pool);
        }, table -> {
            LegacyLootTweaks.Pool pool = table.pool(poolName);
            if (pool == null) {
                Ct.error(SYSTEM, "No loot pool named '" + poolName + "' exists in table " + table.id + ".");
                return;
            }
            pool.clearEntries();
        });
    }

    /** Adds conditions the pool must also pass (today's conditions, each a JSON-like map). */
    @ZenMethod
    public void addConditions(IData[] conditions) {
        if (this.table == null || this.pool == null) {
            return;
        }
        final JsonArray conds = CtJson.array(conditions);
        if (conds.size() == 0) {
            Ct.error(SYSTEM, "addConditions needs at least one condition.");
            return;
        }
        final String poolName = this.pool;
        CtLootTables.edit(this.table, "add " + conds.size() + " condition(s) to pool " + poolName, table -> {
            if (!table.exists()) {
                return;
            }
            JsonObject pool = table.pool(poolName);
            if (pool == null) {
                Ct.error(SYSTEM, "No loot pool named '" + poolName + "' exists in table " + table.id + ".");
                return;
            }
            LootTableTweaks.addConditions(pool, conds);
        }, table -> {
            LegacyLootTweaks.Pool pool = table.pool(poolName);
            if (pool == null) {
                Ct.error(SYSTEM, "No loot pool named '" + poolName + "' exists in table " + table.id + ".");
                return;
            }
            if (!pool.addConditions(conds)) {
                Ct.error(SYSTEM, "The 1.12.2 table " + table.id + " could not take conditions (its pools are out of reach).");
            }
        });
    }

    /** Removes every condition of the pool. */
    @ZenMethod
    public void clearConditions() {
        if (this.table == null || this.pool == null) {
            return;
        }
        final String poolName = this.pool;
        CtLootTables.edit(this.table, "clear conditions of pool " + poolName, table -> {
            if (!table.exists()) {
                return;
            }
            JsonObject pool = table.pool(poolName);
            if (pool == null) {
                Ct.error(SYSTEM, "No loot pool named '" + poolName + "' exists in table " + table.id + ".");
                return;
            }
            LootTableTweaks.clearConditions(pool);
        }, table -> {
            LegacyLootTweaks.Pool pool = table.pool(poolName);
            if (pool == null) {
                Ct.error(SYSTEM, "No loot pool named '" + poolName + "' exists in table " + table.id + ".");
                return;
            }
            if (!pool.clearConditions()) {
                Ct.error(SYSTEM, "The 1.12.2 table " + table.id + " could not clear its conditions (its pools are out of reach).");
            }
        });
    }

    /** Sets the pool's rolls to a range from {@code minRolls} to {@code maxRolls}. */
    @ZenMethod
    public void setRolls(float minRolls, float maxRolls) {
        if (this.table == null || this.pool == null || minRolls < 0.0F || maxRolls < minRolls) {
            Ct.error(SYSTEM, "setRolls needs a minimum of 0 or more and a maximum of at least the minimum.");
            return;
        }
        final String poolName = this.pool;
        final float min = minRolls;
        final float max = maxRolls;
        CtLootTables.edit(this.table, "set rolls of pool " + poolName + " to " + min + ".." + max, table -> {
            if (!table.exists()) {
                return;
            }
            JsonObject pool = table.pool(poolName);
            if (pool == null) {
                Ct.error(SYSTEM, "No loot pool named '" + poolName + "' exists in table " + table.id + ".");
                return;
            }
            LootTableTweaks.setRolls(pool, min, max);
        }, table -> {
            LegacyLootTweaks.Pool pool = table.pool(poolName);
            if (pool == null) {
                Ct.error(SYSTEM, "No loot pool named '" + poolName + "' exists in table " + table.id + ".");
                return;
            }
            if (!pool.setRolls(min, max)) {
                Ct.error(SYSTEM, "The 1.12.2 table " + table.id + " could not take new rolls (its pools are frozen or out of reach).");
            }
        });
    }

    /** Sets the pool's bonus rolls (per point of luck) to a range from {@code minBonusRolls} to {@code maxBonusRolls}. */
    @ZenMethod
    public void setBonusRolls(float minBonusRolls, float maxBonusRolls) {
        if (this.table == null || this.pool == null || minBonusRolls < 0.0F || maxBonusRolls < minBonusRolls) {
            Ct.error(SYSTEM, "setBonusRolls needs a minimum of 0 or more and a maximum of at least the minimum.");
            return;
        }
        final String poolName = this.pool;
        final float min = minBonusRolls;
        final float max = maxBonusRolls;
        CtLootTables.edit(this.table, "set bonus rolls of pool " + poolName + " to " + min + ".." + max, table -> {
            if (!table.exists()) {
                return;
            }
            JsonObject pool = table.pool(poolName);
            if (pool == null) {
                Ct.error(SYSTEM, "No loot pool named '" + poolName + "' exists in table " + table.id + ".");
                return;
            }
            LootTableTweaks.setBonusRolls(pool, min, max);
        }, table -> {
            LegacyLootTweaks.Pool pool = table.pool(poolName);
            if (pool == null) {
                Ct.error(SYSTEM, "No loot pool named '" + poolName + "' exists in table " + table.id + ".");
                return;
            }
            if (!pool.setBonusRolls(min, max)) {
                Ct.error(SYSTEM, "The 1.12.2 table " + table.id + " could not take new bonus rolls (its pools are frozen or out of reach).");
            }
        });
    }
}
