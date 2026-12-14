package com.canoestudio.retrofuturecore.structure;

import com.canoestudio.retrofuturecore.RetroFutureCore;
import com.canoestudio.retrofuturecore.locate.BiomeLocate;
import com.canoestudio.retrofuturecore.locate.StructureLocate;
import com.canoestudio.retrofuturecore.tag.TagEntry;
import com.canoestudio.retrofuturecore.tag.TagFiles;
import com.canoestudio.retrofuturecore.tag.Tags;

import com.google.gson.JsonElement;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

public final class DataTags {

    private static final Map<String, Set<String>> CACHE = new HashMap<String, Set<String>>();

    private DataTags() {
    }

    public static void clear() {
        synchronized (DataTags.class) {
            CACHE.clear();
        }
        Tags.filesChanged();
    }

    public static synchronized Set<String> members(String registry, String tag) {
        return Collections.unmodifiableSet(resolve(registry, StructureLocate.normalize(strip(tag)), new HashSet<String>()));
    }

    public static synchronized boolean exists(String registry, String tag) {
        String id = StructureLocate.normalize(strip(tag));
        if ("worldgen/biome".equals(registry) && !BiomeLocate.members(id).isEmpty()) {
            return true;
        }
        return DataPacks.exists(TagFiles.path(registry, id));
    }

    public static Set<String> biomes(JsonElement json) {
        Set<String> out = new LinkedHashSet<String>();
        if (json == null) {
            return out;
        }
        if (json.isJsonArray()) {
            for (JsonElement e : json.getAsJsonArray()) {
                out.addAll(biomes(e));
            }
            return out;
        }
        String s = json.getAsString();
        if (s.startsWith("#")) {
            Set<String> members = members("worldgen/biome", s);
            if (members.isEmpty() && !exists("worldgen/biome", s)) {
                RetroFutureCore.LOGGER.warn("Biome tag {} is in no file; what names it has no biomes.", s);
            }
            out.addAll(members);
        } else {
            out.add(StructureLocate.normalize(s));
        }
        return out;
    }

    private static String strip(String tag) {
        return tag.startsWith("#") ? tag.substring(1) : tag;
    }

    private static Set<String> resolve(String registry, String id, Set<String> visiting) {
        String key = registry + " " + id;
        Set<String> known = CACHE.get(key);
        if (known != null) {
            return known;
        }
        if (!visiting.add(key)) {
            RetroFutureCore.LOGGER.error("Tag #{} ({}) includes itself.", id, registry);
            return Collections.emptySet();
        }
        // The files merge as every tag's do (tag/TagFiles); an optional id 1.12.2 lacks is in no world, so harmless.
        List<String> entries = new ArrayList<String>();
        for (TagEntry e : TagFiles.entries(Collections.singletonList(registry), id, Collections.<TagEntry>emptyList())) {
            entries.add(e.toString());
        }
        Set<String> out = new LinkedHashSet<String>();
        for (String entry : entries) {
            if (entry.startsWith("#")) {
                out.addAll(resolve(registry, StructureLocate.normalize(entry.substring(1)), visiting));
            } else {
                out.add(StructureLocate.normalize(entry));
            }
        }
        if ("worldgen/biome".equals(registry)) {
            out.addAll(BiomeLocate.members(id));
        }
        visiting.remove(key);
        CACHE.put(key, out);
        return out;
    }
}
