package com.canoestudio.retrofuturetrailsandtales.sniffer;

import net.minecraft.block.properties.PropertyEnum;
import net.minecraft.util.IStringSerializable;

public enum Half implements IStringSerializable {
    LOWER("lower"),
    UPPER("upper");

    public static final PropertyEnum<Half> PROPERTY = PropertyEnum.create("half", Half.class);

    private final String name;

    Half(String name) {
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
