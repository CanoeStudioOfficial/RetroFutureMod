package com.canoestudio.retrofuturegamedrops.sulfur;

import net.minecraft.util.IStringSerializable;

public enum Thickness implements IStringSerializable {
    TIP_MERGE, TIP, FRUSTUM, MIDDLE, BASE;

    @Override
    public String getName() {
        return name().toLowerCase(java.util.Locale.ROOT);
    }
}
