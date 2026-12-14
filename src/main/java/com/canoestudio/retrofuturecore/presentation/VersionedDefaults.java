package com.canoestudio.retrofuturecore.presentation;

import com.canoestudio.retrofuturecore.presentation.option.PresentationOption;

import net.minecraftforge.fml.common.Loader;

import javax.annotation.Nullable;
import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

public final class VersionedDefaults {

    public enum Kind {
        GAME_OPTION,
        OPTION,
        ACTION
    }

    public static final class Entry {
        public final GameVersion version;
        public final Kind kind;
        public final String key;
        @Nullable
        public final String value;
        @Nullable
        final PresentationOption option;
        @Nullable
        final Runnable action;

        private Entry(GameVersion version, Kind kind, String key, @Nullable String value, @Nullable PresentationOption option, @Nullable Runnable action) {
            this.version = version;
            this.kind = kind;
            this.key = key;
            this.value = value;
            this.option = option;
            this.action = action;
        }

        static Entry gameOption(GameVersion v, String key, String value) {
            return new Entry(v, Kind.GAME_OPTION, key, value, null, null);
        }

        static Entry option(GameVersion v, PresentationOption option, String value) {
            return new Entry(v, Kind.OPTION, option.id(), value, option, null);
        }

        static Entry action(GameVersion v, String key, Runnable action) {
            return new Entry(v, Kind.ACTION, key, null, null, action);
        }

        public String flag() {
            return this.version + "/" + this.kind.name().toLowerCase(java.util.Locale.ROOT) + "/" + this.key;
        }
    }

    public interface GameOptionWriter {
        boolean write(Map<String, String> values);
    }

    @Nullable
    private static File file;

    private VersionedDefaults() {
    }

    public static synchronized File file() {
        if (file == null) {
            file = new File(new File(Loader.instance().getConfigDir(), "retrofuturecore"), "applied_defaults.txt");
        }
        return file;
    }

    public static synchronized void useFile(File other) {
        file = other;
    }

    public static List<Entry> pending(List<Contribution> installed) {
        Set<String> done = readFlags();
        List<Entry> out = new ArrayList<Entry>();
        for (Contribution c : installed) {
            for (Entry e : c.defaults) {
                if (!done.contains(e.flag())) {
                    out.add(e);
                }
            }
        }
        return out;
    }

    public static synchronized int apply(List<Contribution> installed, @Nullable GameOptionWriter writer) {
        List<Entry> pending = pending(installed);
        if (pending.isEmpty()) {
            return 0;
        }
        Set<String> done = readFlags();
        int applied = 0;
        Map<String, String> game = new LinkedHashMap<String, String>();
        List<Entry> gameEntries = new ArrayList<Entry>();
        for (Entry e : pending) {
            try {
                switch (e.kind) {
                    case GAME_OPTION:
                        if (writer != null) {
                            game.put(e.key, e.value);
                            gameEntries.add(e);
                        }
                        continue;
                    case OPTION:
                        e.option.setSaved(e.value);
                        break;
                    default:
                        e.action.run();
                        break;
                }
                done.add(e.flag());
                applied++;
                Presentation.LOG.info("Presentation: applied {}'s default {}", e.version, e.key);
            } catch (RuntimeException ex) {
                Presentation.LOG.warn("Presentation: {}'s default {} failed and will be tried again next launch: {}", e.version, e.key, ex.toString());
            }
        }
        if (!game.isEmpty() && writer.write(game)) {
            for (Entry e : gameEntries) {
                done.add(e.flag());
                applied++;
                Presentation.LOG.info("Presentation: applied {}'s default {}:{}", e.version, e.key, e.value);
            }
        }
        writeFlags(done);
        return applied;
    }

    private static Set<String> readFlags() {
        Set<String> out = new LinkedHashSet<String>();
        File f = file();
        if (f.isFile()) {
            try {
                for (String line : Files.readAllLines(f.toPath(), StandardCharsets.UTF_8)) {
                    if (!line.trim().isEmpty() && !line.startsWith("#")) {
                        out.add(line.trim());
                    }
                }
            } catch (IOException e) {
                Presentation.LOG.warn("Could not read {}: {}", f, e.toString());
            }
        }
        return out;
    }

    private static void writeFlags(Set<String> flags) {
        File f = file();
        List<String> lines = new ArrayList<String>();
        lines.add("# Defaults RetroFutureCore has applied once in this instance (version/kind/setting). Delete a line to apply it again.");
        lines.addAll(flags);
        try {
            f.getParentFile().mkdirs();
            Files.write(f.toPath(), lines, StandardCharsets.UTF_8);
        } catch (IOException e) {
            Presentation.LOG.warn("Could not write {}: {}", f, e.toString());
        }
    }
}
