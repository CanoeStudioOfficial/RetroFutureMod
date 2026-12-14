package com.canoestudio.retrofuturecore.smithing.client;

import com.canoestudio.retrofuturecore.RetroFutureCore;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.IResource;
import net.minecraft.util.ResourceLocation;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;

import javax.annotation.Nullable;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;

@SideOnly(Side.CLIENT)
public final class TrimModelRules {

    static final ResourceLocation FILE = new ResourceLocation("retrofuturecore", "armor_trim_models.json");

    private static Map<String, Rules> byClass;
    private static final Rules NONE = new Rules(new HashSet<String>(), new HashSet<String>(), new int[0][]);

    private TrimModelRules() {
    }

    static void reset() {
        byClass = null;
    }

    static Rules forModel(Class<?> model) {
        load();
        for (Class<?> c = model; c != null && c != Object.class; c = c.getSuperclass()) {
            Rules r = byClass.get(c.getName());
            if (r != null) {
                return r;
            }
        }
        return NONE;
    }

    public static Set<String> models() {
        load();
        return java.util.Collections.unmodifiableSet(byClass.keySet());
    }

    private static synchronized void load() {
        if (byClass != null) {
            return;
        }
        Map<String, Rules> out = new HashMap<String, Rules>();
        try {
            for (IResource res : Minecraft.getMinecraft().getResourceManager().getAllResources(FILE)) {
                try (InputStreamReader in = new InputStreamReader(res.getInputStream(), StandardCharsets.UTF_8)) {
                    JsonObject root = new JsonParser().parse(in).getAsJsonObject();
                    for (Map.Entry<String, JsonElement> e : root.entrySet()) {
                        if (e.getKey().startsWith("_")) {
                            continue;
                        }
                        JsonObject o = e.getValue().getAsJsonObject();
                        out.put(e.getKey(), new Rules(names(o, "paint"), names(o, "skip"), rects(o, "keep")));
                    }
                } catch (Exception e) {
                    RetroFutureCore.LOGGER.warn("Armor trims: cannot read {} from {}", FILE, res.getResourcePackName(), e);
                }
            }
        } catch (java.io.IOException e) {
            // No file anywhere: the defaults.
        }
        byClass = out;
        RetroFutureCore.LOGGER.info("Armor trims: rules for {} armor models of their own.", out.size());
    }

    private static Set<String> names(JsonObject o, String key) {
        Set<String> out = new HashSet<String>();
        if (o.has(key)) {
            JsonArray a = o.getAsJsonArray(key);
            for (JsonElement e : a) {
                out.add(e.getAsString());
            }
        }
        return out;
    }

    private static int[][] rects(JsonObject o, String key) {
        if (!o.has(key)) {
            return new int[0][];
        }
        JsonArray a = o.getAsJsonArray(key);
        int[][] out = new int[a.size()][];
        for (int i = 0; i < a.size(); i++) {
            JsonArray r = a.get(i).getAsJsonArray();
            out[i] = new int[]{r.get(0).getAsInt(), r.get(1).getAsInt(), r.get(2).getAsInt(), r.get(3).getAsInt()};
        }
        return out;
    }

    static final class Rules {
        final Set<String> paint;
        final Set<String> skip;
        final int[][] keep;

        Rules(Set<String> paint, Set<String> skip, int[][] keep) {
            this.paint = paint;
            this.skip = skip;
            this.keep = keep;
        }

        boolean keeps(int x, int y, int width) {
            if (this.keep.length == 0) {
                return false;
            }
            int sx = x * 64 / Math.max(1, width), sy = y * 64 / Math.max(1, width);
            for (int[] r : this.keep) {
                if (sx >= r[0] && sx < r[0] + r[2] && sy >= r[1] && sy < r[1] + r[3]) {
                    return true;
                }
            }
            return false;
        }

        boolean paints(@Nullable String name, int box, boolean top, boolean flat) {
            if (name != null) {
                String one = name + "#" + box;
                if (this.paint.contains(one)) {
                    return true;
                }
                if (this.skip.contains(one)) {
                    return false;
                }
                if (this.skip.contains(name)) {
                    return false;
                }
                if (this.paint.contains(name)) {
                    return !flat;
                }
            }
            return top && !flat;
        }
    }
}
