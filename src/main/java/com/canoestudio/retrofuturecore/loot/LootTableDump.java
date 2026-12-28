package com.canoestudio.retrofuturecore.loot;

import com.canoestudio.retrofuturecore.RetroFutureCore;
import com.canoestudio.retrofuturecore.datapack.dump.Dumps;
import com.canoestudio.retrofuturecore.structure.DataPacks;
import com.canoestudio.retrofuturecore.structure.WorldFiles;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;

import net.minecraft.server.MinecraftServer;
import net.minecraft.util.ResourceLocation;
import net.minecraft.world.storage.loot.LootTable;
import net.minecraftforge.event.LootTableLoadEvent;
import net.minecraftforge.fml.common.eventhandler.EventPriority;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;

import javax.annotation.Nullable;
import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.OutputStreamWriter;
import java.io.Writer;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Enumeration;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;
import java.util.concurrent.ConcurrentHashMap;
import java.util.zip.ZipEntry;
import java.util.zip.ZipFile;

/**
 * Loot table data export, ported from LootTableTweaker's {@code /dumploot}: every table as a markdown table of
 * {@code Pool Name | Entry Name | Item ID | Weight}. Covers both kinds of table RetroFuture rolls:
 *
 * <ul>
 * <li>modern JSON tables are expanded from their JSON, containers ({@code alternatives}, {@code group},
 * {@code sequence}) included: a data pack's / a mod source's / a script's {@code newTable} table through
 * {@link ModernLoot#tableJson(String)} (script tweaks applied), and any other {@code loot_table} JSON in a mod jar
 * or pack read straight from its file;</li>
 * <li>1.12.2's own tables are read from the {@link LootTable} captured at {@link LootTableLoadEvent}, with their
 * {@code LootEntryItem} / {@code LootEntryTable} / {@code LootEntryEmpty} entries.</li>
 * </ul>
 *
 * The command {@code /dumploot [table id]} writes the lines to the server log and to
 * {@code <game>/retrofuturecore/dumps/dumploot.txt} (or {@code dumploot-<table>.txt} for one table).
 *
 * @since 2.0.0
 */
public final class LootTableDump {

    private static final String[] HEADERS = {"Pool Name", "Entry Name", "Item ID", "Weight"};

    /** The 1.12.2 tables the game loaded, by id, for dumping after scripts changed them. */
    private static final Map<String, LootTable> LOADED = new ConcurrentHashMap<String, LootTable>();

    private LootTableDump() {
    }

    /** Keeps every loaded 1.12.2 table so {@code /dumploot} can export it. Registered by {@link LootModifiers#init()}. */
    public static final class Capture {

        @SubscribeEvent(priority = EventPriority.LOWEST)
        public void onTableLoad(LootTableLoadEvent event) {
            if (event.isCanceled()) {
                return;
            }
            LootTable table = event.getTable();
            if (table == null || table == LootTable.EMPTY_LOOT_TABLE) {
                return;
            }
            LOADED.put(LootTableTweaks.normalize(event.getName().toString()), table);
        }
    }

    /** Forgets the tables of the world that closed. Called from Core's {@code FMLServerStoppedEvent} handler. */
    public static void clear() {
        LOADED.clear();
    }

    /** What one export produced. */
    public static final class Result {
        public final List<String> lines;
        public final int tables;

        Result(List<String> lines, int tables) {
            this.lines = lines;
            this.tables = tables;
        }
    }

