package com.canoestudio.retrofuturecore.loot;

import com.canoestudio.retrofuturecore.RetroFutureCore;
import com.canoestudio.retrofuturecore.structure.ModernPalette;

import com.google.gson.JsonArray;
import com.google.gson.JsonDeserializationContext;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParseException;
import com.google.gson.JsonParser;
import com.google.gson.JsonSerializationContext;

import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.potion.PotionType;
import net.minecraft.potion.PotionUtils;
import net.minecraft.util.JsonUtils;
import net.minecraft.util.ResourceLocation;
import net.minecraft.world.storage.loot.LootContext;
import net.minecraft.world.storage.loot.LootEntry;
import net.minecraft.world.storage.loot.LootEntryEmpty;
import net.minecraft.world.storage.loot.LootEntryItem;
import net.minecraft.world.storage.loot.LootEntryTable;
import net.minecraft.world.storage.loot.LootPool;
import net.minecraft.world.storage.loot.LootTable;
import net.minecraft.world.storage.loot.RandomValueRange;
import net.minecraft.world.storage.loot.conditions.LootCondition;
import net.minecraft.world.storage.loot.conditions.LootConditionManager;
import net.minecraft.world.storage.loot.functions.LootFunction;
import net.minecraft.world.storage.loot.functions.LootFunctionManager;
import net.minecraft.world.storage.loot.functions.SetCount;
import net.minecraft.world.storage.loot.functions.SetDamage;
import net.minecraft.world.storage.loot.functions.SetMetadata;
import net.minecraft.world.storage.loot.functions.SetNBT;
import net.minecraftforge.event.LootTableLoadEvent;
import net.minecraftforge.fml.common.eventhandler.EventPriority;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.relauncher.ReflectionHelper;

import javax.annotation.Nullable;
import java.lang.reflect.Field;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.Locale;
import java.util.Random;
import java.util.function.Predicate;

/**
 * Script changes to 1.12.2's own loot tables ({@link LootTable} / {@link LootPool} / {@link LootEntry}), the other
 * half of {@code mods.retrofuture.LootTables}. A table that has a modern table (a data pack's, a mod's source or one
 * a script made with {@code newTable}) is left to {@link LootTableTweaks}; every other table is changed here at
 * {@link LootTableLoadEvent} (lowest priority, before Forge freezes the pools), so 1.12.2 tables and modern tables
 * take the same script calls.
 *
 * <p>Pools are named as 1.12.2 names them ({@code "main"}, {@code "pool1"}, ...), entries by their entry name (an
 * item entry's item id when the script gave none). The modern JSON conditions and functions a script writes are
 * read by 1.12.2's serializers; the two names 1.13+ renamed ({@code furnace_smelt} and
 * {@code enchanted_count_increase}) are mapped back, and {@code set_name}, {@code set_potion} and
 * {@code survives_explosion} are registered here for 1.12.2.
 *
 * @since 2.0.0
 */
public final class LegacyLootTweaks {

    /** One script change, run on each table the edit is for. */
    public interface Edit {
        void apply(Table table);
    }

    private static final List<Edit> EDITS = new ArrayList<Edit>();

    @Nullable
    private static Field poolsField;
    @Nullable
    private static Field entriesField;
    @Nullable
    private static Field conditionsField;
    @Nullable
    private static Field entryItemField;
    @Nullable
    private static Field entryTableField;
    @Nullable
    private static Field entryWeightField;
    private static boolean reflectionFailed;

    private LegacyLootTweaks() {
    }

    /** Registers the 1.12.2 conditions and functions this layer adds; called once from {@link LootModifiers#init()}. */
    static void register() {
        try {
            LootConditionManager.registerCondition(new SurvivesExplosion.Serializer());
        } catch (IllegalArgumentException e) {
            RetroFutureCore.LOGGER.info("Loot condition minecraft:survives_explosion is already registered; left to that mod.");
        }
        try {
            LootFunctionManager.registerFunction(new SetName.Serializer());
        } catch (IllegalArgumentException e) {
            RetroFutureCore.LOGGER.info("Loot function minecraft:set_name is already registered; left to that mod.");
        }
        try {
            LootFunctionManager.registerFunction(new SetPotion.Serializer());
        } catch (IllegalArgumentException e) {
            RetroFutureCore.LOGGER.info("Loot function minecraft:set_potion is already registered; left to that mod.");
        }
    }

