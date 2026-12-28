package com.canoestudio.retrofuturecore.loot;

import com.canoestudio.retrofuturecore.RetroFutureCore;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.google.gson.JsonPrimitive;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Predicate;

/**
 * Script changes to the modern loot tables ({@code data/<ns>/loot_table/<path>.json} in the data packs, and the
 * tables mods register through {@link ModernLoot#registerTableSource}), made through CraftTweaker's
 * {@code mods.retrofuture.LootTables} (compat/crafttweaker, the merged LootTweaker and LootTableTweaker handlers).
 *
 * <p>Every change is an edit kept in script order. A table's JSON is copied once, the edits run on the copy, and the
 * result is cached until the packs or the scripts change. A table's own fields ({@code survives_explosion},
 * {@code explosion_decay}, {@code match_block}, {@code alternatives}, ...) stay as the pack wrote them; only the
 * pools, entries and conditions a script names are touched.
 *
 * <p>A pool is named by its {@code "name"} field when it has one, else as 1.12.2 names it: the first pool is
 * {@code "main"}, the next {@code "pool1"}, {@code "pool2"}... (the names {@link PackLootTables#build} gives them).
 * An entry is named by its optional {@code "entry_name"}, else by its item/tag id ({@code "name"}) or the table id of
 * a {@code loot_table} entry ({@code "value"}).
 *
 * @since 2.0.0
 */
public final class LootTableTweaks {

    /** One script change, run on each table the edit is for. */
    public interface Edit {
        void apply(Table table);
    }

    private static final List<Edit> EDITS = new ArrayList<Edit>();
    private static int changes;

    /** Table ids (and mods) a script removed outright, so a 1.12.2 table of the same id is left out too. */
    private static final Set<String> REMOVED_TABLES = new HashSet<String>();
    private static final Set<String> REMOVED_MODS = new HashSet<String>();
    /** Table ids scripts made with {@code newTable}, so the dump lists them. */
    private static final Set<String> CREATED = new HashSet<String>();

    private static final class Cached {
        @Nullable
        final JsonObject source;
        @Nullable
        final JsonObject result;

        Cached(@Nullable JsonObject source, @Nullable JsonObject result) {
            this.source = source;
            this.result = result;
        }
    }

    private static final Map<String, Cached> CACHE = new ConcurrentHashMap<String, Cached>();
    private static int cacheChanges = -1;

    private LootTableTweaks() {
    }

    /** {@code "minecraft:"} added when left out, in lower case. */
    public static String normalize(String id) {
        String s = id.trim().toLowerCase(Locale.ROOT);
        return s.indexOf(':') < 0 ? "minecraft:" + s : s;
    }

    /** @return the namespace of a table or item id ({@code "minecraft"} when left out) */
    public static String namespace(String id) {
        String s = id.startsWith("#") ? id.substring(1) : id;
        int colon = s.indexOf(':');
        return colon < 0 ? "minecraft" : s.substring(0, colon).toLowerCase(Locale.ROOT);
    }

    /** @return how many script changes were made so far; a cached table built at another count is stale */
    public static synchronized int changes() {
        return changes;
    }

    /** Records a change to one table. */
    public static void edit(final String tableId, final Edit edit) {
        final String id = normalize(tableId);
        record(new Edit() {
            @Override
            public void apply(Table table) {
                if (table.id.equals(id)) {
                    edit.apply(table);
                }
            }
        });
    }

    /** Records a change to every modern table (the global removals). */
    public static void editAll(Edit edit) {
        record(edit);
    }

    private static synchronized void record(Edit edit) {
        EDITS.add(edit);
        changes++;
        CACHE.clear();
    }

    /** Records a script making a new table of an id: nothing a pack or 1.12.2 had of it is kept. */
    public static void newTable(String tableId) {
        final String id = normalize(tableId);
        synchronized (LootTableTweaks.class) {
            CREATED.add(id);
        }
        edit(id, new Edit() {
            @Override
            public void apply(Table table) {
                table.reset();
            }
        });
    }

    /** @return the ids scripts made with {@link #newTable} */
    public static Set<String> createdIds() {
        synchronized (LootTableTweaks.class) {
            return new HashSet<String>(CREATED);
        }
    }

    /** Records the removal of one table, by any id 1.12.2 or a pack names it by. */
    public static void removeTable(String tableId) {
        final String id = normalize(tableId);
        synchronized (LootTableTweaks.class) {
            REMOVED_TABLES.add(id);
        }
        edit(id, new Edit() {
            @Override
            public void apply(Table table) {
                table.remove();
            }
        });
    }

