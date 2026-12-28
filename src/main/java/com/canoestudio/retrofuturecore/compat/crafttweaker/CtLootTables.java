package com.canoestudio.retrofuturecore.compat.crafttweaker;

import com.canoestudio.retrofuturecore.loot.LegacyLootTweaks;
import com.canoestudio.retrofuturecore.loot.LootTableTweaks;
import com.canoestudio.retrofuturecore.loot.ModernLoot;
import com.canoestudio.retrofuturecore.tweak.RecipeTweaks;

import com.google.gson.JsonObject;

import crafttweaker.CraftTweakerAPI;
import crafttweaker.annotations.ZenRegister;
import crafttweaker.api.item.IIngredient;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.util.ResourceLocation;
import stanhebben.zenscript.annotations.ZenClass;
import stanhebben.zenscript.annotations.ZenMethod;

import javax.annotation.Nullable;
import java.util.HashSet;
import java.util.Set;
import java.util.function.Consumer;
import java.util.function.Predicate;

/**
 * {@code mods.retrofuture.LootTables}: the merged LootTweaker and LootTableTweaker handlers, under one name for both
 * kinds of loot table RetroFuture rolls:
 *
 * <ul>
 * <li>Modern JSON tables ({@code data/<ns>/loot_table/<path>.json} in the data packs, and tables mods register with
 * {@link ModernLoot#registerTableSource}) are edited as JSON directly, so every field the pack wrote
 * ({@code survives_explosion}, {@code explosion_decay}, {@code match_block}, {@code alternatives}, ...) stays.</li>
 * <li>1.12.2's own {@code LootTable}s (any id without a modern table) are edited at {@code LootTableLoadEvent}, with
 * the same pools, entries, conditions and rolls ({@link LegacyLootTweaks}).</li>
 * </ul>
 *
 * Every call applies to whichever of the two an id turns out to be; a script writes the same calls for both.
 * {@link #getTable} and {@link #newTable} return a {@code mods.retrofuture.LootTable} whose pools can take entries,
 * conditions and rolls; the static removals below are LootTableTweaker's.
 *
 * <p>A pool is named by its {@code "name"} field when it has one, else as 1.12.2 names it: the first pool is
 * {@code "main"}, then {@code "pool1"}, {@code "pool2"}...
 */
@ZenRegister
@ZenClass("mods.retrofuture.LootTables")
public final class CtLootTables {

    private static final String SYSTEM = RecipeTweaks.LOOT_TABLES;

    private CtLootTables() {
    }

    /** The table of that id (e.g. {@code "minecraft:chests/simple_dungeon"}), modern or 1.12.2. */
    @ZenMethod
    public static CtLootTable getTable(String id) {
        if (!valid(id)) {
            Ct.error(SYSTEM, "getTable needs a table id.");
            return new CtLootTable(null);
        }
        return new CtLootTable(id);
    }

    /** A new modern table of that id, in place of any pack's or 1.12.2's table of the same id. */
    @ZenMethod
    public static CtLootTable newTable(String id) {
        if (!valid(id)) {
            Ct.error(SYSTEM, "newTable needs a table id.");
            return new CtLootTable(null);
        }
        final String tableId = LootTableTweaks.normalize(id);
        Ct.late(SYSTEM, "create table " + tableId, () -> LootTableTweaks.newTable(tableId));
        return new CtLootTable(tableId);
    }

    /** Removes the table: rolling it gives nothing. */
    @ZenMethod
    public static void removeTable(String id) {
        if (!valid(id)) {
            Ct.error(SYSTEM, "removeTable needs a table id.");
            return;
        }
        final String tableId = LootTableTweaks.normalize(id);
        Ct.late(SYSTEM, "remove table " + tableId, () -> {
            LootTableTweaks.removeTable(tableId);
            LegacyLootTweaks.edit(tableId, LegacyLootTweaks.Table::remove);
        });
    }

    /** Removes every table whose id is in {@code modid}'s namespace. */
    @ZenMethod
    public static void removeModTable(String modid) {
        if (!valid(modid)) {
            Ct.error(SYSTEM, "removeModTable needs a modid.");
            return;
        }
        final String mod = modid;
        Ct.late(SYSTEM, "remove tables of " + mod, () -> {
            LootTableTweaks.removeModTables(mod);
            LegacyLootTweaks.editAll(table -> {
                if (LootTableTweaks.namespace(table.id).equalsIgnoreCase(mod)) {
                    table.remove();
                }
            });
        });
    }

    /** Removes a pool from a table. */
    @ZenMethod
    public static void removePool(String tableId, String poolName) {
        if (!valid(tableId) || !valid(poolName)) {
            Ct.error(SYSTEM, "removePool needs a table id and a pool name.");
            return;
        }
        final String pool = poolName;
        edit(tableId, "remove pool " + pool, table -> {
            if (!table.exists()) {
                return;
            }
            if (!table.removePool(pool)) {
                Ct.error(SYSTEM, "No loot pool named '" + pool + "' exists in table " + table.id + ".");
            }
        }, table -> {
            if (!table.removePool(pool)) {
                Ct.error(SYSTEM, "No loot pool named '" + pool + "' exists in table " + table.id + ".");
            }
        });
    }

