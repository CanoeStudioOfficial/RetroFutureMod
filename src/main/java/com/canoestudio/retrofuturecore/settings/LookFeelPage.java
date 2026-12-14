package com.canoestudio.retrofuturecore.settings;

import com.canoestudio.retrofuturecore.RetroFutureCore;
import com.canoestudio.retrofuturecore.CoreConfig;
import com.canoestudio.retrofuturecore.presentation.Contribution;
import com.canoestudio.retrofuturecore.presentation.GameVersion;
import com.canoestudio.retrofuturecore.presentation.LookArea;
import com.canoestudio.retrofuturecore.presentation.LookVersions;
import com.canoestudio.retrofuturecore.presentation.Presentation;
import com.canoestudio.retrofuturecore.presentation.PanoramaChoice;

import net.minecraftforge.common.config.ConfigCategory;
import net.minecraftforge.common.config.Configuration;
import net.minecraftforge.common.config.Property;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.TreeSet;

public final class LookFeelPage {

    public static final String ID = "retrofuturecore:lookandfeel";

    public static final String[] SECTIONS = {"loading", "title", "menus", "video", "chat", "debug", "toasts", "inventory", "music", "world",
            "features", "backports"};

    static final Map<String, String> KNOWN = new HashMap<String, String>();

    private static final Map<String, LookArea> CORE_AREAS = new HashMap<String, LookArea>();

    static {
        core("loadingScreens", "loading", LookArea.LOADING);
        core("startupScreen", "loading", LookArea.STARTUP);
        core("titleScreen", "title", LookArea.TITLE);
        core("splashes", "title", LookArea.SPLASHES);
        core("menus", "menus", LookArea.MENUS);
        core("optionsScreens", "menus", LookArea.OPTIONS);
        core("videoSettings", "video", LookArea.VIDEO);
        core("chat", "chat", LookArea.CHAT);
        core("debug", "debug", LookArea.DEBUG);
        core("toasts", "toasts", LookArea.TOASTS);
        core("inventory", "inventory", LookArea.INVENTORY);
        core("music", "music", LookArea.MUSIC);
        core("sky", "world", LookArea.SKY);
        core("wording", "world", LookArea.WORDING);
        KNOWN.put("retrofuturecore/textures/modernTextures", "world");
        CORE_AREAS.put("textures/modernTextures", LookArea.TEXTURES);
        KNOWN.put("retrofuturecore/presentation/panorama", "title");
        CORE_AREAS.put("presentation/panorama", LookArea.TITLE);
        // The top of the page, outside the sections.
        KNOWN.put("retrofuturecore/lookandfeel/newerLook", "");
        KNOWN.put("retrofuturecore/lookandfeel/newestLook", "");
        // HUD switches that follow no look version (hud/HudCompat), beside the single features.
        KNOWN.put("retrofuturecore/lookandfeel/airAfterSurfacing", "features");
        KNOWN.put("retrofuturecore/lookandfeel/hudModsStepAside", "features");
        // Not a look version: a way out for mods that crash while the inventory draws the player.
        KNOWN.put("retrofuturecore/lookandfeel/inventoryPlayer", "inventory");

        // The backports' switches as they are today.
        KNOWN.put("retrofuturetrailsandtales/lookandfeel/enabled", "backports");
        KNOWN.put("retrofuturetrailsandtales/lookandfeel/gameMusic", "music");
        KNOWN.put("retrofuturetrailsandtales/lookandfeel/biomeMusic", "music");
        KNOWN.put("retrofuturetrailsandtales/presentation1205/chunkToasts", "toasts");
        KNOWN.put("retrofuturetrailsandtales/presentation1205/lowDiskSpace", "toasts");
        KNOWN.put("retrofuturetrailsandtales/presentation1205/recoverWorld", "menus");
        KNOWN.put("retrofuturetrailsandtales/presentation1205/viossa", "world");
        KNOWN.put("retrofuturetrailsandtales/misc/effectParticles", "world");
        KNOWN.put("retrofuturelushcave/music/menuMusic", "music");
        KNOWN.put("retrofuturelushcave/music/gameMusic", "music");
        KNOWN.put("retrofuturelushcave/music/biomeMusic", "music");
        KNOWN.put("retrofuturenetherupdate/music/biomeMusic", "music");
        KNOWN.put("retrofuturenetherupdate/changes/lavaFog", "world");
        KNOWN.put("retrofutureupdateaquatic/water/underwaterFog", "world");
        KNOWN.put("retrofuturebuzzybees/tweaks/splashTexts", "title");
    }

