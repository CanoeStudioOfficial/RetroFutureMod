package com.canoestudio.retrofuturecore.presentation;

import javax.annotation.Nullable;

public enum LoadingRevision {

    CLASSIC("1.12.2", true),
    TEXT_1_13("1.13", true),
    GRID_1_14("1.14", true),
    DATA_1_16("1.16", true),
    PANORAMA_1_20_5("1.20.5", false),
    BORDERLESS_1_21("1.21", false),
    SPAWN_VIEW_1_21_9("1.21.9", false);

    private final GameVersion since;
    private final boolean coreDraws;

    LoadingRevision(String since, boolean coreDraws) {
        this.since = GameVersion.parse(since);
        this.coreDraws = coreDraws;
    }

    public GameVersion since() {
        return this.since;
    }

    public boolean coreDraws() {
        return this.coreDraws;
    }

    public static LoadingRevision forVersion(GameVersion version) {
        LoadingRevision found = CLASSIC;
        for (LoadingRevision r : values()) {
            if (version.isAtLeast(r.since)) {
                found = r;
            }
        }
        return found;
    }

    public LoadingRevision drawableFallback() {
        for (int i = ordinal(); i >= 0; i--) {
            if (values()[i].coreDraws) {
                return values()[i];
            }
        }
        return CLASSIC;
    }

    @Nullable
    public static LoadingRevision byName(String name) {
        for (LoadingRevision r : values()) {
            if (r.name().equalsIgnoreCase(name)) {
                return r;
            }
        }
        return null;
    }
}