    static boolean hasEdits() {
        synchronized (LegacyLootTweaks.class) {
            return !EDITS.isEmpty();
        }
    }

    static synchronized int editCount() {
        return EDITS.size();
    }

    /** Records a change to one 1.12.2 table. */
    public static void edit(final String tableId, final Edit edit) {
        final String id = LootTableTweaks.normalize(tableId);
        record(new Edit() {
            @Override
            public void apply(Table table) {
                if (table.id.equals(id)) {
                    edit.apply(table);
                }
            }
        });
    }

    /** Records a change to every 1.12.2 table (the global removals). */
    public static void editAll(Edit edit) {
        record(edit);
    }

    private static synchronized void record(Edit edit) {
        EDITS.add(edit);
    }

    /** Changes one loaded 1.12.2 table with every script edit, in script order. */
    static void apply(String id, LootTable table) {
        List<Edit> edits;
        synchronized (LegacyLootTweaks.class) {
            if (EDITS.isEmpty()) {
                return;
            }
            edits = new ArrayList<Edit>(EDITS);
        }
        Table target = new Table(LootTableTweaks.normalize(id), table);
        for (Edit edit : edits) {
            try {
                edit.apply(target);
            } catch (RuntimeException e) {
                RetroFutureCore.LOGGER.error("A 1.12.2 loot table tweak for {} failed and was skipped.", id, e);
            }
        }
    }

    /** For {@code /backporttweaks LootTables <id>}: a loaded 1.12.2 table's pools and entries, as text. */
    public static List<String> describe(String id) {
        List<String> out = new ArrayList<String>();
        try {
            net.minecraft.server.MinecraftServer server = net.minecraftforge.fml.common.FMLCommonHandler.instance()
                    .getMinecraftServerInstance();
            if (server == null || server.worlds == null || server.worlds.length == 0 || server.worlds[0] == null) {
                return out;
            }
            LootTable table = server.worlds[0].getLootTableManager()
                    .getLootTableFromLocation(new ResourceLocation(LootTableTweaks.normalize(id)));
            if (table == null || table == LootTable.EMPTY_LOOT_TABLE) {
                return out;
            }
            Table target = new Table(LootTableTweaks.normalize(id), table);
            for (LootPool pool : target.pools()) {
                StringBuilder line = new StringBuilder();
                line.append("pool ").append(pool.getName())
                        .append(" rolls ").append(pool.getRolls().getMin()).append("..").append(pool.getRolls().getMax())
                        .append(" entries:");
                List<LootEntry> entries = entries(pool);
                if (entries != null) {
                    for (LootEntry entry : entries) {
                        line.append(" [").append(entry.getEntryName()).append("]");
                        if (entry instanceof LootEntryItem) {
                            Item item = item((LootEntryItem) entry);
                            ResourceLocation key = item == null ? null : Item.REGISTRY.getNameForObject(item);
                            if (key != null) {
                                line.append("=").append(key);
                            }
                        }
                    }
                }
                out.add(line.toString());
            }
        } catch (RuntimeException e) {
            RetroFutureCore.LOGGER.debug("Could not describe 1.12.2 loot table {}.", id, e);
        }
        return out;
    }

    // ---------------------------------------------------------------------------------------------
    // Table state while edits run
    // ---------------------------------------------------------------------------------------------

    /** One 1.12.2 table while the edits run on it. */
    public static final class Table {
        public final String id;
        private final LootTable table;

        Table(String id, LootTable table) {
            this.id = id;
            this.table = table;
        }

        /** @return the table's pools, or an empty list when 1.12.2's pool field cannot be reached */
        public List<LootPool> pools() {
            List<LootPool> pools = LegacyLootTweaks.pools(this.table);
            return pools == null ? new ArrayList<LootPool>() : pools;
        }

        public boolean exists() {
            return LegacyLootTweaks.pools(this.table) != null;
        }

        /** @return the names of the table's pools, in order */
        public List<String> poolNames() {
            List<String> out = new ArrayList<String>();
            for (LootPool pool : pools()) {
                out.add(pool.getName());
            }
            return out;
        }

