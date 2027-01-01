package com.canoestudio.retrofuturecore.settings;

import com.canoestudio.retrofuturecore.util.ModIds;

import com.canoestudio.retrofuturecore.RetroFutureCore;

import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.common.config.Config;
import net.minecraftforge.common.config.ConfigManager;
import net.minecraftforge.common.config.Configuration;
import net.minecraftforge.fml.client.event.ConfigChangedEvent;
import net.minecraftforge.fml.common.Loader;
import net.minecraftforge.fml.common.eventhandler.Event;

import java.util.ArrayList;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

public final class RetroFutureSettings {

    private static final Map<String, Class<?>[]> REGISTERED = new LinkedHashMap<String, Class<?>[]>();
    private static final Map<String, Configuration> CONFIGURATIONS = new LinkedHashMap<String, Configuration>();
    private static final Map<String, String[]> CATEGORIES = new LinkedHashMap<String, String[]>();
    private static final Map<String, Map<String, String[]>> HINTS = new LinkedHashMap<String, Map<String, String[]>>();
    private static final Map<String, SettingsModel.Page> PAGES = new LinkedHashMap<String, SettingsModel.Page>();
    private static final Map<String, SettingsModel.Entry> BY_ID = new LinkedHashMap<String, SettingsModel.Entry>();
    private static boolean built;

    private RetroFutureSettings() {
    }

    public static synchronized void register(String modid, Class<?>... configClasses) {
        if (built) {
            RetroFutureCore.LOGGER.warn("Settings: {} registered after loading finished; ignored", modid);
            return;
        }
        REGISTERED.put(modid, configClasses);
    }

    public static synchronized void register(String modid, Configuration config, String... categories) {
        if (built) {
            RetroFutureCore.LOGGER.warn("Settings: {} registered after loading finished; ignored", modid);
            return;
        }
        CONFIGURATIONS.put(modid, config);
        CATEGORIES.put(modid, categories);
    }

    public static synchronized void hint(String modid, String path, String... hints) {
        Map<String, String[]> m = HINTS.get(modid);
        if (m == null) {
            m = new LinkedHashMap<String, String[]>();
            HINTS.put(modid, m);
        }
        m.put(path, hints);
    }

    public static synchronized void build() {
        if (built) {
            return;
        }
        built = true;
        LookFeelPage.prepare();
        Map<String, Class<?>[]> all = new LinkedHashMap<String, Class<?>[]>();
        for (Family.Member m : Family.MEMBERS) {
            if (ModIds.loaded(m.modid)) {
                all.put(m.modid, REGISTERED.containsKey(m.modid) ? REGISTERED.get(m.modid) : new Class<?>[0]);
            }
        }
        for (Map.Entry<String, Class<?>[]> e : REGISTERED.entrySet()) {
            if (!all.containsKey(e.getKey()) && ModIds.loaded(e.getKey())) {
                all.put(e.getKey(), e.getValue());
            }
        }
        for (String modid : CONFIGURATIONS.keySet()) {
            if (!all.containsKey(modid) && ModIds.loaded(modid)) {
                all.put(modid, new Class<?>[0]);
            }
        }
        for (Map.Entry<String, Class<?>[]> e : all.entrySet()) {
            SettingsModel.Page page;
            Configuration cfg = CONFIGURATIONS.get(e.getKey());
            if (cfg != null) {
                Map<String, String[]> hints = HINTS.get(e.getKey());
                page = SettingsModel.build(e.getKey(), cfg, CATEGORIES.get(e.getKey()),
                        hints == null ? new LinkedHashMap<String, String[]>() : hints);
            } else {
                Class<?>[] classes = e.getValue().length > 0 ? e.getValue() : ConfigManager.getModConfigClasses(e.getKey());
                page = SettingsModel.build(e.getKey(), classes);
            }
            PAGES.put(e.getKey(), page);
        }
        // Core's biomes.weights list is on its own page, one slider per installed biome (1.6.0).
        SettingsModel.Page biomes = BiomeWeightsPage.build(PAGES.get(RetroFutureCore.MOD_ID));
        if (biomes != null) {
            PAGES.put(BiomeWeightsPage.ID, biomes);
        }
        for (SettingsModel.Page page : PAGES.values()) {
            for (SettingsModel.Entry entry : page.entries) {
                BY_ID.put(entry.id, entry);
            }
        }
        RetroFutureCore.LOGGER.info("Settings: {} pages, {} settings", PAGES.size(), BY_ID.size());
    }

    static synchronized List<SettingsModel.Page> pages() {
        return new ArrayList<SettingsModel.Page>(PAGES.values());
    }

    public static synchronized SettingsModel.Page page(String modid) {
        return PAGES.get(modid);
    }

    public static synchronized Collection<String> modids() {
        return new ArrayList<String>(PAGES.keySet());
    }

    public static synchronized SettingsModel.Entry entry(String id) {
        return BY_ID.get(id);
    }

    public static Set<String> apply(Map<SettingsModel.Entry, String[]> changes, boolean worldRunning) {
        Map<String, Boolean> mods = new LinkedHashMap<String, Boolean>();
        for (Map.Entry<SettingsModel.Entry, String[]> c : changes.entrySet()) {
            SettingsModel.Entry e = c.getKey();
            String[] value = c.getValue();
            if (SettingsModel.same(value, e.get())) {
                continue;
            }
            String modid = e.group.page.modid;
            if (e.bound != null) {
                e.bound.set(value[0].trim());
                modid = e.bound.owner();
            } else if (e.type == SettingsModel.Type.LIST) {
                e.property.set(value);
            } else {
                e.property.set(e.type == SettingsModel.Type.INT || e.type == SettingsModel.Type.DOUBLE ? value[0].trim() : value[0]);
            }
            mods.put(modid, Boolean.TRUE.equals(mods.get(modid)) || e.restart);
        }
        for (Map.Entry<String, Boolean> m : mods.entrySet()) {
            String modid = m.getKey();
            try {
                Configuration cfg = CONFIGURATIONS.get(modid);
                if (cfg != null) {
                    if (cfg.hasChanged()) {
                        cfg.save();
                    }
                } else {
                    ConfigManager.sync(RetroFutureCore.MOD_ID, Config.Type.INSTANCE);
                }
            } catch (RuntimeException ex) {
                RetroFutureCore.LOGGER.error("Settings: saving {} failed", modid, ex);
            }
            ConfigChangedEvent event = new ConfigChangedEvent.OnConfigChangedEvent(RetroFutureCore.MOD_ID, null, worldRunning, m.getValue());
            MinecraftForge.EVENT_BUS.post(event);
            if (event.getResult() != Event.Result.DENY) {
                MinecraftForge.EVENT_BUS.post(new ConfigChangedEvent.PostConfigChangedEvent(RetroFutureCore.MOD_ID, null, worldRunning, m.getValue()));
            }
        }
        return new LinkedHashSet<String>(mods.keySet());
    }
}
