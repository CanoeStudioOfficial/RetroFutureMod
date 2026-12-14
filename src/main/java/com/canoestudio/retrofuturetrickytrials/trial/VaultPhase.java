package com.canoestudio.retrofuturetrickytrials.trial;

import net.minecraft.util.IStringSerializable;

public enum VaultPhase implements IStringSerializable {
    INACTIVE("inactive", 6),
    ACTIVE("active", 12),
    UNLOCKING("unlocking", 12),
    EJECTING("ejecting", 12);

    private final String name;
    public final int light;

    VaultPhase(String name, int light) {
        this.name = name;
        this.light = light;
    }

    @Override
    public String getName() {
        return this.name;
    }
}
