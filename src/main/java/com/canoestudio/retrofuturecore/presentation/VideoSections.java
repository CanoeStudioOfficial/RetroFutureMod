package com.canoestudio.retrofuturecore.presentation;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

public final class VideoSections {

    public static final String DISPLAY = "options.video.display.header";
    public static final String QUALITY = "options.video.quality.header";
    public static final String PREFERENCES = "options.video.preferences.header";

    public static final String PRESET = "~graphics_preset";

    static final List<String> DISPLAY_ENTRIES = Arrays.asList("FRAMERATE_LIMIT", "ENABLE_VSYNC", "~inactivity_fps_limit", "GUI_SCALE",
            "USE_FULLSCREEN", "~exclusive_fullscreen", "GAMMA");
    static final List<String> QUALITY_ENTRIES = Arrays.asList("~biome_blend_radius", "RENDER_DISTANCE", "~prioritize_chunk_updates",
            "~simulation_distance", "AMBIENT_OCCLUSION", "AO_LEVEL", "RENDER_CLOUDS", "PARTICLES", "MIPMAP_LEVELS", "ENTITY_SHADOWS",
            "~entity_distance_scaling", "~menu_background_blurriness", "~cloud_range", "~cutout_leaves", "~improved_transparency",
            "~texture_filtering", "~max_anisotropy", "~improved_fog", "~weather_radius");
    static final List<String> PREFERENCE_ENTRIES = Arrays.asList("~show_autosave_indicator", "~autosave_indicator", "~vignette",
            "ATTACK_INDICATOR", "~chunk_fade");
    public static final List<String> LEFT_OUT = Arrays.asList("GRAPHICS", "VIEW_BOBBING");

    public static final List<String> OPTIFINE_HAS = Arrays.asList("~texture_filtering", "~max_anisotropy", "~vignette", "~chunk_fade");

    private VideoSections() {
    }

    public static boolean optiFineHas(String id) {
        for (String name : OPTIFINE_HAS) {
            if (matches(id, name)) {
                return true;
            }
        }
        return false;
    }

    public static final class Section {
        public final String header;
        public final List<Integer> entries = new ArrayList<Integer>();
        public int preset = -1;

        Section(String header) {
            this.header = header;
        }
    }

    public static List<Section> arrange(List<String> keys) {
        Section display = new Section(DISPLAY);
        Section quality = new Section(QUALITY);
        Section prefs = new Section(PREFERENCES);
        boolean[] used = new boolean[keys.size()];
        take(keys, used, DISPLAY_ENTRIES, display.entries);
        int preset = indexOf(keys, used, PRESET);
        if (preset >= 0) {
            used[preset] = true;
            quality.preset = preset;
        }
        take(keys, used, QUALITY_ENTRIES, quality.entries);
        take(keys, used, PREFERENCE_ENTRIES, prefs.entries);
        for (int i = 0; i < keys.size(); i++) {
            if (!used[i] && !LEFT_OUT.contains(keys.get(i))) {
                prefs.entries.add(i);
            }
        }
        return Arrays.asList(display, quality, prefs);
    }

    private static void take(List<String> keys, boolean[] used, List<String> names, List<Integer> into) {
        for (String name : names) {
            int i = indexOf(keys, used, name);
            if (i >= 0) {
                used[i] = true;
                into.add(i);
            }
        }
    }

    private static int indexOf(List<String> keys, boolean[] used, String name) {
        for (int i = 0; i < keys.size(); i++) {
            if (!used[i] && matches(keys.get(i), name)) {
                return i;
            }
        }
        return -1;
    }

    static boolean matches(String key, String name) {
        if (name.startsWith("~")) {
            int colon = key.indexOf(':');
            return colon > 0 && key.substring(colon + 1).equals(name.substring(1));
        }
        return key.equals(name);
    }
}