    /** @return every id that has a modern table or a loaded 1.12.2 table, sorted */
    public static List<String> tableIds(@Nullable MinecraftServer server) {
        Set<String> candidates = new TreeSet<String>();
        candidates.addAll(LOADED.keySet());
        candidates.addAll(LootTableTweaks.createdIds());
        for (String folder : new String[] {"loot_table", "loot_tables"}) {
            try {
                for (ResourceLocation id : DataPacks.list(folder, ".json").keySet()) {
                    candidates.add(id.toString());
                }
                for (ResourceLocation id : WorldFiles.list(folder, ".json").keySet()) {
                    candidates.add(id.toString());
                }
            } catch (RuntimeException e) {
                RetroFutureCore.LOGGER.debug("Could not list {} tables for the dump: {}", folder, e.toString());
            }
        }
        // 1.12.2 mods keep their tables in assets/<ns>/loot_tables/, and many (village chests, trial chambers) are
        // only loaded when a structure first asks for them; list the files so the dump covers those too.
        collectLegacyIds(candidates);
        // Every candidate is a real table file (in a pack, in a mod jar or in the world), a created table or a
        // 1.12.2 table the game loaded; no further filtering, so mod jar tables RetroFuture does not roll are included.
        return new ArrayList<String>(candidates);
    }

    /** Adds the ids of every 1.12.2 table file: {@code assets/<ns>/loot_tables/**.json} in the mods and class path. */
    private static void collectLegacyIds(Set<String> out) {
        for (File root : DataPacks.sourceRoots()) {
            try {
                if (root.isDirectory()) {
                    File[] domains = new File(root, "assets").listFiles();
                    if (domains == null) {
                        continue;
                    }
                    for (File domain : domains) {
                        if (!domain.isDirectory()) {
                            continue;
                        }
                        for (String folder : new String[] {"loot_tables", "loot_table"}) {
                            File dir = new File(domain, folder);
                            if (dir.isDirectory()) {
                                walkLegacy(dir, domain.getName(), "", out);
                            }
                        }
                    }
                } else if (root.isFile()) {
                    ZipFile zip = new ZipFile(root);
                    try {
                        Enumeration<? extends ZipEntry> entries = zip.entries();
                        while (entries.hasMoreElements()) {
                            String name = entries.nextElement().getName();
                            if (!name.startsWith("assets/") || !name.endsWith(".json")) {
                                continue;
                            }
                            String[] parts = name.split("/");
                            if (parts.length < 5 || !("loot_tables".equals(parts[2]) || "loot_table".equals(parts[2]))) {
                                continue;
                            }
                            StringBuilder path = new StringBuilder();
                            for (int i = 3; i < parts.length; i++) {
                                if (i > 3) {
                                    path.append('/');
                                }
                                path.append(parts[i]);
                            }
                            String table = path.substring(0, path.length() - ".json".length());
                            if (!table.isEmpty()) {
                                out.add(parts[1] + ":" + table);
                            }
                        }
                    } finally {
                        zip.close();
                    }
                }
            } catch (IOException | RuntimeException e) {
                RetroFutureCore.LOGGER.debug("Could not look through {} for 1.12.2 loot tables: {}", root, e.toString());
            }
        }
    }

    private static void walkLegacy(File dir, String namespace, String prefix, Set<String> out) {
        File[] children = dir.listFiles();
        if (children == null) {
            return;
        }
        for (File child : children) {
            if (child.isDirectory()) {
                walkLegacy(child, namespace, prefix + child.getName() + "/", out);
            } else if (child.getName().endsWith(".json")) {
                String name = child.getName().substring(0, child.getName().length() - ".json".length());
                if (!name.isEmpty()) {
                    out.add(namespace + ":" + prefix + name);
                }
            }
        }
    }

