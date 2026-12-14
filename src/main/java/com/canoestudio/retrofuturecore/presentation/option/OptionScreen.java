package com.canoestudio.retrofuturecore.presentation.option;

import com.canoestudio.retrofuturecore.presentation.GameVersion;

import javax.annotation.Nullable;

public enum OptionScreen {
    OPTIONS("1.12.2", null, true),
    VIDEO("1.12.2", null, true),
    CONTROLS("1.12.2", null, true),
    CHAT("1.12.2", null, true),
    SOUNDS("1.12.2", null, true),
    SKIN("1.12.2", null, true),
    ACCESSIBILITY("1.14", CHAT, true),
    MOUSE("1.14", CONTROLS, true),
    KEY_BINDS("1.18", CONTROLS, false),
    ONLINE("1.18", OPTIONS, true),
    FONT("1.20.5", OPTIONS, false);

    private final GameVersion since;
    @Nullable
    private final OptionScreen fallback;
    private final boolean built;

    OptionScreen(String since, @Nullable OptionScreen fallback, boolean built) {
        this.since = GameVersion.parse(since);
        this.fallback = fallback;
        this.built = built;
    }

    public GameVersion since() {
        return this.since;
    }

    @Nullable
    public OptionScreen fallback() {
        return this.fallback;
    }

    public OptionScreen resolve(GameVersion newest) {
        OptionScreen s = this;
        while ((!s.built || !newest.isAtLeast(s.since)) && s.fallback != null) {
            s = s.fallback;
        }
        return s;
    }
}
