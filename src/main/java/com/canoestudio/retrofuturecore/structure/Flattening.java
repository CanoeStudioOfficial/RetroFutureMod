package com.canoestudio.retrofuturecore.structure;

import com.canoestudio.retrofuturecore.RetroFutureCore;

import java.io.BufferedReader;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

final class Flattening {

    static final class Entry {
        final Map<String, String> modern;
        final String legacyName;
        final List<Map<String, String>> legacy;

        Entry(Map<String, String> modern, String legacyName, List<Map<String, String>> legacy) {
            this.modern = modern;
            this.legacyName = legacyName;
            this.legacy = legacy;
        }
    }

    private static Map<String, List<Entry>> table;
    private static Map<String, Map<String, String>> defaults;

    private static final int DEFAULTS_DATA_VERSION = 2586;

    private Flattening() {
    }

    static List<Entry> entries(String modernName) {
        List<Entry> found = table().get(modernName);
        return found == null ? Collections.<Entry>emptyList() : found;
    }

    static Map<String, String> defaults(String modernName) {
        Map<String, String> found = defaults().get(modernName);
        return found == null ? Collections.<String, String>emptyMap() : found;
    }

    static Map<String, List<Entry>> all() {
        return Collections.unmodifiableMap(table());
    }

    static boolean has(String modernName) {
        return table().containsKey(modernName);
    }

    static String upgrade(String name, Map<String, String> props, int dataVersion) {
        if (dataVersion < 1802) {
            if ("minecraft:stone_slab".equals(name)) {
                name = "minecraft:smooth_stone_slab";
            } else if ("minecraft:sign".equals(name)) {
                name = "minecraft:oak_sign";
            } else if ("minecraft:wall_sign".equals(name)) {
                name = "minecraft:oak_wall_sign";
            }
        }
        if (dataVersion < 2679 && "minecraft:cauldron".equals(name)) {
            String level = props.get("level");
            if (level != null && !"0".equals(level)) {
                name = "minecraft:water_cauldron";
            }
        }
        if (dataVersion < 2680 && "minecraft:grass_path".equals(name)) {
            name = "minecraft:dirt_path";
        }
        if (dataVersion < 3692 && "minecraft:grass".equals(name)) {
            name = "minecraft:short_grass";
        }
        if (dataVersion < 4541 && "minecraft:chain".equals(name)) {
            name = "minecraft:iron_chain";
        }
        return name;
    }

    private static synchronized Map<String, List<Entry>> table() {
        if (table == null) {
            table = load();
        }
        return table;
    }

    private static synchronized Map<String, Map<String, String>> defaults() {
        if (defaults == null) {
            defaults = loadDefaults();
        }
        return defaults;
    }

    private static Map<String, Map<String, String>> loadDefaults() {
        Map<String, Map<String, String>> out = new HashMap<String, Map<String, String>>();
        String path = "/assets/" + RetroFutureCore.MOD_ID + "/structure/defaults.txt";
        InputStream in = Flattening.class.getResourceAsStream(path);
        if (in == null) {
            RetroFutureCore.LOGGER.error("The default block states {} are missing from the jar; a block a structure names "
                    + "without properties is read as its first Flattening entry.", path);
            return out;
        }
        try {
            BufferedReader reader = new BufferedReader(new InputStreamReader(in, StandardCharsets.UTF_8));
            String line;
            while ((line = reader.readLine()) != null) {
                if (line.isEmpty() || line.charAt(0) == '#') {
                    continue;
                }
                Map<String, String> props = new LinkedHashMap<String, String>();
                String name = upgrade(parse(line, props), props, DEFAULTS_DATA_VERSION);
                out.put(name, Collections.unmodifiableMap(props));
            }
            reader.close();
        } catch (Exception e) {
            RetroFutureCore.LOGGER.error("Could not read the default block states {}.", path, e);
        }
        return out;
    }

    private static Map<String, List<Entry>> load() {
        Map<String, List<Entry>> out = new HashMap<String, List<Entry>>();
        String path = "/assets/" + RetroFutureCore.MOD_ID + "/structure/flattening.txt";
        InputStream in = Flattening.class.getResourceAsStream(path);
        if (in == null) {
            RetroFutureCore.LOGGER.error("The Flattening table {} is missing from the jar; modern structures will be built "
                    + "only from blocks other mods name.", path);
            return out;
        }
        try {
            BufferedReader reader = new BufferedReader(new InputStreamReader(in, StandardCharsets.UTF_8));
            String line;
            while ((line = reader.readLine()) != null) {
                if (line.isEmpty() || line.charAt(0) == '#') {
                    continue;
                }
                String[] cells = line.split("\t");
                Map<String, String> modernProps = new LinkedHashMap<String, String>();
                String modernName = parse(cells[0], modernProps);
                // The table is 1.13.2's; give it today's names, as templates get.
                modernName = upgrade(modernName, modernProps, 0);
                String legacyName = null;
                List<Map<String, String>> legacy = new ArrayList<Map<String, String>>();
                for (int i = 1; i < cells.length; i++) {
                    Map<String, String> props = new LinkedHashMap<String, String>();
                    String name = parse(cells[i], props);
                    if (legacyName == null) {
                        legacyName = name;
                    }
                    if (name.equals(legacyName)) {
                        legacy.add(props);
                    }
                }
                if (legacyName == null || modernName.startsWith("%")) {
                    // Mojang's placeholder for states whose 1.13 block came from a tile entity (skulls).
                    continue;
                }
                List<Entry> list = out.get(modernName);
                if (list == null) {
                    list = new ArrayList<Entry>(1);
                    out.put(modernName, list);
                }
                list.add(new Entry(modernProps, legacyName, legacy));
            }
            reader.close();
        } catch (Exception e) {
            RetroFutureCore.LOGGER.error("Could not read the Flattening table {}.", path, e);
        }
        return out;
    }

    static String parse(String text, Map<String, String> props) {
        int open = text.indexOf('[');
        if (open < 0) {
            return text;
        }
        String inner = text.substring(open + 1, text.length() - 1);
        if (!inner.isEmpty()) {
            for (String pair : inner.split(",")) {
                int eq = pair.indexOf('=');
                if (eq > 0) {
                    props.put(pair.substring(0, eq).trim(), pair.substring(eq + 1).trim());
                }
            }
        }
        return text.substring(0, open);
    }
}