    /** Removes an entry from a pool by its entry name, item/tag id or loot table id. */
    @ZenMethod
    public static void removeEntry(String tableId, String poolName, String entryName) {
        if (!valid(tableId) || !valid(poolName) || !valid(entryName)) {
            Ct.error(SYSTEM, "removeEntry needs a table id, a pool name and an entry name or item id.");
            return;
        }
        final String pool = poolName;
        final String entry = entryName;
        final String normalized = LootTableTweaks.normalize(entryName);
        edit(tableId, "remove entry " + entry + " from pool " + pool, table -> {
            if (!table.exists()) {
                return;
            }
            JsonObject p = table.pool(pool);
            if (p == null) {
                Ct.error(SYSTEM, "No loot pool named '" + pool + "' exists in table " + table.id + ".");
                return;
            }
            int n = LootTableTweaks.removeEntries(p, name -> LootTableTweaks.normalize(name).equals(normalized));
            if (n == 0) {
                Ct.error(SYSTEM, "No entry named '" + entry + "' exists in pool '" + pool + "' of table " + table.id + ".");
            }
        }, table -> {
            LegacyLootTweaks.Pool p = table.pool(pool);
            if (p == null) {
                Ct.error(SYSTEM, "No loot pool named '" + pool + "' exists in table " + table.id + ".");
                return;
            }
            int n = p.removeEntries(LegacyLootTweaks.nameMatcher(entry));
            if (n == 0) {
                Ct.error(SYSTEM, "No entry named '" + entry + "' exists in pool '" + pool + "' of table " + table.id + ".");
            }
        });
    }

    /** Removes the item's entries from a pool. */
    @ZenMethod
    public static void removeItem(String tableId, String poolName, IIngredient item) {
        if (!valid(tableId) || !valid(poolName) || item == null) {
            Ct.error(SYSTEM, "removeItem needs a table id, a pool name and an item.");
            return;
        }
        final String pool = poolName;
        final Predicate<ItemStack> matches = stack -> Ct.matches(item, stack);
        final Predicate<Item> legacyMatches = legacyItemMatch(item);
        edit(tableId, "remove " + item.toCommandString() + " from pool " + pool, table -> {
            if (!table.exists()) {
                return;
            }
            JsonObject p = table.pool(pool);
            if (p == null) {
                Ct.error(SYSTEM, "No loot pool named '" + pool + "' exists in table " + table.id + ".");
                return;
            }
            int n = LootTableTweaks.removeItems(p, name -> {
                ItemStack stack = ModernLoot.item(name, null);
                return !stack.isEmpty() && matches.test(stack);
            });
            if (n == 0) {
                Ct.error(SYSTEM, "No item entries matching " + item.toCommandString() + " were in pool '" + pool + "' of table " + table.id + ".");
            }
        }, table -> {
            LegacyLootTweaks.Pool p = table.pool(pool);
            if (p == null) {
                Ct.error(SYSTEM, "No loot pool named '" + pool + "' exists in table " + table.id + ".");
                return;
            }
            int n = p.removeItems(legacyMatches);
            if (n == 0) {
                Ct.error(SYSTEM, "No item entries matching " + item.toCommandString() + " were in pool '" + pool + "' of table " + table.id + ".");
            }
        });
    }

    /** Removes the entries of an item id from a pool (e.g. {@code "minecraft:diamond"}). */
    @ZenMethod
    public static void removeItem(String tableId, String poolName, String itemId) {
        if (!valid(tableId) || !valid(poolName) || !valid(itemId)) {
            Ct.error(SYSTEM, "removeItem needs a table id, a pool name and an item id.");
            return;
        }
        final String pool = poolName;
        final String normalized = LootTableTweaks.normalize(itemId);
        final Predicate<Item> legacyMatches = legacyItemId(itemId);
        edit(tableId, "remove " + normalized + " from pool " + pool, table -> {
            if (!table.exists()) {
                return;
            }
            JsonObject p = table.pool(pool);
            if (p == null) {
                Ct.error(SYSTEM, "No loot pool named '" + pool + "' exists in table " + table.id + ".");
                return;
            }
            int n = LootTableTweaks.removeItems(p, name -> LootTableTweaks.normalize(name).equals(normalized));
            if (n == 0) {
                Ct.error(SYSTEM, "No entries of " + normalized + " were in pool '" + pool + "' of table " + table.id + ".");
            }
        }, table -> {
            LegacyLootTweaks.Pool p = table.pool(pool);
            if (p == null) {
                Ct.error(SYSTEM, "No loot pool named '" + pool + "' exists in table " + table.id + ".");
                return;
            }
            int n = p.removeItems(legacyMatches);
            if (n == 0) {
                Ct.error(SYSTEM, "No entries of " + normalized + " were in pool '" + pool + "' of table " + table.id + ".");
            }
        });
    }