    private static void core(String field, String section, LookArea area) {
        KNOWN.put("retrofuturecore/lookandfeel/" + field, section);
        CORE_AREAS.put("lookandfeel/" + field, area);
    }

    @Nullable
    private static SettingsModel.Page page;

    private LookFeelPage() {
    }

    private static String last(String path) {
        int dot = path.lastIndexOf('.');
        return (dot < 0 ? path : path.substring(dot + 1)).toLowerCase(Locale.ENGLISH);
    }

    @Nullable
    static String knownSection(String modid, String path, String name) {
        return KNOWN.get(modid + "/" + last(path) + "/" + name);
    }

    @Nullable
    public static LookArea area(SettingsModel.Entry e) {
        if (!RetroFutureCore.MOD_ID.equals(e.group.page.modid)) {
            return null;
        }
        return CORE_AREAS.get(last(e.group.path) + "/" + e.name);
    }

    @Nullable
    public static com.canoestudio.retrofuturecore.presentation.Feature feature(SettingsModel.Entry e) {
        if (!RetroFutureCore.MOD_ID.equals(e.group.page.modid) || !"features".equals(last(e.group.path))) {
            return null;
        }
        for (com.canoestudio.retrofuturecore.presentation.Feature f : com.canoestudio.retrofuturecore.presentation.Feature.values()) {
            if (f.field().equals(e.name)) {
                return f;
            }
        }
        return null;
    }

    public static boolean isMaster(SettingsModel.Entry e) {
        return RetroFutureCore.MOD_ID.equals(e.group.page.modid) && "lookandfeel".equals(last(e.group.path)) && "newerLook".equals(e.name);
    }

    @Nullable
    public static String versions(SettingsModel.Entry e) {
        if (e.lookSection == null || e.lookSection.isEmpty()) {
            return null;
        }
        LookArea area = area(e);
        if (area != null) {
            String r = LookVersions.range(LookVersions.of(area));
            return r.isEmpty() ? null : r;
        }
        com.canoestudio.retrofuturecore.presentation.Feature feature = feature(e);
        if (feature != null) {
            return feature.since().toString();
        }
        Family.Member m = Family.get(e.group.page.modid);
        return m != null && !m.version.isEmpty() ? m.version : null;
    }

    public static String versionList(SettingsModel.Entry e) {
        LookArea area = area(e);
        if (area == null) {
            return "";
        }
        StringBuilder b = new StringBuilder();
        for (GameVersion v : LookVersions.of(area)) {
            if (b.length() > 0) {
                b.append(", ");
            }
            b.append(v);
        }
        return b.toString();
    }

    static void prepare() {
        Configuration cfg = SettingsModel.configurationOf(RetroFutureCore.MOD_ID, CoreConfig.class);
        if (cfg == null) {
            return;
        }
        TreeSet<GameVersion> installed = new TreeSet<GameVersion>();
        TreeSet<GameVersion> panoramas = new TreeSet<GameVersion>();
        for (Contribution c : Presentation.installed()) {
            installed.add(c.version());
            if (LookVersions.hasPanorama(c)) {
                panoramas.add(c.version());
            }
        }
        choices(cfg, "lookandfeel", "newestLook", new String[] {"LATEST"}, installed);
        boolean custom = Presentation.customPanorama() != null || PanoramaChoice.folderHasFaces();
        choices(cfg, "presentation", "panorama", custom ? new String[] {"LATEST", "CUSTOM", "ROTATE", "1.12.2"}
                : new String[] {"LATEST", "ROTATE", "1.12.2"}, panoramas);
    }

    private static void choices(Configuration cfg, String category, String name, String[] first, TreeSet<GameVersion> versions) {
        Property p = null;
        for (String cat : cfg.getCategoryNames()) {
            if (last(cat).equals(category)) {
                ConfigCategory c = cfg.getCategory(cat);
                if (c.containsKey(name)) {
                    p = c.get(name);
                }
            }
        }
        if (p == null) {
            return;
        }
        List<String> values = new ArrayList<String>();
        for (String f : first) {
            values.add(f);
        }
        for (GameVersion v : versions) {
            values.add(v.toString());
        }
        String current = p.getString();
        boolean found = false;
        for (String v : values) {
            found |= v.equals(current);
        }
        if (!found) {
            // A saved value that names no installed version (or in other case) stays choosable, as it was saved.
            values.add(current);
        }
        p.setValidValues(values.toArray(new String[0]));
    }