        /** @return the pool of that name, ready to change; null when the table has no such pool */
        @Nullable
        public Pool pool(String name) {
            for (LootPool pool : pools()) {
                if (pool.getName() != null && pool.getName().equalsIgnoreCase(name)) {
                    return new Pool(pool);
                }
            }
            return null;
        }

        /** Adds an empty pool and returns it. */
        public Pool addPool(String name, float minRolls, float maxRolls, float minBonusRolls, float maxBonusRolls) {
            LootPool pool = new LootPool(new LootEntry[0], new LootCondition[0], new RandomValueRange(minRolls, maxRolls),
                    new RandomValueRange(minBonusRolls, maxBonusRolls), name);
            List<LootPool> pools = LegacyLootTweaks.pools(this.table);
            if (pools == null) {
                return new Pool(pool);
            }
            pools.add(pool);
            return new Pool(pool);
        }

        public boolean removePool(String name) {
            List<LootPool> pools = LegacyLootTweaks.pools(this.table);
            if (pools == null) {
                return false;
            }
            Iterator<LootPool> it = pools.iterator();
            while (it.hasNext()) {
                LootPool pool = it.next();
                if (pool.getName() != null && pool.getName().equalsIgnoreCase(name)) {
                    it.remove();
                    return true;
                }
            }
            return false;
        }

        public void clearPools() {
            List<LootPool> pools = LegacyLootTweaks.pools(this.table);
            if (pools != null) {
                pools.clear();
            }
        }

        /** Removes the table: rolling it gives nothing. */
        public void remove() {
            clearPools();
        }

        /** @return how many item entries every pool lost whose item matches */
        public int removeItemsEverywhere(final Predicate<Item> match) {
            int n = 0;
            for (LootPool pool : pools()) {
                n += removeItems(entries(pool), match);
            }
            return n;
        }

        /** @return how many entries every pool lost whose entry name, item id or table id matches */
        public int removeEntriesEverywhere(final Predicate<String> match) {
            int n = 0;
            for (LootPool pool : pools()) {
                n += removeEntries(entries(pool), match);
            }
            return n;
        }

        /** @return how many item entries every pool lost whose item id's namespace is {@code modid} */
        public int removeModItemsEverywhere(final String modid) {
            final String mod = modid.toLowerCase(Locale.ROOT);
            return removeItemsEverywhere(item -> {
                ResourceLocation key = Item.REGISTRY.getNameForObject(item);
                return key != null && key.getNamespace().equalsIgnoreCase(mod);
            });
        }

        /** @return how many entries every pool lost whose entry name, item id or table id is in {@code modid} */
        public int removeModEntriesEverywhere(final String modid) {
            final String mod = modid.toLowerCase(Locale.ROOT);
            return removeEntriesEverywhere(name -> LootTableTweaks.namespace(name).equals(mod));
        }
    }

    /** One 1.12.2 pool while edits run on it. */
    public static final class Pool {
        private final LootPool pool;

        Pool(LootPool pool) {
            this.pool = pool;
        }

        public String name() {
            return this.pool.getName();
        }

        public List<LootEntry> entries() {
            List<LootEntry> entries = LegacyLootTweaks.entries(this.pool);
            return entries == null ? new ArrayList<LootEntry>() : entries;
        }

        public boolean hasEntryName(String name) {
            for (LootEntry entry : entries()) {
                if (entry.getEntryName() != null && entry.getEntryName().equalsIgnoreCase(name)) {
                    return true;
                }
            }
            return false;
        }

        /** Adds an item entry; the stack's count, damage, metadata and NBT become 1.12.2 functions. */
        public boolean addItemEntry(ItemStack stack, int weight, int quality, @Nullable JsonArray functions,
                                    @Nullable JsonArray conditions, @Nullable String entryName) {
            List<LootEntry> entries = LegacyLootTweaks.entries(this.pool);
            if (entries == null) {
                return false;
            }
            List<LootFunction> fns = new ArrayList<LootFunction>();
            boolean setsMetadata = false;
            for (LootFunction fn : LootModifiers.functions(legacyJson(functions, false))) {
                fns.add(fn);
                if (fn instanceof SetMetadata) {
                    setsMetadata = true;
                }
            }
            if (!setsMetadata && stack.getItemDamage() > 0 && !stack.isItemStackDamageable()) {
                fns.add(new SetMetadata(new LootCondition[0], new RandomValueRange(stack.getItemDamage(), stack.getItemDamage())));
            }
            LootCondition[] conds = LootModifiers.conditions(legacyJson(conditions, true));
            String name = entryName;
            if (name == null || name.isEmpty()) {
                ResourceLocation key = Item.REGISTRY.getNameForObject(stack.getItem());
                name = key == null ? "item" : key.toString();
            }
            name = uniqueEntryName(entries, name);
            entries.add(new LootEntryItem(stack.getItem(), weight, quality, fns.toArray(new LootFunction[0]), conds, name));
            return true;
        }

