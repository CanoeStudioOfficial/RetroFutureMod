package com.canoestudio.retrofuturetrickytrials.copper;

import net.minecraft.block.material.MapColor;

public enum CopperStage {
    UNAFFECTED("", MapColor.ADOBE),
    EXPOSED("exposed_", MapColor.SILVER_STAINED_HARDENED_CLAY),
    WEATHERED("weathered_", MapColor.CYAN),
    OXIDIZED("oxidized_", MapColor.CYAN);

    public final String prefix;
    public final MapColor color;

    CopperStage(String prefix, MapColor color) {
        this.prefix = prefix;
        this.color = color;
    }

    public String blockName() {
        return this == UNAFFECTED ? "copper_block" : this.prefix + "copper";
    }

    public String name(String shape) {
        return this.prefix + shape;
    }
}
