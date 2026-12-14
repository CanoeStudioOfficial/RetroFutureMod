package com.canoestudio.retrofuturecore.tag;

import com.canoestudio.retrofuturecore.RetroFutureCore;
import com.canoestudio.retrofuturecore.CoreConfig;
import com.canoestudio.retrofuturecore.locate.BiomeLocate;
import com.canoestudio.retrofuturecore.structure.DataPacks;
import com.canoestudio.retrofuturecore.structure.DataTags;

import net.minecraft.util.ResourceLocation;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.oredict.OreDictionary;

import java.util.ArrayList;
import java.util.Collections;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.TreeSet;

public final class Tags {

    static final Object LOCK = new Object();
    private static volatile int generation;

    private static final Map<TagRegistry, Map<String, Tag<?>>> HANDLES = new EnumMap<TagRegistry, Map<String, Tag<?>>>(TagRegistry.class);
    private static final Map<String, List<TagEntry>> ADDED = new HashMap<String, List<TagEntry>>();
    private static Map<String, List<TagEntry>> oreDict;
    private static int oreDictGeneration = -1;
    private static boolean listening;

    private Tags() {
    }

    // ---- asking

    public static BlockTag block(String id) {
        return (BlockTag) handle(TagRegistry.BLOCK, id);
    }

    public static ItemTag item(String id) {
        return (ItemTag) handle(TagRegistry.ITEM, id);
    }

    public static EntityTypeTag entityType(String id) {
        return (EntityTypeTag) handle(TagRegistry.ENTITY_TYPE, id);
    }

    public static FluidTag fluid(String id) {
        return (FluidTag) handle(TagRegistry.FLUID, id);
    }

    public static BiomeTag biome(String id) {
        return (BiomeTag) handle(TagRegistry.BIOME, id);
    }

    @SuppressWarnings("unchecked")
    public static <T> Tag<T> get(TagRegistry registry, String id) {
        return (Tag<T>) handle(registry, id);
    }

    private static Tag<?> handle(TagRegistry registry, String id) {
        String key = normalize(id);
        synchronized (HANDLES) {
            Map<String, Tag<?>> map = HANDLES.get(registry);
            if (map == null) {
                map = new HashMap<String, Tag<?>>();
                HANDLES.put(registry, map);
            }
            Tag<?> tag = map.get(key);
            if (tag == null) {
                ResourceLocation rl = location(key);
                switch (registry) {
                    case BLOCK: tag = new BlockTag(rl); break;
                    case ITEM: tag = new ItemTag(rl); break;
                    case ENTITY_TYPE: tag = new EntityTypeTag(rl); break;
                    case FLUID: tag = new FluidTag(rl); break;
                    default: tag = new BiomeTag(rl); break;
                }
                map.put(key, tag);
            }
            listen();
            return tag;
        }
    }

    public static Set<String> ids(TagRegistry registry) {
        Set<String> out = new TreeSet<String>();
        if (registry == TagRegistry.BIOME) {
            out.addAll(TagFiles.ids(registry.folders()));
            for (String t : BiomeLocate.tags()) {
                out.add(t.substring(1));
            }
            return out;
        }
        out.addAll(TagFiles.ids(registry.folders()));
        synchronized (LOCK) {
            String prefix = registry + " ";
            for (String key : ADDED.keySet()) {
                if (key.startsWith(prefix)) {
                    out.add(key.substring(prefix.length()));
                }
            }
            out.addAll(OreDictTags.ids(oreDict(), registry));
        }
        return out;
    }

    // ---- adding from code

    public static void add(TagRegistry registry, String tag, String... entries) {
        String id = normalize(tag);
        if (registry == TagRegistry.BIOME) {
            BiomeLocate.tag(id, entries);
            DataTags.clear();
            return;
        }
        synchronized (LOCK) {
            String key = registry + " " + id;
            List<TagEntry> list = ADDED.get(key);
            if (list == null) {
                list = new ArrayList<TagEntry>();
                ADDED.put(key, list);
            }
            for (String e : entries) {
                list.add(TagEntry.parse(e, false, "code"));
            }
            invalidate();
        }
    }