        /** Adds an entry that rolls another table. */
        public boolean addLootTableEntry(String tableName, int weight, int quality, @Nullable JsonArray conditions,
                                         @Nullable String entryName) {
            List<LootEntry> entries = LegacyLootTweaks.entries(this.pool);
            if (entries == null) {
                return false;
            }
            String normalized = LootTableTweaks.normalize(tableName);
            String legacy = ModernPalette.lootTable(normalized);
            ResourceLocation target = new ResourceLocation(legacy == null ? normalized : legacy);
            LootCondition[] conds = LootModifiers.conditions(legacyJson(conditions, true));
            String name = entryName == null || entryName.isEmpty() ? target.toString() : entryName;
            entries.add(new LootEntryTable(target, weight, quality, conds, uniqueEntryName(entries, name)));
            return true;
        }

        /** Adds an entry that gives nothing. */
        public boolean addEmptyEntry(int weight, int quality, @Nullable JsonArray conditions, @Nullable String entryName) {
            List<LootEntry> entries = LegacyLootTweaks.entries(this.pool);
            if (entries == null) {
                return false;
            }
            LootCondition[] conds = LootModifiers.conditions(legacyJson(conditions, true));
            String name = entryName == null || entryName.isEmpty() ? "empty" : entryName;
            entries.add(new LootEntryEmpty(weight, quality, conds, uniqueEntryName(entries, name)));
            return true;
        }

        /** @return how many entries lost whose entry name, item id or table id matches */
        public int removeEntries(Predicate<String> match) {
            return LegacyLootTweaks.removeEntries(entries(), match);
        }

        /** @return how many item entries lost whose item matches */
        public int removeItems(Predicate<Item> match) {
            return LegacyLootTweaks.removeItems(entries(), match);
        }

        public void clearEntries() {
            List<LootEntry> entries = LegacyLootTweaks.entries(this.pool);
            if (entries != null) {
                entries.clear();
            }
        }

        /** Adds conditions the pool must also pass. */
        public boolean addConditions(JsonArray conditions) {
            List<LootCondition> poolConditions = LegacyLootTweaks.poolConditions(this.pool);
            if (poolConditions == null) {
                return false;
            }
            for (LootCondition condition : LootModifiers.conditions(legacyJson(conditions, true))) {
                poolConditions.add(condition);
            }
            return true;
        }

        public boolean clearConditions() {
            List<LootCondition> poolConditions = LegacyLootTweaks.poolConditions(this.pool);
            if (poolConditions == null) {
                return false;
            }
            poolConditions.clear();
            return true;
        }

        public boolean setRolls(float min, float max) {
            try {
                this.pool.setRolls(new RandomValueRange(min, max));
                return true;
            } catch (RuntimeException e) {
                return false;
            }
        }

        public boolean setBonusRolls(float min, float max) {
            try {
                this.pool.setBonusRolls(new RandomValueRange(min, max));
                return true;
            } catch (RuntimeException e) {
                return false;
            }
        }

        private static String uniqueEntryName(List<LootEntry> entries, String base) {
            boolean used = false;
            for (LootEntry entry : entries) {
                if (base.equals(entry.getEntryName())) {
                    used = true;
                    break;
                }
            }
            if (!used) {
                return base;
            }
            int i = 0;
            while (true) {
                String candidate = base + "#" + i;
                boolean taken = false;
                for (LootEntry entry : entries) {
                    if (candidate.equals(entry.getEntryName())) {
                        taken = true;
                        break;
                    }
                }
                if (!taken) {
                    return candidate;
                }
                i++;
            }
        }
    }

