package com.canoestudio.retrofuturecore.presentation;

import net.minecraft.util.ResourceLocation;

import javax.annotation.Nullable;
import java.io.IOException;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.regex.Pattern;

public final class Splashes {

    public static final String PLAYER_TOKEN = "{PLAYER}";

    private static final Pattern FALSE_ON_1122 = Pattern.compile("(?i)(\\bjava\\s*\\d|opengl|vulkan)");

    public interface LineReader {
        List<String> read(ResourceLocation file) throws IOException;
    }

    private Splashes() {
    }

    public static boolean isAboutTheRuntime(String splash) {
        return FALSE_ON_1122.matcher(splash).find();
    }

    public static boolean changed(List<Contribution> installed) {
        for (Contribution c : installed) {
            if (!c.splashAdds.isEmpty() || !c.splashRemoves.isEmpty() || !c.splashAddFiles.isEmpty() || !c.splashRemoveFiles.isEmpty()) {
                return true;
            }
        }
        return false;
    }

    public static List<String> pool(List<String> base, List<Contribution> installed, @Nullable LineReader reader) {
        Set<String> pool = new LinkedHashSet<String>();
        for (String s : base) {
            String t = s.trim();
            if (!t.isEmpty()) {
                pool.add(t);
            }
        }
        for (Contribution c : installed) {
            List<String> adds = new ArrayList<String>(c.splashAdds);
            List<String> removes = new ArrayList<String>(c.splashRemoves);
            if (reader != null) {
                adds.addAll(readAll(reader, c.splashAddFiles));
                removes.addAll(readAll(reader, c.splashRemoveFiles));
            }
            for (String r : removes) {
                String t = r.trim();
                if (!isAboutTheRuntime(t)) {
                    pool.remove(t);
                }
            }
            for (String a : adds) {
                String t = a.trim();
                if (!t.isEmpty() && !isAboutTheRuntime(t)) {
                    pool.add(t);
                }
            }
        }
        return new ArrayList<String>(pool);
    }

    public static String personalize(String splash, String playerName) {
        return splash.replace(PLAYER_TOKEN, playerName.toUpperCase(Locale.ROOT));
    }

    private static List<String> readAll(LineReader reader, List<ResourceLocation> files) {
        List<String> out = new ArrayList<String>();
        for (ResourceLocation f : files) {
            try {
                out.addAll(reader.read(f));
            } catch (IOException e) {
                Presentation.LOG.warn("Splash file {} could not be read: {}", f, e.toString());
            }
        }
        return out;
    }
}
