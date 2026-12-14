package com.canoestudio.retrofuturecore.structure;

import com.canoestudio.retrofuturecore.RetroFutureCore;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import net.minecraft.util.ResourceLocation;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;

import javax.annotation.Nullable;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.Set;

public final class JigsawPools {

    public static final ResourceLocation EMPTY = new ResourceLocation("minecraft", "empty");

    private static final List<String> SOURCES = new ArrayList<String>();
    private static final Map<ResourceLocation, Pool> POOLS = new HashMap<ResourceLocation, Pool>();
    private static final Set<ResourceLocation> MISSING = new HashSet<ResourceLocation>();
    private static final Map<ResourceLocation, ModernProcessors.ProcessorList> LISTS = new HashMap<ResourceLocation, ModernProcessors.ProcessorList>();
    private static final Map<ResourceLocation, ResourceLocation> TEMPLATES = new HashMap<ResourceLocation, ResourceLocation>();
    private static final Map<String, FeaturePlacer> FEATURES = new HashMap<String, FeaturePlacer>();
    private static final Set<String> REPORTED = Collections.synchronizedSet(new HashSet<String>());

    @FunctionalInterface
    public interface FeaturePlacer {
        void place(World world, BlockPos pos, Random random, JsonElement feature);
    }

    private JigsawPools() {
    }

    public static synchronized void source(String modId) {
        if (!SOURCES.contains(modId)) {
            SOURCES.add(modId);
            POOLS.clear();
            MISSING.clear();
            LISTS.clear();
            TEMPLATES.clear();
        }
    }

    public static synchronized void feature(String idOrType, FeaturePlacer placer) {
        FEATURES.put(ModernPalette.full(idOrType), placer);
    }

    @Nullable
    public static synchronized FeaturePlacer placer(String idOrType) {
        return FEATURES.get(ModernPalette.full(idOrType));
    }

    @Nullable
    static synchronized FeaturePlacer featurePlacer(JsonElement feature) {
        String key = feature.isJsonPrimitive() ? feature.getAsString()
                : feature.isJsonObject() && feature.getAsJsonObject().has("type") ? feature.getAsJsonObject().get("type").getAsString() : "";
        FeaturePlacer placer = FEATURES.get(ModernPalette.full(key));
        if (placer == null && REPORTED.add(key)) {
            RetroFutureCore.LOGGER.warn("Nothing places jigsaw feature {}; those elements are left empty.", key);
        }
        return placer;
    }

    // ---- pools

    public static final class Pool {
        final ResourceLocation name;
        final ResourceLocation fallback;
        final List<JigsawElement> templates;
        private int maxSize = Integer.MIN_VALUE;

        Pool(ResourceLocation name, ResourceLocation fallback, List<JigsawElement> templates) {
            this.name = name;
            this.fallback = fallback;
            this.templates = templates;
        }

        public ResourceLocation name() {
            return this.name;
        }

        public ResourceLocation fallback() {
            return this.fallback;
        }

        public int size() {
            return this.templates.size();
        }

        public List<JigsawElement> elements() {
            return Collections.unmodifiableList(this.templates);
        }

        public JigsawElement random(Random random) {
            return this.templates.get(random.nextInt(this.templates.size()));
        }

        public List<JigsawElement> shuffled(Random random) {
            JigsawElement[] a = this.templates.toArray(new JigsawElement[0]);
            for (int i = a.length; i-- != 0; ) {
                int p = random.nextInt(i + 1);
                JigsawElement t = a[i];
                a[i] = a[p];
                a[p] = t;
            }
            List<JigsawElement> out = new ArrayList<JigsawElement>(a.length);
            Collections.addAll(out, a);
            return out;
        }

        public int maxSize() {
            if (this.maxSize == Integer.MIN_VALUE) {
                int max = 0;
                for (JigsawElement e : this.templates) {
                    max = Math.max(max, e.ySpan());
                }
                this.maxSize = max;
            }
            return this.maxSize;
        }
    }

    @Nullable
    public static Pool pool(ResourceLocation id) {
        synchronized (JigsawPools.class) {
            Pool known = POOLS.get(id);
            if (known != null || MISSING.contains(id)) {
                return known;
            }
        }
        Pool pool;
        if (EMPTY.equals(id)) {
            pool = new Pool(EMPTY, EMPTY, Collections.<JigsawElement>emptyList());
        } else {
            JsonObject json = read("worldgen/template_pool", id, ".json");
            if (json == null) {
                // A world data pack's pool, for a jigsaw block's Generate (since 1.4.5).
                json = readWorld("worldgen/template_pool", id, ".json");
            }
            pool = json == null ? null : parsePool(id, json);
        }
        synchronized (JigsawPools.class) {
            if (pool == null) {
                MISSING.add(id);
            } else {
                POOLS.put(id, pool);
            }
        }
        return pool;
    }

    private static Pool parsePool(ResourceLocation id, JsonObject json) {
        ResourceLocation fallback = json.has("fallback") ? new ResourceLocation(json.get("fallback").getAsString()) : EMPTY;
        List<JigsawElement> templates = new ArrayList<JigsawElement>();
        JsonArray elements = json.has("elements") ? json.getAsJsonArray("elements") : new JsonArray();
        for (JsonElement e : elements) {
            JsonObject entry = e.getAsJsonObject();
            int weight = entry.has("weight") ? entry.get("weight").getAsInt() : 1;
            JigsawElement element;
            try {
                element = element(entry.getAsJsonObject("element"));
            } catch (RuntimeException ex) {
                RetroFutureCore.LOGGER.error("Pool {} has an element that could not be read: {}", id, entry, ex);
                continue;
            }
            for (int i = 0; i < weight; i++) {
                templates.add(element);
            }
        }
        return new Pool(id, fallback, templates);
    }