    // ---------------------------------------------------------------------------------------------
    // Entries
    // ---------------------------------------------------------------------------------------------

    private static int removeItems(List<LootEntry> entries, Predicate<Item> match) {
        int n = 0;
        Iterator<LootEntry> it = entries.iterator();
        while (it.hasNext()) {
            LootEntry entry = it.next();
            if (entry instanceof LootEntryItem) {
                Item item = item((LootEntryItem) entry);
                if (item != null && match.test(item)) {
                    it.remove();
                    n++;
                }
            }
        }
        return n;
    }

    private static int removeEntries(List<LootEntry> entries, Predicate<String> match) {
        int n = 0;
        Iterator<LootEntry> it = entries.iterator();
        while (it.hasNext()) {
            LootEntry entry = it.next();
            if (matchesEntry(entry, match)) {
                it.remove();
                n++;
            }
        }
        return n;
    }

    private static boolean matchesEntry(LootEntry entry, Predicate<String> match) {
        if (entry.getEntryName() != null && match.test(entry.getEntryName())) {
            return true;
        }
        if (entry instanceof LootEntryItem) {
            Item item = item((LootEntryItem) entry);
            ResourceLocation key = item == null ? null : Item.REGISTRY.getNameForObject(item);
            if (key != null && match.test(key.toString())) {
                return true;
            }
        }
        if (entry instanceof LootEntryTable) {
            ResourceLocation table = table((LootEntryTable) entry);
            if (table != null && match.test(table.toString())) {
                return true;
            }
        }
        return false;
    }

    /** @return a matcher for an entry name, item id or table id given by a script (modern ids included) */
    public static Predicate<String> nameMatcher(String wanted) {
        final String id = LootTableTweaks.normalize(wanted);
        final ItemStack resolved = ModernLoot.item(id, null);
        final String legacyItem = resolved.isEmpty() ? null : itemKey(resolved.getItem());
        return name -> {
            if (name == null) {
                return false;
            }
            String n = LootTableTweaks.normalize(name);
            if (n.equals(id)) {
                return true;
            }
            if (legacyItem != null && legacyItem.equals(n)) {
                return true;
            }
            String modern = ModernPalette.modernLootTable(n);
            return modern != null && modern.equals(id);
        };
    }

    @Nullable
    private static String itemKey(Item item) {
        ResourceLocation key = Item.REGISTRY.getNameForObject(item);
        return key == null ? null : key.toString();
    }

    // ---------------------------------------------------------------------------------------------
    // JSON for 1.12.2's serializers
    // ---------------------------------------------------------------------------------------------

    /**
     * @param array      today's conditions or functions
     * @param conditions true for conditions, false for functions
     * @return a copy 1.12.2's serializers read: the two names 1.13+ renamed are mapped back, 26.3's {@code type}
     *         becomes {@code function}/{@code condition}
     */
    static JsonArray legacyJson(@Nullable JsonArray array, boolean conditions) {
        JsonArray out = new JsonArray();
        if (array == null) {
            return out;
        }
        for (JsonElement el : array) {
            if (!el.isJsonObject()) {
                continue;
            }
            JsonObject src = el.getAsJsonObject();
            JsonObject o = new JsonParser().parse(src.toString()).getAsJsonObject();
            String key = conditions ? "condition" : "function";
            if (!o.has(key) && o.has("type") && o.get("type").isJsonPrimitive()) {
                o.addProperty(key, o.get("type").getAsString());
                o.remove("type");
            }
            if (o.has(key) && o.get(key).isJsonPrimitive()) {
                String name = LootTableTweaks.normalize(o.get(key).getAsString());
                if (conditions) {
                    if ("minecraft:any_of".equals(name)) {
                        name = "minecraft:alternative";
                    }
                } else {
                    if ("minecraft:furnace_smelt".equals(name)) {
                        name = "minecraft:smelt";
                    } else if ("minecraft:enchanted_count_increase".equals(name)) {
                        name = "minecraft:looting_enchant";
                    }
                }
                o.addProperty(key, name);
            }
            if (!conditions && o.has("conditions") && o.get("conditions").isJsonArray()) {
                o.add("conditions", legacyJson(o.getAsJsonArray("conditions"), true));
            }
            out.add(o);
        }
        return out;
    }

