package com.canoestudio.retrofuturetrickytrials.trial;

import com.canoestudio.retrofuturetrickytrials.RetroFutureTrickyTrials;
import com.google.gson.JsonElement;
import com.google.gson.JsonParser;

import net.minecraft.util.ResourceLocation;
import net.minecraftforge.fml.common.Loader;

import javax.annotation.Nullable;
import java.io.File;
import java.io.FileInputStream;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.Map;

public final class TrialData {

    public static final String FOLDER = RetroFutureTrickyTrials.MOD_ID + "/trials";

    private static final Map<String, JsonElement> CACHE = new HashMap<String, JsonElement>();
    private static final Map<String, JsonElement> REGISTERED = new HashMap<String, JsonElement>();
    private static final JsonElement MISSING = new com.google.gson.JsonPrimitive("missing");

    private TrialData() {
    }

    @Nullable
    public static synchronized JsonElement read(String kind, String id) {
        ResourceLocation rl = new ResourceLocation(id);
        String key = kind + "|" + rl;
        JsonElement cached = CACHE.get(key);
        if (cached == null) {
            cached = load(kind, rl, key);
            CACHE.put(key, cached == null ? MISSING : cached);
        }
        return cached == MISSING ? null : cached;
    }

    public static synchronized void register(String kind, ResourceLocation id, JsonElement json) {
        String key = kind + "|" + id;
        REGISTERED.put(key, json);
        CACHE.remove(key);
    }

    public static synchronized void reload() {
        CACHE.clear();
    }

    @Nullable
    public static File folder() {
        File dir = Loader.instance().getConfigDir();
        return dir == null ? null : new File(dir, FOLDER);
    }

    @Nullable
    static File packFile(String kind, ResourceLocation rl) {
        File dir = folder();
        if (dir == null) {
            return null;
        }
        File file = new File(dir, rl.getNamespace() + "/" + kind + "/" + rl.getPath() + ".json");
        return file.isFile() ? file : null;
    }

    static synchronized boolean builtIn(String kind, ResourceLocation rl) {
        return REGISTERED.containsKey(kind + "|" + rl)
                || TrialData.class.getResource("/assets/" + RetroFutureTrickyTrials.MOD_ID + "/trials/" + rl.getNamespace() + "/" + kind + "/" + rl.getPath() + ".json") != null;
    }

    @Nullable
    private static JsonElement load(String kind, ResourceLocation rl, String key) {
        String rel = "trials/" + rl.getNamespace() + "/" + kind + "/" + rl.getPath() + ".json";
        File file = null;
        try {
            file = packFile(kind, rl);
            if (file != null) {
                return parse(new FileInputStream(file));
            }
            JsonElement registered = REGISTERED.get(key);
            if (registered != null) {
                return registered;
            }
            InputStream in = TrialData.class.getResourceAsStream("/assets/" + RetroFutureTrickyTrials.MOD_ID + "/" + rel);
            return in == null ? null : parse(in);
        } catch (Exception e) {
            RetroFutureTrickyTrials.LOGGER.error("Trial data: could not read {} {} ({}): {}", kind, rl, file != null ? file : rel, e.toString());
            return null;
        }
    }

    static JsonElement parse(InputStream in) throws Exception {
        try {
            return new JsonParser().parse(new InputStreamReader(in, StandardCharsets.UTF_8));
        } finally {
            in.close();
        }
    }
}