    /** Builds the export lines for every table, or for one table id when {@code filter} is given. */
    public static Result dump(@Nullable MinecraftServer server, @Nullable String filter) {
        List<String> lines = new ArrayList<String>();
        List<String> ids = filter != null
                ? Collections.singletonList(LootTableTweaks.normalize(filter))
                : tableIds(server);
        int tables = 0;
        for (String id : ids) {
            JsonObject json = null;
            try {
                json = ModernLoot.tableJson(id);
            } catch (RuntimeException e) {
                RetroFutureCore.LOGGER.debug("Could not read modern loot table {} for the dump: {}", id, e.toString());
            }
            if (json == null && !LOADED.containsKey(id)) {
                // Not a table RetroFuture rolls (for example a mod jar's own data/<ns>/loot_table file): dump its JSON.
                try {
                    json = rawJson(id);
                } catch (RuntimeException e) {
                    RetroFutureCore.LOGGER.debug("Could not read raw loot table {} for the dump: {}", id, e.toString());
                }
            }
            List<String[]> rows = new ArrayList<String[]>();
            if (json != null) {
                modernRows(json, rows);
            } else {
                LootTable legacy = loadedTable(server, id);
                if (legacy == null || legacy == LootTable.EMPTY_LOOT_TABLE) {
                    if (filter != null) {
                        lines.add("No modern or loaded 1.12.2 loot table '" + id + "' was found.");
                    }
                    continue;
                }
                rows.addAll(LegacyLootTweaks.dumpRows(legacy));
            }
            tables++;
            lines.add("## " + id);
            if (rows.isEmpty()) {
                lines.add("No entries for this table!");
            } else {
                lines.addAll(markdown(rows));
            }
            lines.add("");
        }
        return new Result(lines, tables);
    }

    /** Writes the lines to {@code <game>/retrofuturecore/dumps/dumploot.txt} (or a per-table file). */
    public static File write(@Nullable String filter, List<String> lines) throws IOException {
        File dir = Dumps.folder();
        if (!dir.isDirectory() && !dir.mkdirs()) {
            throw new IOException("could not make " + dir);
        }
        String name = "dumploot.txt";
        if (filter != null) {
            name = "dumploot-" + LootTableTweaks.normalize(filter).replaceAll("[^a-z0-9_.-]", "_") + ".txt";
        }
        File file = new File(dir, name);
        try (Writer w = new OutputStreamWriter(new FileOutputStream(file), StandardCharsets.UTF_8)) {
            for (String line : lines) {
                w.write(line);
                w.write('\n');
            }
        }
        return file;
    }

    /**
     * The modern JSON of a table RetroFuture does not roll, read straight from its file: a pack's copy wins over a
     * mod jar's copy. Script tweaks are not applied, since the game never rolls such a table through
     * {@link ModernLoot}.
     */
    @Nullable
    private static JsonObject rawJson(String id) {
        String normalized = LootTableTweaks.normalize(id);
        int colon = normalized.indexOf(':');
        if (colon <= 0 || colon >= normalized.length() - 1) {
            return null;
        }
        String namespace = normalized.substring(0, colon);
        String path = normalized.substring(colon + 1);
        for (String folder : new String[] {"loot_table", "loot_tables"}) {
            List<DataPacks.Sourced> copies = DataPacks.jsonAllSourced("data/" + namespace + "/" + folder + "/" + path + ".json");
            JsonObject jar = null;
            for (int i = copies.size() - 1; i >= 0; i--) {
                DataPacks.Sourced copy = copies.get(i);
                if (copy.json == null || !copy.json.isJsonObject()) {
                    continue;
                }
                if (copy.format != null) {
                    return copy.json.getAsJsonObject();
                }
                jar = copy.json.getAsJsonObject();
            }
            if (jar != null) {
                return jar;
            }
        }
        return null;
    }

    @Nullable
    private static LootTable loadedTable(@Nullable MinecraftServer server, String id) {
        LootTable table = LOADED.get(id);
        if (table != null) {
            return table;
        }
        if (server != null && server.worlds != null && server.worlds.length > 0 && server.worlds[0] != null) {
            try {
                return server.worlds[0].getLootTableManager().getLootTableFromLocation(new ResourceLocation(id));
            } catch (RuntimeException ignored) {
                // not a valid id or no manager yet
            }
        }
        return null;
    }

