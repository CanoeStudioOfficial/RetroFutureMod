package com.canoestudio.retrofuturecore.presentation;

import com.canoestudio.retrofuturecore.CoreConfig;

public enum LookArea {

    LOADING("loadingScreens", "1.13", "1.14", "1.16", "1.20.5", "1.21", "1.21.9"),
    STARTUP("startupScreen", "1.14", "1.16", "1.17"),
    TITLE("titleScreen", "1.13", "1.14", "1.19.4", "1.20", "1.20.5"),
    SPLASHES("splashes"),
    MENUS("menus", "1.13", "1.14", "1.15", "1.15.2", "1.16", "1.17", "1.19.1", "1.19.4", "1.20", "1.20.2", "1.20.5", "1.21", "1.21.2", "1.21.6", "1.21.9", "1.21.11", "26.4"),
    OPTIONS("optionsScreens", "1.14", "1.16", "1.16.4", "1.18", "1.19.3", "1.19.4", "1.20.2", "1.20.5", "1.21.9"),
    VIDEO("videoSettings", "1.13", "1.14", "1.21.6", "1.21.11", "26.3", "26.4"),
    CHAT("chat", "1.13", "1.14", "1.16"),
    DEBUG("debug", "1.20.2", "1.21.9", "1.21.11", "26.1", "26.3"),
    TOASTS("toasts", "1.13", "1.21.6", "26.2"),
    INVENTORY("inventory", "1.16", "1.18", "1.19.3", "1.20.2", "1.20.5", "1.21.2", "1.21.11", "26.3", "26.4"),
    MUSIC("music", "1.14", "1.21.6"),
    SKY("sky", "1.21.2", "26.1", "26.4"),
    WORDING("wording", "1.20.2"),
    TEXTURES("modernTextures", "1.14", "1.19.3");

    private final String field;
    private final GameVersion[] coreVersions;

    LookArea(String field, String... coreVersions) {
        this.field = field;
        this.coreVersions = new GameVersion[coreVersions.length];
        for (int i = 0; i < coreVersions.length; i++) {
            this.coreVersions[i] = GameVersion.parse(coreVersions[i]);
        }
    }

    public String field() {
        return this.field;
    }

    public GameVersion[] coreVersions() {
        return this.coreVersions.clone();
    }

    public boolean switchOn() {
        CoreConfig.LookAndFeelSettings s = CoreConfig.lookAndFeel;
        switch (this) {
            case LOADING:
                return s.loadingScreens;
            case STARTUP:
                return s.startupScreen;
            case TITLE:
                return s.titleScreen;
            case SPLASHES:
                return s.splashes;
            case MENUS:
                return s.menus;
            case OPTIONS:
                return s.optionsScreens;
            case VIDEO:
                return s.videoSettings;
            case CHAT:
                return s.chat;
            case DEBUG:
                return s.debug;
            case TOASTS:
                return s.toasts;
            case INVENTORY:
                return s.inventory;
            case MUSIC:
                return s.music;
            case SKY:
                return s.sky;
            case WORDING:
                return s.wording;
            case TEXTURES:
                return CoreConfig.textures.modernTextures;
            default:
                return true;
        }
    }

    public static LookArea ofAsset(String path) {
        String p = path.toLowerCase(java.util.Locale.ROOT);
        if (p.startsWith("textures/gui/title/mojang")) {
            return STARTUP;
        }
        if (p.startsWith("textures/gui/title/")) {
            return TITLE;
        }
        if (p.contains("toast") || p.contains("music_notes")) {
            return TOASTS;
        }
        if (p.contains("/container/") || p.contains("recipe_book") || p.contains("recipe_button") || p.contains("slot_highlight")) {
            return INVENTORY;
        }
        if (p.startsWith("textures/gui/") || p.startsWith("texts/credits") || p.startsWith("texts/postcredits")) {
            return MENUS;
        }
        return TEXTURES;
    }
}
