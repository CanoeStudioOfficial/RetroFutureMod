package com.canoestudio.retrofuturecore.client;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

import javax.annotation.Nullable;

import com.canoestudio.retrofuturecore.RetroFutureCore;
import com.canoestudio.retrofuturecore.presentation.GameVersion;

public final class TextureLayers {

    public static final class Layer {

        @Nullable
        public final GameVersion since;
        public final String folder;
        final Set<String> files;

        Layer(@Nullable GameVersion since, String folder, Set<String> files) {
            this.since = since;
            this.folder = folder;
            this.files = files;
        }

        public boolean has(String file) {
            return files.contains(file);
        }

        public Set<String> files() {
            return Collections.unmodifiableSet(files);
        }

        public String resource(String file) {
            return "/" + RetroFutureCore.MOD_ID + "_packs/" + folder + "/" + file;
        }

        @Override
        public String toString() {
            return since == null ? "1.14" : since.toString();
        }
    }

    private static List<Layer> all;

    private TextureLayers() {
    }

    public static synchronized List<Layer> all() {
        if (all == null) {
            List<Layer> out = new ArrayList<>();
            out.add(new Layer(null, "modern", index("modern")));
            for (String line : lines("/" + RetroFutureCore.MOD_ID + "_packs/layers.txt")) {
                out.add(new Layer(GameVersion.parse(line), "modern-" + line, index("modern-" + line)));
            }
            out.sort((a, b) -> a.since == null ? -1 : b.since == null ? 1 : a.since.compareTo(b.since));
            all = Collections.unmodifiableList(out);
        }
        return all;
    }

    public static List<Layer> active(GameVersion newest) {
        List<Layer> out = new ArrayList<>();
        for (Layer l : all()) {
            if (l.since == null || newest.isAtLeast(l.since)) {
                out.add(l);
            }
        }
        return out;
    }

    @Nullable
    public static Layer layerFor(String file, GameVersion newest) {
        return serving(file, active(newest));
    }

    @Nullable
    static Layer serving(String file, List<Layer> active) {
        for (java.util.function.Predicate<String> held : WITHHELD) {
            if (held.test(file)) {
                return null;
            }
        }
        if (file.endsWith(".png.mcmeta")) {
            Layer image = serving(file.substring(0, file.length() - ".mcmeta".length()), active);
            return image != null && image.has(file) ? image : null;
        }
        for (int i = active.size() - 1; i >= 0; i--) {
            if (active.get(i).has(file)) {
                return active.get(i);
            }
        }
        return null;
    }

    private static final List<java.util.function.Predicate<String>> WITHHELD =
            new java.util.concurrent.CopyOnWriteArrayList<java.util.function.Predicate<String>>();

    public static void withhold(java.util.function.Predicate<String> test) {
        WITHHELD.add(test);
    }

    public static Set<String> domains() {
        Set<String> out = new LinkedHashSet<>();
        for (Layer l : all()) {
            for (String f : l.files) {
                int slash = f.indexOf('/', 7);
                if (slash > 7) {
                    out.add(f.substring(7, slash));
                }
            }
        }
        return out;
    }

    private static Set<String> index(String folder) {
        Set<String> files = new HashSet<>();
        for (String line : lines("/" + RetroFutureCore.MOD_ID + "_packs/" + folder + "/index.txt")) {
            if (line.startsWith("assets/")) {
                files.add(line);
            }
        }
        return files;
    }

    private static List<String> lines(String resource) {
        List<String> out = new ArrayList<>();
        try (InputStream in = TextureLayers.class.getResourceAsStream(resource)) {
            if (in == null) {
                RetroFutureCore.LOGGER.error("Texture layers: {} is missing; those textures stay 1.12.2's.", resource);
                return out;
            }
            BufferedReader reader = new BufferedReader(new InputStreamReader(in, StandardCharsets.UTF_8));
            String line;
            while ((line = reader.readLine()) != null) {
                line = line.trim();
                if (!line.isEmpty() && !line.startsWith("#")) {
                    out.add(line);
                }
            }
        } catch (IOException e) {
            RetroFutureCore.LOGGER.error("Texture layers: could not read {}", resource, e);
        }
        return out;
    }
}
