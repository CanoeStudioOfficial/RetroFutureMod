package com.canoestudio.retrofuturevillageandpillage.trade;

import com.canoestudio.retrofuturecore.presentation.GameVersion;
import com.canoestudio.retrofuturecore.presentation.Presentation;

import javax.annotation.Nullable;

public enum TradeVersion {
    V1_14("1.14"),
    V1_15("1.15"),
    V1_17("1.17"),
    V1_19("1.19"),
    V1_20("1.20"),
    V1_21("1.21"),
    V26("26.1"),
    V26_4("26.4");

    private final GameVersion from;

    @Nullable
    private static TradeVersion override;

    TradeVersion(String from) {
        this.from = GameVersion.parse(from);
    }

    public static TradeVersion current() {
        if (override != null) {
            return override;
        }
        return of(Presentation.installedNewest());
    }

    public static TradeVersion of(GameVersion version) {
        TradeVersion out = V1_14;
        for (TradeVersion v : values()) {
            if (version.isAtLeast(v.from)) {
                out = v;
            }
        }
        return out;
    }

    public boolean atLeast(TradeVersion other) {
        return ordinal() >= other.ordinal();
    }

    public static void override(@Nullable TradeVersion version) {
        override = version;
    }
}