    private static void modernRows(JsonObject json, List<String[]> rows) {
        if (!json.has("pools") || !json.get("pools").isJsonArray()) {
            return;
        }
        JsonArray pools = json.getAsJsonArray("pools");
        for (int i = 0; i < pools.size(); i++) {
            if (!pools.get(i).isJsonObject()) {
                continue;
            }
            JsonObject pool = pools.get(i).getAsJsonObject();
            String poolName = poolName(pool, i);
            if (pool.has("entries") && pool.get("entries").isJsonArray()) {
                modernEntries(poolName, pool.getAsJsonArray("entries"), rows);
            }
        }
    }

    private static void modernEntries(String pool, JsonArray entries, List<String[]> rows) {
        for (JsonElement el : entries) {
            if (!el.isJsonObject()) {
                continue;
            }
            JsonObject entry = el.getAsJsonObject();
            if (entry.has("children") && entry.get("children").isJsonArray()) {
                modernEntries(pool, entry.getAsJsonArray("children"), rows);
                continue;
            }
            String type = string(entry, "type", "item");
            String entryName = string(entry, "entry_name", null);
            String itemId;
            String normalized = LootTableTweaks.normalize(type);
            if ("minecraft:item".equals(normalized)) {
                String name = string(entry, "name", "?");
                itemId = name;
                if (entryName == null) {
                    entryName = name;
                }
            } else if ("minecraft:tag".equals(normalized)) {
                String name = string(entry, "name", "?");
                itemId = "#" + name;
                if (entryName == null) {
                    entryName = name;
                }
            } else if ("minecraft:loot_table".equals(normalized)) {
                String target = entry.has("value") ? string(entry, "value", "?") : string(entry, "name", "?");
                itemId = "-> " + target;
                if (entryName == null) {
                    entryName = target;
                }
            } else if ("minecraft:empty".equals(normalized)) {
                itemId = "(empty)";
                if (entryName == null) {
                    entryName = "empty";
                }
            } else {
                itemId = "(" + type + ")";
                if (entryName == null) {
                    entryName = type;
                }
            }
            int weight = 1;
            if (entry.has("weight") && entry.get("weight").isJsonPrimitive()) {
                try {
                    weight = entry.get("weight").getAsInt();
                } catch (RuntimeException ignored) {
                    // not a number
                }
            }
            rows.add(new String[] {pool, entryName, itemId, String.valueOf(weight)});
        }
    }

    private static String poolName(JsonObject pool, int index) {
        if (pool.has("name") && pool.get("name").isJsonPrimitive() && pool.get("name").getAsJsonPrimitive().isString()) {
            return pool.get("name").getAsString();
        }
        return index == 0 ? "main" : "pool" + index;
    }

    @Nullable
    private static String string(JsonObject object, String key, @Nullable String fallback) {
        if (object.has(key) && object.get(key).isJsonPrimitive()) {
            return object.get(key).getAsString();
        }
        return fallback;
    }

    private static List<String> markdown(List<String[]> rows) {
        int[] widths = new int[HEADERS.length];
        for (int c = 0; c < HEADERS.length; c++) {
            widths[c] = HEADERS[c].length();
        }
        for (String[] row : rows) {
            for (int c = 0; c < widths.length && c < row.length; c++) {
                widths[c] = Math.max(widths[c], row[c] == null ? 0 : row[c].length());
            }
        }
        List<String> out = new ArrayList<String>();
        out.add(row(HEADERS, widths));
        StringBuilder separator = new StringBuilder("|");
        for (int width : widths) {
            separator.append('-');
            for (int i = 0; i < width + 2; i++) {
                separator.append('-');
            }
            separator.append("|");
        }
        out.add(separator.toString());
        for (String[] line : rows) {
            out.add(row(line, widths));
        }
        return out;
    }

    private static String row(String[] cells, int[] widths) {
        StringBuilder sb = new StringBuilder("|");
        for (int c = 0; c < widths.length; c++) {
            String value = c < cells.length && cells[c] != null ? cells[c] : "";
            sb.append(' ').append(value);
            for (int i = value.length(); i < widths[c]; i++) {
                sb.append(' ');
            }
            sb.append(" |");
        }
        return sb.toString();
    }
}
