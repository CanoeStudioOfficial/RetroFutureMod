package com.canoestudio.retrofuturecore.speleothem;

import net.minecraft.util.IStringSerializable;

public enum Thickness implements IStringSerializable {
    TIP_MERGE("tip_merge"), TIP("tip"), FRUSTUM("frustum"), MIDDLE("middle"), BASE("base");

    private final String name;

    Thickness(String name) {
        this.name = name;
    }

    @Override
    public String getName() {
        return this.name;
    }

    @Override
    public String toString() {
        return this.name;
    }
}