    @Nullable
    private static SettingsModel.Page family;

    public static synchronized SettingsModel.Page familyPage() {
        if (family == null) {
            SettingsModel.Page core = RetroFutureSettings.page(RetroFutureCore.MOD_ID);
            SettingsModel.Page p = new SettingsModel.Page(RetroFutureCore.MOD_ID);
            if (core != null) {
                for (SettingsModel.Group g : core.groups) {
                    SettingsModel.Group c = new SettingsModel.Group(g.page, g.path, g.langKey, g.comment, g.parentLangKey, g.icon);
                    if (g.toggle != null && g.toggle.lookSection == null) {
                        c.toggle = g.toggle;
                    }
                    for (SettingsModel.Entry e : g.entries) {
                        if (e.lookSection == null) {
                            c.entries.add(e);
                        }
                    }
                    if (c.toggle != null || !c.entries.isEmpty()) {
                        p.groups.add(c);
                    }
                }
            }
            p.groups.addAll(page().groups);
            // Biome Weights last, inside the Family page (1.6.0): its groups keep their own page, so they stay open.
            SettingsModel.Page biomes = RetroFutureSettings.page(BiomeWeightsPage.ID);
            if (biomes != null) {
                p.groups.addAll(biomes.groups);
            }
            for (SettingsModel.Group g : p.groups) {
                p.entries.addAll(g.all());
            }
            family = p;
        }
        return family;
    }

    public static synchronized SettingsModel.Page page() {
        if (page == null) {
            page = build();
        }
        return page;
    }

    private static SettingsModel.Page build() {
        SettingsModel.Page p = new SettingsModel.Page(ID);
        Map<String, List<SettingsModel.Entry>> sections = new LinkedHashMap<String, List<SettingsModel.Entry>>();
        for (String s : SECTIONS) {
            sections.put(s, new ArrayList<SettingsModel.Entry>());
        }
        SettingsModel.Entry master = null;
        List<SettingsModel.Entry> top = new ArrayList<SettingsModel.Entry>();
        for (SettingsModel.Page other : RetroFutureSettings.pages()) {
            for (SettingsModel.Entry e : other.entries) {
                if (e.lookSection == null) {
                    continue;
                }
                if (isMaster(e)) {
                    master = e;
                } else if (e.lookSection.isEmpty()) {
                    top.add(e);
                } else {
                    List<SettingsModel.Entry> list = sections.get(e.lookSection);
                    if (list == null) {
                        list = sections.get("backports");
                    }
                    list.add(e);
                }
            }
        }
        SettingsModel.Group head = new SettingsModel.Group(p, "lookandfeel", "retrofuturecore.settings.look.master", "", null, "minecraft:item_frame");
        head.toggle = master;
        head.entries.addAll(top);
        p.groups.add(head);
        for (Map.Entry<String, List<SettingsModel.Entry>> s : sections.entrySet()) {
            if (s.getValue().isEmpty()) {
                continue;
            }
            SettingsModel.Group g = new SettingsModel.Group(p, "lookandfeel." + s.getKey(), "retrofuturecore.settings.look." + s.getKey(), "", null,
                    icon(s.getKey()));
            g.entries.addAll(s.getValue());
            p.groups.add(g);
        }
        for (SettingsModel.Group g : p.groups) {
            p.entries.addAll(g.all());
        }
        return p;
    }

    private static String icon(String section) {
        switch (section) {
            case "loading":
                return "minecraft:clock";
            case "title":
                return "minecraft:painting";
            case "menus":
                return "minecraft:stone_button";
            case "video":
                return "minecraft:ender_eye";
            case "chat":
                return "minecraft:writable_book";
            case "debug":
                return "minecraft:command_block";
            case "toasts":
                return "minecraft:bread";
            case "inventory":
                return "minecraft:chest";
            case "music":
                return "minecraft:jukebox";
            case "world":
                return "minecraft:grass";
            case "features":
                return "minecraft:compass";
            default:
                return "minecraft:book";
        }
    }
}
