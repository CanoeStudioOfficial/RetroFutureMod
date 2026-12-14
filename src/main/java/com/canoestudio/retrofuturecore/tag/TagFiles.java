package com.canoestudio.retrofuturecore.tag;

import com.canoestudio.retrofuturecore.RetroFutureCore;
import com.canoestudio.retrofuturecore.structure.DataPacks;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;

import net.minecraft.util.ResourceLocation;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;

public final class TagFiles {

    private static Map<String, Set<String>> existing;

    private TagFiles() {
    }

    public static synchronized void forget() {
        existing = null;
    }

    private static synchronized boolean listed(String folder, String path) {
        if (existing == null) {
            existing = new HashMap<String, Set<String>>();
        }
        Set<String> paths = existing.get(folder);
        if (paths == null) {
            paths = new HashSet<String>(DataPacks.list("tags/" + folder, ".json").values());
            existing.put(folder, paths);
        }
        return paths.contains(path);
    }

    public static String path(String folder, String id) {
        int colon = id.indexOf(':');
        return "data/" + id.substring(0, colon) + "/tags/" + folder + "/" + id.substring(colon + 1) + ".json";
    }

    public static List<TagEntry> entries(List<String> folders, String id, List<TagEntry> base) {
        return read(folders, id, base).entries;
    }

    public static final class Merged {
        public final List<TagEntry> entries = new ArrayList<TagEntry>();
        public boolean anyFile;
    }

    public static Merged read(List<String> folders, String id, List<TagEntry> base) {
        Merged merged = new Merged();
        List<TagEntry> out = merged.entries;
        out.addAll(base);
        for (String folder : folders) {
            String path = path(folder, id);
            if (!listed(folder, path)) {
                continue;
            }
            for (JsonElement file : DataPacks.jsonAll(path)) {
                merged.anyFile = true;
                if (!file.isJsonObject()) {
                    RetroFutureCore.LOGGER.error("Tag file {} is not a JSON object; it is left out.", path);
                    continue;
                }
                JsonObject o = file.getAsJsonObject();
                if (o.has("replace") && o.get("replace").getAsBoolean()) {
                    out.clear();
                }
                if (!o.has("values")) {
                    continue;
                }
                for (JsonElement v : o.getAsJsonArray("values")) {
                    try {
                        out.add(TagEntry.read(v, path));
                    } catch (RuntimeException e) {
                        RetroFutureCore.LOGGER.error("Tag file {}: entry {} cannot be read ({}); it is left out.", path, v, e.getMessage());
                    }
                }
            }
        }
        return merged;
    }

    public static Set<String> ids(List<String> folders) {
        Set<String> out = new TreeSet<String>();
        for (String folder : folders) {
            for (ResourceLocation id : DataPacks.list("tags/" + folder, ".json").keySet()) {
                out.add(id.toString());
            }
        }
        return out;
    }
}
