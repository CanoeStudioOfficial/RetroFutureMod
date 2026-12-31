package com.canoestudio.retrofuturetrickytrials.trial;

import com.canoestudio.retrofuturetrickytrials.RetroFutureTrickyTrials;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;

import net.minecraft.util.ResourceLocation;

import java.io.File;
import java.io.FileInputStream;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Map;

/**
 * At each server start: forgets the trial files read so far (so a pack's edits apply on the next world load), reads
 * {@code chambers.json} again, and checks every file a pack put in {@code config/retrofuturetrickytrials/trials/}. Each
 * problem is one log line naming the file and the field. Nothing here stops the game: a spawner whose config is broken
 * uses the default (which spawns nothing), a loot entry whose item is missing is left out.
 */
public final class TrialDataCheck {

    private static final List<String> CONFIG_KEYS = Arrays.asList("spawn_range", "total_mobs", "simultaneous_mobs",
            "total_mobs_added_per_player", "simultaneous_mobs_added_per_player", "ticks_between_spawn", "spawn_potentials",
            "loot_tables_to_eject", "items_to_drop_when_ominous");
    private static final List<String> SLOTS = Arrays.asList("mainhand", "offhand", "head", "chest", "legs", "feet", "body");

    private static List<String> last = Collections.emptyList();
    private static int files;

    private TrialDataCheck() {
    }

    /** Server start (before any world loads). */
    public static synchronized List<String> run() {
        TrialData.reload();
        List<String> problems = new ArrayList<String>();
        files = 0;
        File dir = TrialData.folder();
        if (dir != null && dir.isDirectory()) {
            File[] namespaces = dir.listFiles();
            for (File ns : namespaces == null ? new File[0] : namespaces) {
                if (!ns.isDirectory()) {
                    continue;
                }
                walk(new File(ns, "trial_spawner"), ns.getName(), "", true, problems);
                walk(new File(ns, "loot_table"), ns.getName(), "", false, problems);
            }
        }
        ChamberRules.reload(problems);
        int[] rules = ChamberRules.counts();
        for (String p : problems) {
            RetroFutureTrickyTrials.LOGGER.error("Trial data: {}", p);
        }
        if (files > 0 || rules[0] + rules[1] > 0 || !problems.isEmpty()) {
            RetroFutureTrickyTrials.LOGGER.info("Trial data: {} pack file(s), {} spawner rule(s), {} vault rule(s), {} problem(s)", files, rules[0],
                    rules[1], problems.size());
        }
        last = Collections.unmodifiableList(problems);
        return last;
    }

    /** @return the problems the last {@link #run} found */
    public static synchronized List<String> problems() {
        return last;
    }

    private static void walk(File dir, String namespace, String prefix, boolean configs, List<String> problems) {
        File[] list = dir.listFiles();
        if (list == null) {
            return;
        }
        Arrays.sort(list);
        for (File f : list) {
            if (f.isDirectory()) {
                walk(f, namespace, prefix + f.getName() + "/", configs, problems);
            } else if (f.getName().endsWith(".json")) {
                files++;
                String path = prefix + f.getName().substring(0, f.getName().length() - 5);
                String where = "config/" + TrialData.FOLDER + "/" + namespace + "/" + (configs ? "trial_spawner/" : "loot_table/") + path + ".json";
                String id;
                try {
                    id = new ResourceLocation(namespace, path).toString();
                } catch (RuntimeException e) {
                    problems.add(where + ": not a valid name (lowercase letters, digits, _ - . / only)");
                    continue;
                }
                JsonElement json;
                try {
                    json = TrialData.parse(new FileInputStream(f));
                } catch (Exception e) {
                    problems.add(where + ": not valid JSON (" + ChamberRules.cause(e) + ")");
                    continue;
                }
                if (json == null || !json.isJsonObject()) {
                    problems.add(where + ": not a JSON object");
                    continue;
                }
                try {
                    if (configs) {
                        config(where, id, json.getAsJsonObject(), problems);
                    } else {
                        lootTable(where, json.getAsJsonObject(), problems, 0);
                    }
                } catch (RuntimeException e) {
                    problems.add(where + ": " + ChamberRules.cause(e));
                }
            }
        }
    }