    /** Records the removal of every table of one mod. */
    public static void removeModTables(final String modid) {
        final String mod = modid.toLowerCase(Locale.ROOT);
        synchronized (LootTableTweaks.class) {
            REMOVED_MODS.add(mod);
        }
        editAll(new Edit() {
            @Override
            public void apply(Table table) {
                if (namespace(table.id).equals(mod)) {
                    table.remove();
                }
            }
        });
    }

    /** @return true when a script removed this table (its 1.12.2 table is then left out too) */
    public static boolean isRemoved(String id) {
        String key = normalize(id);
        synchronized (LootTableTweaks.class) {
            return REMOVED_TABLES.contains(key) || REMOVED_MODS.contains(namespace(key));
        }
    }

    /**
     * @param id     the table's id
     * @param source the table's JSON as the pack or mod gave it, or null when it has none
     * @return the table's JSON with the scripts' changes, {@code source} when no change touches it, or null when
     *         there is no table left
     */
    @Nullable
    public static JsonObject apply(String id, @Nullable JsonObject source) {
        String key = normalize(id);
        List<Edit> edits;
        synchronized (LootTableTweaks.class) {
            if (EDITS.isEmpty()) {
                return source;
            }
            if (cacheChanges != changes) {
                CACHE.clear();
                cacheChanges = changes;
            }
            Cached hit = CACHE.get(key);
            if (hit != null && hit.source == source) {
                return hit.result;
            }
            edits = new ArrayList<Edit>(EDITS);
        }
        Table table = new Table(key, source);
        for (Edit edit : edits) {
            try {
                edit.apply(table);
            } catch (RuntimeException e) {
                RetroFutureCore.LOGGER.error("A loot table tweak for {} failed and was skipped.", key, e);
            }
        }
        JsonObject result = table.result();
        synchronized (LootTableTweaks.class) {
            if (cacheChanges == changes) {
                CACHE.put(key, new Cached(source, result));
            }
        }
        return result;
    }

    /** For {@code /backporttweaks LootTables [table]}: the changes made, or one table's JSON as the scripts leave it. */
    public static List<String> probe(String[] args) {
        List<String> out = new ArrayList<String>();
        if (args != null && args.length > 0) {
            JsonObject json = ModernLoot.tableJson(args[0]);
            if (json != null) {
                out.add(json.toString());
                return out;
            }
            out.addAll(LegacyLootTweaks.describe(args[0]));
            if (out.isEmpty()) {
                out.add("No modern or loaded 1.12.2 loot table '" + args[0] + "' was found.");
            }
            return out;
        }
        synchronized (LootTableTweaks.class) {
            out.add(EDITS.size() + " script change(s) to modern loot tables and " + LegacyLootTweaks.editCount()
                    + " to 1.12.2 loot tables; /backporttweaks LootTables <table id> shows a table.");
        }
        return out;
    }

    // ---------------------------------------------------------------------------------------------
    // Table state while edits run
    // ---------------------------------------------------------------------------------------------

    /** One table while the edits run on it. */
    public static final class Table {
        public final String id;
        @Nullable
        private final JsonObject source;
        @Nullable
        private JsonObject working;
        private boolean touched;
        private boolean removed;

        Table(String id, @Nullable JsonObject source) {
            this.id = id;
            this.source = source;
        }

        @Nullable
        private JsonObject current() {
            return this.working != null ? this.working : this.source;
        }

        private JsonObject mutable() {
            this.touched = true;
            this.removed = false;
            if (this.working == null) {
                this.working = this.source == null ? new JsonObject() : copy(this.source);
            }
            return this.working;
        }

        @Nullable
        JsonObject result() {
            if (!this.touched) {
                return this.source;
            }
            if (this.removed && this.source == null) {
                return null;
            }
            return this.working == null ? this.source : this.working;
        }

        /** Makes a new table: nothing a pack had is kept. */
        public void reset() {
            this.touched = true;
            this.removed = false;
            this.working = new JsonObject();
            this.working.add("pools", new JsonArray());
        }

        /** Removes the table: rolling it gives nothing. */
        public void remove() {
            this.touched = true;
            this.removed = true;
            this.working = new JsonObject();
            this.working.add("pools", new JsonArray());
        }

        /** @return true when there is a modern table (a pack's, a mod's or one a script made) to change */
        public boolean exists() {
            JsonObject j = current();
            return j != null && (!this.removed || this.source != null);
        }

