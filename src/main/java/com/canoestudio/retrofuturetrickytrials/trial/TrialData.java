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

/**
 * Vanilla's data files for the trials, as 1.21.11 ships them: {@code trial_spawner/} (spawner configs, one
 * normal and one ominous per mob pool) and {@code loot_table/} (what spawners eject, what vaults give, the
 * ominous mobs' equipment).
 *
 * <h2>Where a file is read from</h2>
 * For {@code <namespace>:<path>} in folder {@code <kind>}, the first of:
 * <ol>
 *   <li>{@code config/retrofuturetrickytrials/trials/<namespace>/<kind>/<path>.json} - a pack's own file, which
 *       replaces ours or adds a new one (a new mob pool for trial chambers, say);</li>
 *   <li>for spawner configs, a data pack's {@code data/<namespace>/trial_spawner/<path>.json} (a pack's loot tables
 *       come first in RetroFutureCore's reader already);</li>
 *   <li>a file another mod registered in code ({@link com.canoestudio.retrofuturetrickytrials.api.TrialChambersApi});</li>
 *   <li>this jar's {@code assets/retrofuturetrickytrials/trials/<namespace>/<kind>/<path>.json}, vanilla's
 *       own files copied unchanged by {@code tools/trial/generate.py}.</li>
 * </ol>
 * Files are read once and kept until {@link #reload} (each server start); a missing one is remembered as missing.
 */
public final class TrialData {

    /** Under the config folder: a pack's trial files. */
    public static final String FOLDER = RetroFutureTrickyTrials.MOD_ID + "/trials";

    private static final Map<String, JsonElement> CACHE = new HashMap<String, JsonElement>();
    private static final Map<String, JsonElement> REGISTERED = new HashMap<String, JsonElement>();
    private static final JsonElement MISSING = new com.google.gson.JsonPrimitive("missing");

    private TrialData() {
    }

    /** @return the parsed file, or null when neither place has it */
    @Nullable
    public static synchronized JsonElement read(String kind, String id) {
        ResourceLocation rl = com.canoestudio.retrofuturecore.util.ResourceIds.of(id);
        if ("trial_spawner".equals(kind) && packFile(kind, rl) == null) {
            // Read each time (a spawner asks once, when it loads): a world's packs can change while it runs.
            com.canoestudio.retrofuturecore.datapack.PackFiles.Found found =
                    com.canoestudio.retrofuturecore.datapack.PackFiles.find(new String[] {kind}, rl);
            if (found != null) {
                return found.json;
            }
        }
        String key = kind + "|" + rl;
        JsonElement cached = CACHE.get(key);
        if (cached == null) {
            cached = load(kind, rl, key);
            CACHE.put(key, cached == null ? MISSING : cached);
        }
        return cached == MISSING ? null : cached;
    }

    /** A file given in code, below a pack's file of the same name and above ours. */
    public static synchronized void register(String kind, ResourceLocation id, JsonElement json) {
        String key = kind + "|" + id;
        REGISTERED.put(key, json);
        CACHE.remove(key);
    }

    /** Forgets every file read, so the next read sees a pack's edits. */
    public static synchronized void reload() {
        CACHE.clear();
    }

    /** @return {@code config/retrofuturetrickytrials/trials}, or null before Forge knows the config folder */
    @Nullable
    public static File folder() {
        File dir = Loader.instance().getConfigDir();
        return dir == null ? null : new File(dir, FOLDER);
    }

    /** @return the pack's file for a name, or null when the pack has none */
    @Nullable
    static File packFile(String kind, ResourceLocation rl) {
        File dir = folder();
        if (dir == null) {
            return null;
        }
        File file = new File(dir, rl.getNamespace() + "/" + kind + "/" + rl.getPath() + ".json");
        return file.isFile() ? file : null;
    }

    /** @return true when a file of that name is in the jar or was registered in code (a pack's own aside) */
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