    // ---- loading

    public static int generation() {
        return generation;
    }

    public static void invalidate() {
        synchronized (LOCK) {
            generation++;
        }
    }

    public static void reload() {
        DataPacks.scanDropIns();
        DataTags.clear();
    }

    public static void filesChanged() {
        TagFiles.forget();
        invalidate();
    }

    public static void loadComplete() {
        long start = System.nanoTime();
        filesChanged();
        StringBuilder counts = new StringBuilder();
        Map<String, Integer> partial = new TreeMap<String, Integer>();
        Set<String> missing = new TreeSet<String>();
        int failed = 0;
        for (TagRegistry registry : TagRegistry.values()) {
            Set<String> ids = ids(registry);
            for (String id : ids) {
                Tag<?> tag = get(registry, id);
                if (tag.failed()) {
                    failed++;
                    String ns = tag.id().getNamespace();
                    partial.put(ns, partial.containsKey(ns) ? partial.get(ns) + 1 : 1);
                    for (String m : tag.missing()) {
                        int paren = m.indexOf(" (");
                        missing.add(paren < 0 ? m : m.substring(0, paren));
                    }
                }
            }
            counts.append(counts.length() == 0 ? "" : ", ").append(ids.size()).append(' ').append(registry);
        }
        RetroFutureCore.LOGGER.info("Tags: {} ({} ms).", counts, (System.nanoTime() - start) / 1000000L);
        if (failed > 0) {
            // Mostly tags written for a newer game (a port's data folder): one line, not one error per tag. debug.log
            // names each tag and file.
            RetroFutureCore.LOGGER.warn("Tags: {} keep only the entries this game has ({}); missing: {}.", failed, partial,
                    missing);
        }
    }

    static List<TagEntry> base(TagRegistry registry, String id) {
        String key = registry + " " + id;
        List<TagEntry> out = new ArrayList<TagEntry>();
        List<TagEntry> added = ADDED.get(key);
        if (added != null) {
            out.addAll(added);
        }
        List<TagEntry> ore = oreDict().get(key);
        if (ore != null) {
            out.addAll(ore);
        }
        return out;
    }

    private static Map<String, List<TagEntry>> oreDict() {
        if (!CoreConfig.tags.oreDictionaryTags) {
            return Collections.emptyMap();
        }
        if (oreDict == null || oreDictGeneration != generation) {
            oreDict = OreDictTags.build();
            oreDictGeneration = generation;
        }
        return oreDict;
    }

    static ResourceLocation location(String id) {
        int colon = id.indexOf(':');
        return colon < 0 ? new ResourceLocation("minecraft", id) : new ResourceLocation(id.substring(0, colon), id.substring(colon + 1));
    }

    @javax.annotation.Nullable
    static <V extends net.minecraftforge.registries.IForgeRegistryEntry<V>> V family(
            net.minecraftforge.registries.IForgeRegistry<V> registry, String id) {
        String path = location(id).getPath();
        List<com.canoestudio.retrofuturecore.settings.Family.Member> members = com.canoestudio.retrofuturecore.settings.Family.MEMBERS;
        for (int i = members.size() - 1; i >= 0; i--) {
            ResourceLocation rl = new ResourceLocation(members.get(i).modid, path);
            if (registry.containsKey(rl)) {
                return registry.getValue(rl);
            }
        }
        ResourceLocation core = new ResourceLocation("retrofuturecore", path);
        return registry.containsKey(core) ? registry.getValue(core) : null;
    }

    static String normalize(String id) {
        String s = id.trim().toLowerCase(Locale.ROOT);
        if (s.startsWith("#")) {
            s = s.substring(1);
        }
        return s.indexOf(':') < 0 ? "minecraft:" + s : s;
    }

    private static void listen() {
        if (!listening) {
            listening = true;
            MinecraftForge.EVENT_BUS.register(new Tags.OreListener());
        }
    }

    public static final class OreListener {
        @SubscribeEvent
        public void onOre(OreDictionary.OreRegisterEvent event) {
            if (CoreConfig.tags.oreDictionaryTags) {
                invalidate();
            }
        }
    }
}