        /** @return the names of the table's pools, in order */
        public List<String> poolNames() {
            List<String> out = new ArrayList<String>();
            JsonObject j = current();
            if (j != null && !this.removed && j.has("pools") && j.get("pools").isJsonArray()) {
                JsonArray pools = j.getAsJsonArray("pools");
                for (int i = 0; i < pools.size(); i++) {
                    if (pools.get(i).isJsonObject()) {
                        out.add(poolName(pools.get(i).getAsJsonObject(), i));
                    }
                }
            }
            return out;
        }

        /** @return the pool of that name, ready to change; null when the table has no such pool */
        @Nullable
        public JsonObject pool(String name) {
            JsonObject j = current();
            if (j == null || this.removed || findPool(j, name) == null) {
                return null;
            }
            return findPool(mutable(), name);
        }

        /** Adds an empty pool and returns it. */
        public JsonObject addPool(String name) {
            JsonObject w = mutable();
            JsonArray pools = array(w, "pools");
            JsonObject pool = new JsonObject();
            pool.addProperty("name", name);
            pool.add("entries", new JsonArray());
            pools.add(pool);
            return pool;
        }

        public boolean removePool(String name) {
            JsonObject j = current();
            if (j == null || this.removed || findPool(j, name) == null) {
                return false;
            }
            JsonArray pools = array(mutable(), "pools");
            for (int i = 0; i < pools.size(); i++) {
                if (pools.get(i).isJsonObject() && poolName(pools.get(i).getAsJsonObject(), i).equalsIgnoreCase(name)) {
                    pools.remove(i);
                    return true;
                }
            }
            return false;
        }

        public void clearPools() {
            JsonObject j = current();
            if (j == null || this.removed) {
                return;
            }
            mutable().add("pools", new JsonArray());
        }

        /** @return how many item entries the pool lost */
        public int removeItemsInPool(String poolName, Predicate<String> match) {
            JsonObject pool = pool(poolName);
            return pool == null ? 0 : removeItems(pool, match);
        }

        /** @return how many entries the pool lost by name or value */
        public int removeEntriesInPool(String poolName, Predicate<String> match) {
            JsonObject pool = pool(poolName);
            return pool == null ? 0 : removeEntries(pool, match);
        }

        /** @return how many item entries every pool lost */
        public int removeItemsEverywhere(Predicate<String> match) {
            JsonObject j = current();
            if (j == null || this.removed) {
                return 0;
            }
            int n = 0;
            for (JsonElement p : array(mutable(), "pools")) {
                if (p.isJsonObject()) {
                    n += removeItems(p.getAsJsonObject(), match);
                }
            }
            return n;
        }

        /** @return how many entries every pool lost by name or value */
        public int removeEntriesEverywhere(Predicate<String> match) {
            JsonObject j = current();
            if (j == null || this.removed) {
                return 0;
            }
            int n = 0;
            for (JsonElement p : array(mutable(), "pools")) {
                if (p.isJsonObject()) {
                    n += removeEntries(p.getAsJsonObject(), match);
                }
            }
            return n;
        }

        /** @return how many item entries every pool lost whose id's namespace is {@code modid} */
        public int removeModItemsEverywhere(final String modid) {
            return removeItemsEverywhere(name -> namespace(name).equals(modid.toLowerCase(Locale.ROOT)));
        }

        /** @return how many entries every pool lost whose name's namespace is {@code modid} */
        public int removeModEntriesEverywhere(final String modid) {
            return removeEntriesEverywhere(name -> namespace(name).equals(modid.toLowerCase(Locale.ROOT)));
        }
    }

    // ---------------------------------------------------------------------------------------------
    // Pools and entries
    // ---------------------------------------------------------------------------------------------

    /** Appends an entry to the pool. */
    public static void addEntry(JsonObject pool, JsonObject entry) {
        array(pool, "entries").add(entry);
    }

    /** Appends conditions to the pool's list. */
    public static void addConditions(JsonObject pool, JsonArray conditions) {
        JsonArray list = array(pool, "conditions");
        for (JsonElement c : conditions) {
            list.add(c);
        }
    }

    public static void clearConditions(JsonObject pool) {
        pool.remove("conditions");
        pool.remove("condition");
    }

    public static void clearEntries(JsonObject pool) {
        pool.add("entries", new JsonArray());
    }

    /** Sets the pool's rolls to a range from {@code min} to {@code max} (a fixed count when both are equal). */
    public static void setRolls(JsonObject pool, float min, float max) {
        pool.add("rolls", range(min, max, true));
    }

    /** Sets the pool's bonus rolls to a range from {@code min} to {@code max}. */
    public static void setBonusRolls(JsonObject pool, float min, float max) {
        pool.add("bonus_rolls", range(min, max, false));
    }