    // ------------------------------------------------------------------------------------------
    // Spawner configs
    // ------------------------------------------------------------------------------------------

    static void config(String where, String id, JsonObject json, List<String> problems) {
        for (Map.Entry<String, JsonElement> e : json.entrySet()) {
            if (!CONFIG_KEYS.contains(e.getKey())) {
                problems.add(where + ": unknown field \"" + e.getKey() + "\" (ignored)");
            }
        }
        for (String n : new String[] {"spawn_range", "total_mobs", "simultaneous_mobs", "total_mobs_added_per_player",
                "simultaneous_mobs_added_per_player", "ticks_between_spawn"}) {
            if (json.has(n) && !(json.get(n).isJsonPrimitive() && json.get(n).getAsJsonPrimitive().isNumber())) {
                problems.add(where + ": \"" + n + "\" must be a number");
            }
        }
        if (json.has("spawn_potentials")) {
            JsonArray list = json.getAsJsonArray("spawn_potentials");
            if (list.size() == 0) {
                problems.add(where + ": \"spawn_potentials\" is empty: the spawner spawns nothing");
            }
            for (int i = 0; i < list.size(); i++) {
                String at = where + ": spawn_potentials[" + i + "]";
                JsonObject o = list.get(i).getAsJsonObject();
                if (!o.has("data") || !o.get("data").isJsonObject()) {
                    problems.add(at + ": needs \"data\": {\"entity\": {\"id\": ...}}");
                    continue;
                }
                spawnData(at + ".data", o.getAsJsonObject("data"), problems);
            }
        } else {
            problems.add(where + ": no \"spawn_potentials\": the spawner spawns nothing");
        }
        if (json.has("loot_tables_to_eject")) {
            JsonArray list = json.getAsJsonArray("loot_tables_to_eject");
            for (int i = 0; i < list.size(); i++) {
                JsonObject o = list.get(i).getAsJsonObject();
                table(where + ": loot_tables_to_eject[" + i + "]", o.get("data").getAsString(), problems);
            }
        }
        if (json.has("items_to_drop_when_ominous")) {
            table(where + ": items_to_drop_when_ominous", json.get("items_to_drop_when_ominous").getAsString(), problems);
        }
        // Whatever the checks above missed, the reader itself finds.
        new SpawnerConfig(json, id);
    }

    private static void spawnData(String at, JsonObject data, List<String> problems) {
        JsonObject entity = data.has("entity") ? data.getAsJsonObject("entity") : null;
        if (entity == null || !entity.has("id")) {
            problems.add(at + ": entity has no \"id\": nothing spawns from this entry");
        } else {
            String id = entity.get("id").getAsString();
            if (ModernIds.entity(id) == null) {
                problems.add(at + ": entity " + id + " is not in this game (a mod not installed?): nothing spawns from this entry");
            }
            try {
                Json.toNbt(entity);
            } catch (RuntimeException e) {
                problems.add(at + ": entity data is not valid NBT (" + ChamberRules.cause(e) + ")");
            }
        }
        if (data.has("equipment")) {
            JsonElement eq = data.get("equipment");
            if (eq.isJsonPrimitive()) {
                table(at + ".equipment", eq.getAsString(), problems);
            } else {
                JsonObject o = eq.getAsJsonObject();
                if (!o.has("loot_table")) {
                    problems.add(at + ".equipment: needs \"loot_table\"");
                } else {
                    table(at + ".equipment.loot_table", o.get("loot_table").getAsString(), problems);
                }
                JsonElement chances = o.get("slot_drop_chances");
                if (chances != null && chances.isJsonObject()) {
                    for (Map.Entry<String, JsonElement> e : chances.getAsJsonObject().entrySet()) {
                        if (!SLOTS.contains(e.getKey())) {
                            problems.add(at + ".equipment.slot_drop_chances: unknown slot \"" + e.getKey() + "\" (mainhand, offhand, head, chest, legs, feet)");
                        }
                    }
                }
            }
        }
    }

