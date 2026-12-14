package com.canoestudio.retrofuturegamedrops.sulfur;

import net.minecraft.util.IStringSerializable;

public enum PotentState implements IStringSerializable {
    DRY,
    WET,
    DORMANT,
    ERUPTING,
    CONTINUOUS;

    @Override
    public String getName() {
        return name().toLowerCase(java.util.Locale.ROOT);
    }

    public boolean erupts() {
        return this == ERUPTING || this == CONTINUOUS;
    }
}