    // ---------------------------------------------------------------------------------------------
    // Reflection into 1.12.2's classes
    // ---------------------------------------------------------------------------------------------

    private static synchronized void reflect() {
        if (reflectionFailed) {
            return;
        }
        try {
            if (poolsField == null) {
                poolsField = accessible(ReflectionHelper.findField(LootTable.class, "pools", "field_186466_c"));
            }
            if (entriesField == null) {
                entriesField = accessible(ReflectionHelper.findField(LootPool.class, "lootEntries", "field_186453_a"));
            }
            if (conditionsField == null) {
                conditionsField = accessible(ReflectionHelper.findField(LootPool.class, "poolConditions", "field_186454_b"));
            }
            if (entryItemField == null) {
                entryItemField = accessible(ReflectionHelper.findField(LootEntryItem.class, "item", "field_186368_a"));
            }
            if (entryTableField == null) {
                entryTableField = accessible(ReflectionHelper.findField(LootEntryTable.class, "table", "field_186371_a"));
            }
            if (entryWeightField == null) {
                entryWeightField = accessible(ReflectionHelper.findField(LootEntry.class, "weight", "field_186364_c"));
            }
        } catch (RuntimeException e) {
            reflectionFailed = true;
            RetroFutureCore.LOGGER.error("1.12.2 loot table tweaks cannot reach loot tables' pools; scripts only change modern tables.", e);
        }
    }

    private static Field accessible(Field field) {
        field.setAccessible(true);
        return field;
    }

    @Nullable
    @SuppressWarnings("unchecked")
    private static List<LootPool> pools(LootTable table) {
        reflect();
        if (poolsField == null) {
            return null;
        }
        try {
            return (List<LootPool>) poolsField.get(table);
        } catch (IllegalAccessException e) {
            return null;
        }
    }

    @Nullable
    @SuppressWarnings("unchecked")
    private static List<LootEntry> entries(LootPool pool) {
        reflect();
        if (entriesField == null) {
            return null;
        }
        try {
            return (List<LootEntry>) entriesField.get(pool);
        } catch (IllegalAccessException e) {
            return null;
        }
    }

    @Nullable
    @SuppressWarnings("unchecked")
    private static List<LootCondition> poolConditions(LootPool pool) {
        reflect();
        if (conditionsField == null) {
            return null;
        }
        try {
            return (List<LootCondition>) conditionsField.get(pool);
        } catch (IllegalAccessException e) {
            return null;
        }
    }

    @Nullable
    private static Item item(LootEntryItem entry) {
        reflect();
        if (entryItemField == null) {
            return null;
        }
        try {
            return (Item) entryItemField.get(entry);
        } catch (IllegalAccessException e) {
            return null;
        }
    }

    @Nullable
    private static ResourceLocation table(LootEntryTable entry) {
        reflect();
        if (entryTableField == null) {
            return null;
        }
        try {
            return (ResourceLocation) entryTableField.get(entry);
        } catch (IllegalAccessException e) {
            return null;
        }
    }

    private static int weight(LootEntry entry) {
        reflect();
        if (entryWeightField == null) {
            return 1;
        }
        try {
            return entryWeightField.getInt(entry);
        } catch (IllegalAccessException e) {
            return 1;
        }
    }

    /**
     * For the {@code /dumploot} export: one row per entry of a loaded 1.12.2 table,
     * {@code {pool name, entry name, item/table id, weight}}.
     */
    public static List<String[]> dumpRows(LootTable lootTable) {
        List<String[]> rows = new ArrayList<String[]>();
        List<LootPool> pools = pools(lootTable);
        if (pools == null) {
            return rows;
        }
        for (LootPool pool : pools) {
            List<LootEntry> entries = entries(pool);
            if (entries == null) {
                continue;
            }
            for (LootEntry entry : entries) {
                String itemId;
                if (entry instanceof LootEntryItem) {
                    Item item = item((LootEntryItem) entry);
                    ResourceLocation key = item == null ? null : Item.REGISTRY.getNameForObject(item);
                    itemId = key == null ? "(item)" : key.toString();
                } else if (entry instanceof LootEntryTable) {
                    ResourceLocation target = table((LootEntryTable) entry);
                    itemId = target == null ? "-> ?" : "-> " + target;
                } else if (entry instanceof LootEntryEmpty) {
                    itemId = "(empty)";
                } else {
                    itemId = "(" + entry.getClass().getSimpleName() + ")";
                }
                String name = entry.getEntryName() == null ? "?" : entry.getEntryName();
                rows.add(new String[] {pool.getName(), name, itemId, String.valueOf(weight(entry))});
            }
        }
        return rows;
    }