    // ------------------------------------------------------------------------------------------
    // Loot tables
    // ------------------------------------------------------------------------------------------

    /** Reports a loot table name that neither a trial file nor any jar's 1.12.2 loot tables have. */
    static void table(String at, String name, List<String> problems) {
        ResourceLocation rl;
        try {
            rl = new ResourceLocation(name);
        } catch (RuntimeException e) {
            problems.add(at + ": " + name + " is not a valid name");
            return;
        }
        if (TrialData.packFile("loot_table", rl) != null || TrialData.builtIn("loot_table", rl) || oldTable(rl)) {
            return;
        }
        problems.add(at + ": loot table " + rl + " not found (no trials/" + rl.getNamespace() + "/loot_table/" + rl.getPath()
                + ".json, and no mod has it as a 1.12.2 table); it gives nothing unless the world has it");
    }

    /** @return true when some jar has it as 1.12.2's {@code assets/<namespace>/loot_tables/<path>.json} */
    private static boolean oldTable(ResourceLocation rl) {
        return TrialDataCheck.class.getResource("/assets/" + rl.getNamespace() + "/loot_tables/" + rl.getPath() + ".json") != null;
    }

    static void lootTable(String where, JsonObject table, List<String> problems, int depth) {
        if (!table.has("pools")) {
            problems.add(where + ": no \"pools\": the table gives nothing");
            return;
        }
        JsonArray pools = table.getAsJsonArray("pools");
        for (int p = 0; p < pools.size(); p++) {
            JsonObject pool = pools.get(p).getAsJsonObject();
            String at = where + ": pools[" + p + "]";
            conditions(at, pool, problems);
            if (!pool.has("entries")) {
                problems.add(at + ": no \"entries\"");
                continue;
            }
            JsonArray entries = pool.getAsJsonArray("entries");
            for (int e = 0; e < entries.size(); e++) {
                entry(at + ".entries[" + e + "]", entries.get(e).getAsJsonObject(), problems, depth);
            }
        }
    }

    private static void entry(String at, JsonObject entry, List<String> problems, int depth) {
        String type = ModernLoot.string(entry, "type", "minecraft:item");
        String bare = type.substring(type.indexOf(':') + 1);
        conditions(at, entry, problems);
        if ("item".equals(bare)) {
            String name = ModernLoot.string(entry, "name", "");
            if (name.isEmpty()) {
                problems.add(at + ": item entry has no \"name\"");
            } else if (ModernIds.stack(name) == null) {
                problems.add(at + ": item " + name + " is not in this game; the entry is left out");
            }
        } else if ("loot_table".equals(bare)) {
            JsonElement value = entry.has("value") ? entry.get("value") : entry.get("name");
            if (value == null) {
                problems.add(at + ": loot_table entry has no \"value\"");
            } else if (value.isJsonObject()) {
                if (depth < 8) {
                    lootTable(at + ".value", value.getAsJsonObject(), problems, depth + 1);
                }
            } else {
                table(at, value.getAsString(), problems);
            }
        } else if (!"empty".equals(bare) && !"tag".equals(bare) && !"alternatives".equals(bare) && !"group".equals(bare)
                && !"sequence".equals(bare)) {
            problems.add(at + ": entry type " + type + " is not supported; it gives nothing");
        }
        if (entry.has("functions")) {
            for (JsonElement f : entry.getAsJsonArray("functions")) {
                String fn = ModernLoot.string(f.getAsJsonObject(), "function", "");
                String name = fn.substring(fn.indexOf(':') + 1);
                if (!com.canoestudio.retrofuturecore.loot.ModernLoot.readsFunction(name)) {
                    problems.add(at + ": function " + fn + " is not supported here; it is skipped");
                }
                conditions(at + " function " + fn, f.getAsJsonObject(), problems);
            }
        }
    }

    private static void conditions(String at, JsonObject holder, List<String> problems) {
        // RetroFutureCore reads conditions, and names once in the log any it does not.
    }
}
