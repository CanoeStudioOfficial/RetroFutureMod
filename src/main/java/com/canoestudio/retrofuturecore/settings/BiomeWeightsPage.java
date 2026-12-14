package com.canoestudio.retrofuturecore.settings;

import com.canoestudio.retrofuturecore.RetroFutureCore;
import com.canoestudio.retrofuturecore.worldgen.BiomeWeights;

import net.minecraftforge.common.config.Configuration;
import net.minecraftforge.common.config.Property;
import net.minecraftforge.fml.common.Loader;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public final class BiomeWeightsPage {

    public static final String ID = "retrofuturecore:biomeweights";

    static final String CATEGORY = "general.biomes";
    static final String KEY = "weights";

    public static final double SLIDER_MAX = 5.0D;
    public static final double[] STOPS = SliderStops.of(new double[] {0.0D, 0.25D, 1.0D, SLIDER_MAX}, new int[] {100, 20, 4});
    static final double MAX = 1000.0D;

    private BiomeWeightsPage() {
    }

    @Nullable
    static SettingsModel.Page build(@Nullable SettingsModel.Page core) {
        Configuration cfg = SettingsModel.configurationOf(RetroFutureCore.MOD_ID, com.canoestudio.retrofuturecore.CoreConfig.class);
        if (cfg == null || !cfg.hasCategory(CATEGORY) || !cfg.getCategory(CATEGORY).containsKey(KEY)) {
            return null;
        }
        Property list = cfg.getCategory(CATEGORY).get(KEY);
        SettingsModel.Page page = new SettingsModel.Page(ID);
        Map<String, SettingsModel.Group> groups = new LinkedHashMap<String, SettingsModel.Group>();
        // By dimension (the tabs), then family order, then any other mod's in registration order.
        for (BiomeWeights.Dimension d : BiomeWeights.Dimension.values()) {
            for (Family.Member m : Family.MEMBERS) {
                for (BiomeWeights.Registered r : BiomeWeights.registered()) {
                    if (r.modid.equals(m.modid) && r.dimension() == d) {
                        add(page, groups, list, r);
                    }
                }
            }
            for (BiomeWeights.Registered r : BiomeWeights.registered()) {
                if (Family.get(r.modid) == null && r.dimension() == d) {
                    add(page, groups, list, r);
                }
            }
        }
        if (page.groups.isEmpty()) {
            return null;
        }
        for (SettingsModel.Group g : page.groups) {
            page.entries.addAll(g.all());
        }
        if (core != null) {
            for (Iterator<SettingsModel.Group> it = core.groups.iterator(); it.hasNext(); ) {
                SettingsModel.Group g = it.next();
                if (CATEGORY.equals(g.path)) {
                    core.entries.removeAll(g.all());
                    it.remove();
                }
            }
        }
        return page;
    }

    private static void add(SettingsModel.Page page, Map<String, SettingsModel.Group> groups, Property list, BiomeWeights.Registered r) {
        if (!Loader.isModLoaded(r.modid)) {
            return;
        }
        String path = "biomes." + r.dimension().name().toLowerCase(java.util.Locale.ENGLISH) + "." + r.modid;
        SettingsModel.Group g = groups.get(path);
        if (g == null) {
            Family.Member m = Family.get(r.modid);
            String key = m != null ? m.nameKey() : "retrofuturecore.settings.biomes.mod." + r.modid;
            g = new SettingsModel.Group(page, path, key, "", null, r.icon);
            groups.put(path, g);
            page.groups.add(g);
        }
        g.entries.add(entry(g, list, r));
    }

    private static SettingsModel.Entry entry(SettingsModel.Group g, Property list, BiomeWeights.Registered r) {
        // A property of its own for the row's name, range and default; never saved anywhere.
        Property p = new Property(r.modid + ":" + r.biome, BiomeWeights.format(r.defaultWeight), Property.Type.DOUBLE);
        p.setDefaultValue(BiomeWeights.format(r.defaultWeight));
        p.setMinValue(0.0D);
        p.setMaxValue(MAX);
        p.setRequiresWorldRestart(list.requiresWorldRestart());
        p.setComment(list.getComment());
        SettingsModel.Hints hints = new SettingsModel.Hints();
        hints.newChunks = true;
        return new SettingsModel.Entry(g, p, hints, langKey(r), new Line(list, r));
    }

    public static String langKey(BiomeWeights.Registered r) {
        return "retrofuturecore.settings.biomes." + r.modid + "." + r.biome;
    }

    public static BiomeWeights.Dimension dimension(SettingsModel.Group g) {
        String[] parts = g.path.split("\\.");
        try {
            return BiomeWeights.Dimension.valueOf(parts[1].toUpperCase(java.util.Locale.ENGLISH));
        } catch (RuntimeException e) {
            return BiomeWeights.Dimension.OVERWORLD;
        }
    }

    public static List<BiomeWeights.Dimension> dimensions(SettingsModel.Page page) {
        List<BiomeWeights.Dimension> out = new ArrayList<BiomeWeights.Dimension>();
        for (SettingsModel.Group g : page.groups) {
            if (!out.contains(dimension(g))) {
                out.add(dimension(g));
            }
        }
        return out;
    }

    @Nullable
    public static BiomeWeights.Registered biome(SettingsModel.Entry e) {
        return e.bound instanceof Line ? ((Line) e.bound).biome : null;
    }

    static final class Line implements SettingsModel.Bound {
        final Property list;
        final BiomeWeights.Registered biome;

        Line(Property list, BiomeWeights.Registered biome) {
            this.list = list;
            this.biome = biome;
        }

        @Override
        public String get() {
            return BiomeWeights.format(BiomeWeights.parse(this.list.getStringList(), this.biome.modid, this.biome.biome,
                    this.biome.defaultWeight, null));
        }

        @Override
        public void set(String value) {
            this.list.set(BiomeWeights.with(this.list.getStringList(), this.biome.modid, this.biome.biome,
                    BiomeWeights.format(Double.parseDouble(value))));
        }

        @Override
        public String owner() {
            return RetroFutureCore.MOD_ID;
        }

        @Override
        public double sliderMax() {
            return SLIDER_MAX;
        }

        @Override
        public double[] sliderStops() {
            return STOPS;
        }
    }
}