    public static JigsawElement element(JsonObject json) {
        String type = ModernPalette.full(json.has("element_type") ? json.get("element_type").getAsString() : "minecraft:single_pool_element");
        String projection = json.has("projection") ? json.get("projection").getAsString() : "rigid";
        switch (type) {
            case "minecraft:single_pool_element":
            case "minecraft:legacy_single_pool_element":
                return new JigsawElement.Single(json, projection, new ResourceLocation(json.get("location").getAsString()),
                        ModernProcessors.parse(json.get("processors")), type.equals("minecraft:legacy_single_pool_element"));
            case "minecraft:list_pool_element": {
                List<JigsawElement> list = new ArrayList<JigsawElement>();
                for (JsonElement e : json.getAsJsonArray("elements")) {
                    JsonObject o = e.getAsJsonObject();
                    // Today's ListPoolElement gives its projection to every element.
                    o.addProperty("projection", projection);
                    list.add(element(o));
                }
                if (list.isEmpty()) {
                    throw new IllegalArgumentException("Elements are empty");
                }
                return new JigsawElement.ListElement(json, projection, list);
            }
            case "minecraft:feature_pool_element":
                return new JigsawElement.Feature(json, projection, json.get("feature"));
            case "minecraft:empty_pool_element":
                return new JigsawElement.Empty(json);
            default:
                throw new IllegalArgumentException("Unknown pool element type " + type);
        }
    }

    static JigsawElement element(String text) {
        return element(new JsonParser().parse(text).getAsJsonObject());
    }

    // ---- processor lists

    public static ModernProcessors.ProcessorList processorList(ResourceLocation id) {
        synchronized (JigsawPools.class) {
            ModernProcessors.ProcessorList known = LISTS.get(id);
            if (known != null) {
                return known;
            }
        }
        ModernProcessors.ProcessorList list;
        if ("minecraft".equals(id.getNamespace()) && "empty".equals(id.getPath())) {
            list = ModernProcessors.EMPTY;
        } else {
            JsonObject json = read("worldgen/processor_list", id, ".json");
            if (json == null) {
                json = readWorld("worldgen/processor_list", id, ".json");
            }
            if (json == null) {
                RetroFutureCore.LOGGER.error("Processor list {} is missing; its elements place without processors.", id);
                list = ModernProcessors.EMPTY;
            } else {
                list = ModernProcessors.parse(json);
            }
        }
        synchronized (JigsawPools.class) {
            LISTS.put(id, list);
        }
        return list;
    }

    // ---- templates

    public static ResourceLocation templateId(ResourceLocation location) {
        synchronized (JigsawPools.class) {
            ResourceLocation known = TEMPLATES.get(location);
            if (known != null) {
                return known;
            }
        }
        ResourceLocation found = location;
        if (!exists(location.getNamespace(), "structures", location.getPath(), ".nbt")
                && !exists(location.getNamespace(), "structure", location.getPath(), ".nbt")) {
            List<String> sources;
            synchronized (JigsawPools.class) {
                sources = new ArrayList<String>(SOURCES);
            }
            for (String source : sources) {
                if (exists(source, "structures", location.getPath(), ".nbt") || exists(source, "structure", location.getPath(), ".nbt")) {
                    found = new ResourceLocation(source, location.getPath());
                    break;
                }
            }
        }
        synchronized (JigsawPools.class) {
            TEMPLATES.put(location, found);
        }
        return found;
    }

    public static synchronized void clearCache() {
        POOLS.clear();
        MISSING.clear();
        LISTS.clear();
        TEMPLATES.clear();
    }

    // ---- files

    private static boolean exists(String namespace, String folder, String path, String ext) {
        InputStream in = JigsawPools.class.getResourceAsStream("/assets/" + namespace + "/" + folder + "/" + path + ext);
        if (in == null) {
            // Today's datapack layout, in a jar or a structure pack (DataPacks).
            return DataPacks.exists("data/" + namespace + "/" + folder + "/" + path + ext);
        }
        try {
            in.close();
        } catch (Exception ignored) {
            // nothing to do
        }
        return true;
    }

    @Nullable
    private static JsonObject readWorld(String folder, ResourceLocation id, String ext) {
        java.io.File file = WorldFiles.data(folder, id, ext);
        if (file == null) {
            return null;
        }
        try (Reader reader = new InputStreamReader(new java.io.FileInputStream(file), StandardCharsets.UTF_8)) {
            return new JsonParser().parse(reader).getAsJsonObject();
        } catch (Exception e) {
            RetroFutureCore.LOGGER.error("Could not read {}.", file, e);
            return null;
        }
    }

    @Nullable
    private static JsonObject read(String folder, ResourceLocation id, String ext) {
        List<String> namespaces = new ArrayList<String>();
        namespaces.add(id.getNamespace());
        synchronized (JigsawPools.class) {
            namespaces.addAll(SOURCES);
        }
        for (String namespace : namespaces) {
            String path = "/assets/" + namespace + "/" + folder + "/" + id.getPath() + ext;
            InputStream in = JigsawPools.class.getResourceAsStream(path);
            if (in == null) {
                // Today's datapack layout, in a jar or a structure pack (DataPacks).
                path = "data/" + namespace + "/" + folder + "/" + id.getPath() + ext;
                in = DataPacks.open(path);
            }
            if (in == null) {
                continue;
            }
            try (Reader reader = new InputStreamReader(in, StandardCharsets.UTF_8)) {
                return new JsonParser().parse(reader).getAsJsonObject();
            } catch (Exception e) {
                RetroFutureCore.LOGGER.error("Could not read {}.", path, e);
                return null;
            }
        }
        return null;
    }
}