    private static JsonElement range(float min, float max, boolean whole) {
        if (min == max) {
            return whole && min == Math.rint(min) ? new JsonPrimitive((int) min) : new JsonPrimitive(min);
        }
        JsonObject o = new JsonObject();
        o.addProperty("type", "uniform");
        o.addProperty("min", min);
        o.addProperty("max", max);
        return o;
    }

    /** @return true when the pool already has an entry with that {@code entry_name} (in its children too) */
    public static boolean hasEntryName(JsonObject pool, String name) {
        if (!pool.has("entries") || !pool.get("entries").isJsonArray()) {
            return false;
        }
        return hasEntryName(pool.getAsJsonArray("entries"), name);
    }

    private static boolean hasEntryName(JsonArray entries, String name) {
        for (JsonElement el : entries) {
            if (!el.isJsonObject()) {
                continue;
            }
            JsonObject e = el.getAsJsonObject();
            if (e.has("entry_name") && e.get("entry_name").isJsonPrimitive() && e.get("entry_name").getAsString().equalsIgnoreCase(name)) {
                return true;
            }
            if (e.has("children") && e.get("children").isJsonArray() && hasEntryName(e.getAsJsonArray("children"), name)) {
                return true;
            }
        }
        return false;
    }

    /** @return how many item entries the pool lost whose item id matches */
    public static int removeItems(JsonObject pool, final Predicate<String> match) {
        if (!pool.has("entries") || !pool.get("entries").isJsonArray()) {
            return 0;
        }
        return removeFrom(pool.getAsJsonArray("entries"), new EntryTest() {
            @Override
            public boolean test(JsonObject entry) {
                return isItem(entry) && entry.has("name") && entry.get("name").isJsonPrimitive()
                        && match.test(entry.get("name").getAsString());
            }
        });
    }

    /** @return how many entries the pool lost by entry name, item/tag id or loot table id */
    public static int removeEntries(JsonObject pool, final Predicate<String> match) {
        if (!pool.has("entries") || !pool.get("entries").isJsonArray()) {
            return 0;
        }
        return removeFrom(pool.getAsJsonArray("entries"), new EntryTest() {
            @Override
            public boolean test(JsonObject entry) {
                for (String key : new String[] {"entry_name", "name", "value"}) {
                    if (entry.has(key) && entry.get(key).isJsonPrimitive() && match.test(entry.get(key).getAsString())) {
                        return true;
                    }
                }
                return false;
            }
        });
    }

    private interface EntryTest {
        boolean test(JsonObject entry);
    }

    private static int removeFrom(JsonArray entries, EntryTest test) {
        int n = 0;
        for (int i = entries.size() - 1; i >= 0; i--) {
            JsonElement el = entries.get(i);
            if (!el.isJsonObject()) {
                continue;
            }
            JsonObject e = el.getAsJsonObject();
            if (test.test(e)) {
                entries.remove(i);
                n++;
                continue;
            }
            if (e.has("children") && e.get("children").isJsonArray()) {
                JsonArray children = e.getAsJsonArray("children");
                n += removeFrom(children, test);
                if (children.size() == 0) {
                    entries.remove(i);
                    n++;
                }
            }
        }
        return n;
    }

    private static boolean isItem(JsonObject entry) {
        String type = entry.has("type") && entry.get("type").isJsonPrimitive() ? entry.get("type").getAsString() : "item";
        return "minecraft:item".equals(normalize(type));
    }

    private static String poolName(JsonObject pool, int index) {
        if (pool.has("name") && pool.get("name").isJsonPrimitive() && pool.get("name").getAsJsonPrimitive().isString()) {
            return pool.get("name").getAsString();
        }
        return index == 0 ? "main" : "pool" + index;
    }

    @Nullable
    private static JsonObject findPool(JsonObject table, String name) {
        if (!table.has("pools") || !table.get("pools").isJsonArray()) {
            return null;
        }
        JsonArray pools = table.getAsJsonArray("pools");
        for (int i = 0; i < pools.size(); i++) {
            if (pools.get(i).isJsonObject() && poolName(pools.get(i).getAsJsonObject(), i).equalsIgnoreCase(name)) {
                return pools.get(i).getAsJsonObject();
            }
        }
        return null;
    }

    private static JsonArray array(JsonObject o, String key) {
        JsonElement e = o.get(key);
        if (e != null && e.isJsonArray()) {
            return e.getAsJsonArray();
        }
        JsonArray a = new JsonArray();
        o.add(key, a);
        return a;
    }

    private static JsonObject copy(JsonObject json) {
        return new JsonParser().parse(json.toString()).getAsJsonObject();
    }
}