    // ---------------------------------------------------------------------------------------------
    // The three serializers 1.12.2 lacks
    // ---------------------------------------------------------------------------------------------

    /** {@code minecraft:survives_explosion}: 1.12.2 has no explosion in a loot context, so it always passes. */
    public static final class SurvivesExplosion implements LootCondition {
        @Override
        public boolean testCondition(Random rand, LootContext context) {
            return true;
        }

        static final class Serializer extends LootCondition.Serializer<SurvivesExplosion> {
            Serializer() {
                super(new ResourceLocation("minecraft:survives_explosion"), SurvivesExplosion.class);
            }

            @Override
            public void serialize(JsonObject json, SurvivesExplosion value, JsonSerializationContext context) {
            }

            @Override
            public SurvivesExplosion deserialize(JsonObject json, JsonDeserializationContext context) {
                return new SurvivesExplosion();
            }
        }
    }

    /** {@code minecraft:set_name}: names the item. */
    public static final class SetName extends LootFunction {
        private final String name;

        SetName(LootCondition[] conditions, String name) {
            super(conditions);
            this.name = name;
        }

        @Override
        public ItemStack apply(ItemStack stack, Random rand, LootContext context) {
            if (!stack.isEmpty()) {
                stack.setStackDisplayName(this.name);
            }
            return stack;
        }

        static final class Serializer extends LootFunction.Serializer<SetName> {
            Serializer() {
                super(new ResourceLocation("minecraft:set_name"), SetName.class);
            }

            @Override
            public void serialize(JsonObject object, SetName function, JsonSerializationContext context) {
                object.addProperty("name", function.name);
            }

            @Override
            public SetName deserialize(JsonObject object, JsonDeserializationContext context, LootCondition[] conditions) {
                return new SetName(conditions, JsonUtils.getString(object, "name"));
            }
        }
    }

    /** {@code minecraft:set_potion}: sets the potion type of a potion or tipped arrow. */
    public static final class SetPotion extends LootFunction {
        private final PotionType potion;

        SetPotion(LootCondition[] conditions, PotionType potion) {
            super(conditions);
            this.potion = potion;
        }

        @Override
        public ItemStack apply(ItemStack stack, Random rand, LootContext context) {
            if (!stack.isEmpty()) {
                PotionUtils.addPotionToItemStack(stack, this.potion);
            }
            return stack;
        }

        static final class Serializer extends LootFunction.Serializer<SetPotion> {
            Serializer() {
                super(new ResourceLocation("minecraft:set_potion"), SetPotion.class);
            }

            @Override
            public void serialize(JsonObject object, SetPotion function, JsonSerializationContext context) {
                object.addProperty("id", PotionType.REGISTRY.getNameForObject(function.potion).toString());
            }

            @Override
            public SetPotion deserialize(JsonObject object, JsonDeserializationContext context, LootCondition[] conditions) {
                String id = JsonUtils.getString(object, "id");
                PotionType type = PotionType.getPotionTypeForName(id);
                if (type == null) {
                    throw new JsonParseException("Unknown potion type '" + id + "'");
                }
                return new SetPotion(conditions, type);
            }
        }
    }

    // ---------------------------------------------------------------------------------------------
    // The event hook
    // ---------------------------------------------------------------------------------------------

    /** Changes loaded 1.12.2 tables at the lowest priority, before Forge freezes their pools. */
    public static final class Listener {

        @SubscribeEvent(priority = EventPriority.LOWEST)
        public void onTableLoad(LootTableLoadEvent event) {
            if (!LegacyLootTweaks.hasEdits() || event.isCanceled()) {
                return;
            }
            LootTable table = event.getTable();
            if (table == null || table == LootTable.EMPTY_LOOT_TABLE) {
                return;
            }
            String id = event.getName().toString();
            if (ModernLoot.hasModernTable(id)) {
                return;
            }
            LegacyLootTweaks.apply(id, table);
        }
    }
}
