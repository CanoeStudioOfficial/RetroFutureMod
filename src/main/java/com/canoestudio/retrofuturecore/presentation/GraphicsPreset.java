package com.canoestudio.retrofuturecore.presentation;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;

public final class GraphicsPreset {

    public static final String FAST = "fast";
    public static final String FANCY = "fancy";
    public static final String FABULOUS = "fabulous";
    public static final String CUSTOM = "custom";

    public static final String RENDER_DISTANCE = "render_distance";
    public static final String AO = "ao";
    public static final String CLOUDS = "clouds";
    public static final String PARTICLES = "particles";
    public static final String MIPMAP_LEVELS = "mipmap_levels";
    public static final String ENTITY_SHADOWS = "entity_shadows";

    private GraphicsPreset() {
    }

    public static Map<String, String> values(String preset) {
        Map<String, String> m = new LinkedHashMap<String, String>();
        if (FAST.equals(preset)) {
            m.put("biome_blend_radius", "1");
            m.put(RENDER_DISTANCE, "8");
            m.put("prioritize_chunk_updates", "none");
            m.put("simulation_distance", "6");
            m.put(AO, "false");
            m.put(CLOUDS, "1");
            m.put(PARTICLES, "1");
            m.put(MIPMAP_LEVELS, "2");
            m.put(ENTITY_SHADOWS, "false");
            m.put("entity_distance_scaling", "0.75");
            m.put("menu_background_blurriness", "2");
            m.put("cloud_range", "32");
            m.put("cutout_leaves", "false");
            m.put("improved_transparency", "false");
            m.put("weather_radius", "5");
            m.put("max_anisotropy", "1");
            m.put("texture_filtering", "none");
            m.put("improved_fog", "false");
        } else if (FANCY.equals(preset) || FABULOUS.equals(preset)) {
            boolean fab = FABULOUS.equals(preset);
            m.put("biome_blend_radius", "2");
            m.put(RENDER_DISTANCE, fab ? "32" : "16");
            m.put("prioritize_chunk_updates", "player_affected");
            m.put("simulation_distance", "12");
            m.put(AO, "true");
            m.put(CLOUDS, "2");
            m.put(PARTICLES, "0");
            m.put(MIPMAP_LEVELS, "4");
            m.put(ENTITY_SHADOWS, "true");
            m.put("entity_distance_scaling", fab ? "1.25" : "1.0");
            m.put("menu_background_blurriness", "5");
            m.put("cloud_range", fab ? "128" : "64");
            m.put("cutout_leaves", "true");
            m.put("improved_transparency", fab ? "true" : "false");
            m.put("weather_radius", "10");
            m.put("max_anisotropy", fab ? "2" : "1");
            m.put("texture_filtering", fab ? "anisotropic" : "none");
            m.put("improved_fog", "true");
        }
        return Collections.unmodifiableMap(m);
    }

    public static boolean matches(String preset, Map<String, String> current) {
        Map<String, String> want = values(preset);
        if (want.isEmpty()) {
            return false;
        }
        for (Map.Entry<String, String> e : want.entrySet()) {
            String have = current.get(e.getKey());
            if (have != null && !same(have, e.getValue())) {
                return false;
            }
        }
        return true;
    }

    public static double toSlider(String path, double presetValue, double sliderMax) {
        return "menu_background_blurriness".equals(path) && sliderMax <= 1.0 ? presetValue / 10.0 : presetValue;
    }

    public static double fromSlider(String path, double sliderValue, double sliderMax) {
        return "menu_background_blurriness".equals(path) && sliderMax <= 1.0 ? Math.round(sliderValue * 1000.0) / 100.0 : sliderValue;
    }

    static boolean same(String a, String b) {
        if (a.equals(b)) {
            return true;
        }
        try {
            return Double.parseDouble(a) == Double.parseDouble(b);
        } catch (NumberFormatException e) {
            return false;
        }
    }
}
