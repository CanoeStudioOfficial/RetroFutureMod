package com.canoestudio.retrofuturecore.block;

import net.minecraft.util.IStringSerializable;
import net.minecraft.util.text.ITextComponent;
import net.minecraft.util.text.TextComponentTranslation;

public enum TestBlockMode implements IStringSerializable {
    START("start"),
    LOG("log"),
    FAIL("fail"),
    ACCEPT("accept");

    private final String name;

    TestBlockMode(String name) {
        this.name = name;
    }

    @Override
    public String getName() {
        return this.name;
    }

    public ITextComponent displayName() {
        return new TextComponentTranslation("test_block.mode." + this.name);
    }

    public String detailedKey() {
        return "test_block.mode_info." + this.name;
    }

    public static TestBlockMode byName(String name, TestBlockMode fallback) {
        for (TestBlockMode m : values()) {
            if (m.name.equals(name)) {
                return m;
            }
        }
        return fallback;
    }

    public static TestBlockMode byId(int id) {
        TestBlockMode[] all = values();
        return id >= 0 && id < all.length ? all[id] : START;
    }
}
