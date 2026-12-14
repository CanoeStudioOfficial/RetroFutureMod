package com.canoestudio.retrofuturecore.structure;

import com.canoestudio.retrofuturecore.RetroFutureCore;

import net.minecraft.init.Items;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.util.ResourceLocation;
import net.minecraftforge.fml.common.registry.ForgeRegistries;

import javax.annotation.Nullable;
import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;
import java.util.function.Supplier;

public final class ModernItems {

    private static final Map<String, Supplier<ItemStack>> MAPPED = new HashMap<String, Supplier<ItemStack>>();
    private static Map<String, Legacy> table;
    private static Map<String, String> reverse;

    private static final class Legacy {
        final ResourceLocation id;
        final int meta;

        Legacy(ResourceLocation id, int meta) {
            this.id = id;
            this.meta = meta;
        }
    }

    private ModernItems() {
    }

    public static synchronized void map(String modernName, Supplier<ItemStack> to) {
        String key = normalize(modernName);
        if (!MAPPED.containsKey(key)) {
            MAPPED.put(key, to);
        }
    }

    public static ItemStack stack(String modernName) {
        String key = normalize(modernName);
        Supplier<ItemStack> mapped;
        synchronized (ModernItems.class) {
            mapped = MAPPED.get(key);
        }
        if (mapped != null) {
            ItemStack s = mapped.get();
            if (s != null && !s.isEmpty()) {
                return s.copy();
            }
        }
        Legacy legacy = table().get(key);
        if (legacy != null) {
            Item item = registered(legacy.id);
            return item == null ? ItemStack.EMPTY : new ItemStack(item, 1, legacy.meta);
        }
        Item item = registered(new ResourceLocation(key));
        return item == null ? ItemStack.EMPTY : new ItemStack(item);
    }

    @Nullable
    public static Item item(String modernName) {
        ItemStack s = stack(modernName);
        return s.isEmpty() ? null : s.getItem();
    }

    @Nullable
    static String modernName(String legacy, int meta) {
        Map<String, String> back;
        synchronized (ModernItems.class) {
            if (reverse == null) {
                Map<String, String> out = new HashMap<String, String>();
                for (Map.Entry<String, Legacy> e : table().entrySet()) {
                    String key = e.getValue().id + ":" + e.getValue().meta;
                    // The first today name wins, in the table's order (file order is kept by a LinkedHashMap).
                    if (!out.containsKey(key)) {
                        out.put(key, e.getKey());
                    }
                }
                reverse = out;
            }
            back = reverse;
        }
        return back.get(normalize(legacy) + ":" + meta);
    }

    @Nullable
    static String mappedName(Item item, int meta) {
        Map<String, Supplier<ItemStack>> copy;
        synchronized (ModernItems.class) {
            copy = new java.util.TreeMap<String, Supplier<ItemStack>>(MAPPED);
        }
        for (Map.Entry<String, Supplier<ItemStack>> e : copy.entrySet()) {
            ItemStack s;
            try {
                s = e.getValue().get();
            } catch (RuntimeException ex) {
                continue;
            }
            if (s != null && !s.isEmpty() && s.getItem() == item && (s.getMetadata() == meta || !s.getHasSubtypes())) {
                return e.getKey();
            }
        }
        return null;
    }

    @Nullable
    static Object[] legacy(String modernName) {
        Legacy l = table().get(normalize(modernName));
        return l == null ? null : new Object[] {l.id.toString(), l.meta};
    }

    public static int tableSize() {
        return table().size();
    }

    static String normalize(String name) {
        String n = name.trim().toLowerCase(Locale.ROOT);
        return n.indexOf(':') < 0 ? "minecraft:" + n : n;
    }

    @Nullable
    private static Item registered(ResourceLocation id) {
        Item item = ForgeRegistries.ITEMS.getValue(id);
        return item == null || item == Items.AIR || !id.equals(item.getRegistryName()) ? null : item;
    }

    private static synchronized Map<String, Legacy> table() {
        if (table == null) {
            table = load();
        }
        return table;
    }

    private static Map<String, Legacy> load() {
        Map<String, Legacy> out = new java.util.LinkedHashMap<String, Legacy>();
        String path = "/assets/" + RetroFutureCore.MOD_ID + "/structure/item_names.txt";
        InputStream in = ModernItems.class.getResourceAsStream(path);
        if (in == null) {
            RetroFutureCore.LOGGER.error("Today's item names {} are missing from the jar; only unchanged names resolve.", path);
            return out;
        }
        try (BufferedReader reader = new BufferedReader(new InputStreamReader(in, StandardCharsets.UTF_8))) {
            String line;
            while ((line = reader.readLine()) != null) {
                if (line.isEmpty() || line.charAt(0) == '#') {
                    continue;
                }
                String[] cells = line.split(" ");
                out.put("minecraft:" + cells[0], new Legacy(new ResourceLocation("minecraft", cells[1]), Integer.parseInt(cells[2])));
            }
        } catch (IOException | RuntimeException e) {
            RetroFutureCore.LOGGER.error("Could not read today's item names {}.", path, e);
        }
        return out;
    }
}
