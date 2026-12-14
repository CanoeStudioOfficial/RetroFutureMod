package com.canoestudio.retrofuturecore.creative;

import com.canoestudio.retrofuturecore.RetroFutureCore;

import net.minecraft.creativetab.CreativeTabs;
import net.minecraft.init.Items;
import net.minecraft.item.Item;
import net.minecraft.item.ItemMonsterPlacer;
import net.minecraft.item.ItemStack;
import net.minecraft.util.ResourceLocation;

import javax.annotation.Nullable;
import java.io.BufferedReader;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;

public final class VanillaOrder {

    private static final String ORDER = "/assets/retrofuturecore/creative/vanilla_order.txt";
    private static final String LEGACY = "/assets/retrofuturecore/creative/legacy_items.txt";

    private static Map<String, Integer> positions;
    private static Map<String, Double> keys;
    private static Map<String, String> tabs;
    private static Set<String> before;
    private static Map<String, String> legacy;
    private static Map<String, String> eggRenames;

    private VanillaOrder() {
    }

    public static int position(String modernId) {
        load();
        Integer p = positions.get(modernId);
        return p == null ? -1 : p;
    }

    public static double key(String modernId) {
        load();
        Double k = keys.get(modernId);
        return k == null ? Double.NaN : k;
    }

    public static boolean placedBefore(String modernId) {
        load();
        return before.contains(modernId);
    }

    @Nullable
    public static CreativeTabs tab(String modernId) {
        load();
        String name = tabs.get(modernId);
        return name == null ? null : byName(name);
    }

    public static String nameOf(CreativeTabs tab) {
        for (String name : new String[]{"BUILDING_BLOCKS", "DECORATIONS", "REDSTONE", "TRANSPORTATION", "MISC", "FOOD",
                "TOOLS", "COMBAT", "BREWING"}) {
            if (byName(name) == tab) {
                return name;
            }
        }
        return "another mod's tab";
    }

    @Nullable
    static CreativeTabs byName(String name) {
        switch (name) {
            case "BUILDING_BLOCKS": return CreativeTabs.BUILDING_BLOCKS;
            case "DECORATIONS": return CreativeTabs.DECORATIONS;
            case "REDSTONE": return CreativeTabs.REDSTONE;
            case "TRANSPORTATION": return CreativeTabs.TRANSPORTATION;
            case "MISC": return CreativeTabs.MISC;
            case "FOOD": return CreativeTabs.FOOD;
            case "TOOLS": return CreativeTabs.TOOLS;
            case "COMBAT": return CreativeTabs.COMBAT;
            case "BREWING": return CreativeTabs.BREWING;
            default: return null;
        }
    }

    @Nullable
    public static String modernId(ItemStack stack) {
        Item item = stack.getItem();
        ResourceLocation name = item.getRegistryName();
        if (name == null || !"minecraft".equals(name.getNamespace())) {
            return null;
        }
        load();
        if (item == Items.SPAWN_EGG) {
            ResourceLocation entity = ItemMonsterPlacer.getNamedIdFrom(stack);
            return entity == null ? null : modernEggId(entity);
        }
        String key = name.toString();
        String exact = legacy.get(key + "." + stack.getMetadata());
        if (exact != null) {
            return exact;
        }
        String plain = legacy.get(key);
        return plain != null ? plain : key;
    }

    @Nullable
    public static String modernEggId(ResourceLocation entity) {
        if (!"minecraft".equals(entity.getNamespace())) {
            return null;
        }
        load();
        String today = eggRenames.get(entity.toString());
        return (today != null ? today : entity.toString()) + "_spawn_egg";
    }

    private static synchronized void load() {
        if (positions != null) {
            return;
        }
        Map<String, Integer> pos = new HashMap<String, Integer>();
        Map<String, String> tab = new HashMap<String, String>();
        Set<String> first = new HashSet<String>();
        Map<String, String> old = new HashMap<String, String>();
        Map<String, String> eggs = new HashMap<String, String>();
        Map<String, Double> key = new HashMap<String, Double>();
        int n = 0;
        int last1192 = -1;
        int added = 0;
        for (String line : lines(ORDER)) {
            String[] f = line.split(" ");
            if (!pos.containsKey(f[0])) {
                pos.put(f[0], n++);
                boolean isNew = false;
                for (int i = 2; i < f.length; i++) {
                    isNew |= "new".equals(f[i]);
                }
                if (isNew) {
                    key.put(f[0], last1192 + ++added * 0.001);
                } else {
                    key.put(f[0], (double) ++last1192);
                    added = 0;
                }
            }
            if (f.length > 1 && !"-".equals(f[1])) {
                tab.put(f[0], f[1]);
            }
            for (int i = 2; i < f.length; i++) {
                if ("before".equals(f[i])) {
                    first.add(f[0]);
                }
            }
        }
        for (String line : lines(LEGACY)) {
            String[] f = line.split(" ");
            if (f.length == 3 && "egg".equals(f[0])) {
                eggs.put(f[1], f[2]);
            } else if (f.length == 2) {
                old.put(f[0], f[1]);
            }
        }
        keys = key;
        tabs = tab;
        before = first;
        legacy = old;
        eggRenames = eggs;
        positions = pos;
    }

    private static Iterable<String> lines(String path) {
        java.util.List<String> out = new java.util.ArrayList<String>();
        try (InputStream in = VanillaOrder.class.getResourceAsStream(path)) {
            if (in == null) {
                RetroFutureCore.LOGGER.error("Creative tabs: {} is missing from the jar", path);
                return out;
            }
            BufferedReader r = new BufferedReader(new InputStreamReader(in, StandardCharsets.UTF_8));
            String line;
            while ((line = r.readLine()) != null) {
                line = line.trim();
                if (!line.isEmpty() && !line.startsWith("#")) {
                    out.add(line);
                }
            }
        } catch (Exception e) {
            RetroFutureCore.LOGGER.error("Creative tabs: could not read {}", path, e);
        }
        return out;
    }
}