    /** Removes the item from every table (LootTableTweaker's {@code removeGlobalItem}). */
    @ZenMethod
    public static void removeGlobalItem(String itemId) {
        if (!valid(itemId)) {
            Ct.error(SYSTEM, "removeGlobalItem needs an item id.");
            return;
        }
        final String normalized = LootTableTweaks.normalize(itemId);
        final Predicate<Item> legacyMatches = legacyItemId(itemId);
        editAll("remove " + normalized + " from every loot table",
                table -> table.removeItemsEverywhere(name -> LootTableTweaks.normalize(name).equals(normalized)),
                table -> table.removeItemsEverywhere(legacyMatches));
    }

    /** Removes the item from every table. */
    @ZenMethod
    public static void removeGlobalItem(IIngredient item) {
        if (item == null) {
            Ct.error(SYSTEM, "removeGlobalItem needs an item.");
            return;
        }
        final Predicate<ItemStack> matches = stack -> Ct.matches(item, stack);
        final Predicate<Item> legacyMatches = legacyItemMatch(item);
        editAll("remove " + item.toCommandString() + " from every loot table", table -> table.removeItemsEverywhere(name -> {
            ItemStack stack = ModernLoot.item(name, null);
            return !stack.isEmpty() && matches.test(stack);
        }), table -> table.removeItemsEverywhere(legacyMatches));
    }

    /** Removes every entry of {@code modid}'s items from every table. */
    @ZenMethod
    public static void removeModItem(String modid) {
        if (!valid(modid)) {
            Ct.error(SYSTEM, "removeModItem needs a modid.");
            return;
        }
        final String mod = modid;
        editAll("remove items of " + mod + " from every loot table",
                table -> table.removeModItemsEverywhere(mod),
                table -> table.removeModItemsEverywhere(mod));
    }

    /** Removes every entry named in {@code modid}'s namespace from every table. */
    @ZenMethod
    public static void removeModEntry(String modid) {
        if (!valid(modid)) {
            Ct.error(SYSTEM, "removeModEntry needs a modid.");
            return;
        }
        final String mod = modid;
        editAll("remove entries of " + mod + " from every loot table",
                table -> table.removeModEntriesEverywhere(mod),
                table -> table.removeModEntriesEverywhere(mod));
    }

    /** Logs one table's JSON (or, for a loaded 1.12.2 table, its pools and entries) to {@code crafttweaker.log}. */
    @ZenMethod
    public static void dump(String tableId) {
        if (!valid(tableId)) {
            Ct.error(SYSTEM, "dump needs a table id.");
            return;
        }
        final String id = LootTableTweaks.normalize(tableId);
        Ct.late(SYSTEM, "dump " + id, () -> {
            JsonObject json = ModernLoot.tableJson(id);
            if (json != null) {
                CraftTweakerAPI.logInfo("mods.retrofuture.LootTables: " + id + " = " + json.toString());
                return;
            }
            java.util.List<String> legacy = LegacyLootTweaks.describe(id);
            if (legacy.isEmpty()) {
                Ct.error(SYSTEM, "No modern or loaded 1.12.2 loot table named '" + id + "' was found.");
            } else {
                for (String line : legacy) {
                    CraftTweakerAPI.logInfo("mods.retrofuture.LootTables: " + id + " " + line);
                }
            }
        });
    }

    // ---------------------------------------------------------------------------------------------
    // Recording a change for both kinds of table
    // ---------------------------------------------------------------------------------------------

    /** Records one change for the modern table of {@code tableId} and for 1.12.2's table of that id. */
    static void edit(String tableId, String description, Consumer<LootTableTweaks.Table> modern,
                     Consumer<LegacyLootTweaks.Table> legacy) {
        final String id = LootTableTweaks.normalize(tableId);
        Ct.late(SYSTEM, description + " in " + id, () -> {
            LootTableTweaks.edit(id, modern::accept);
            LegacyLootTweaks.edit(id, legacy::accept);
        });
    }

    /** Records one change for every modern table and every 1.12.2 table. */
    static void editAll(String description, Consumer<LootTableTweaks.Table> modern,
                        Consumer<LegacyLootTweaks.Table> legacy) {
        Ct.late(SYSTEM, description, () -> {
            LootTableTweaks.editAll(modern::accept);
            LegacyLootTweaks.editAll(legacy::accept);
        });
    }

    /** @return a matcher for a 1.12.2 item entry, from an ingredient's matching items */
    private static Predicate<Item> legacyItemMatch(IIngredient ingredient) {
        final Set<Item> items = new HashSet<Item>();
        net.minecraft.item.crafting.Ingredient ing = Ct.ingredient(ingredient);
        if (ing != null) {
            for (ItemStack stack : ing.getMatchingStacks()) {
                if (stack != null && !stack.isEmpty()) {
                    items.add(stack.getItem());
                }
            }
        }
        return items::contains;
    }

    /** @return a matcher for a 1.12.2 item entry, from an item id (modern ids included) */
    private static Predicate<Item> legacyItemId(String itemId) {
        final Predicate<String> names = LegacyLootTweaks.nameMatcher(itemId);
        return item -> {
            ResourceLocation key = Item.REGISTRY.getNameForObject(item);
            return key != null && names.test(key.toString());
        };
    }

    static boolean valid(@Nullable String s) {
        return s != null && !s.trim().isEmpty();
    }
}
