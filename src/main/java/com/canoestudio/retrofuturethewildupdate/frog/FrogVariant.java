package com.canoestudio.retrofuturethewildupdate.frog;

import com.canoestudio.retrofuturethewildupdate.common.Content;

import net.minecraft.util.ResourceLocation;

public enum FrogVariant {
    TEMPERATE("temperate", "ochre_froglight"),
    WARM("warm", "pearlescent_froglight"),
    COLD("cold", "verdant_froglight");

    private static final FrogVariant[] BY_ID = values();

    public final String id;
    public final String froglight;
    public final ResourceLocation texture;

    FrogVariant(String name, String froglight) {
        this.id = "minecraft:" + name;
        this.froglight = froglight;
        this.texture = Content.id("textures/entity/frog/" + name + "_frog.png");
    }

    public static FrogVariant byIndex(int index) {
        return index >= 0 && index < BY_ID.length ? BY_ID[index] : TEMPERATE;
    }

    @javax.annotation.Nullable
    public static FrogVariant byIdOrNull(String id) {
        for (FrogVariant v : BY_ID) {
            if (v.id.equals(id) || v.id.equals("minecraft:" + id)) {
                return v;
            }
        }
        return null;
    }

    public static FrogVariant byId(String id) {
        for (FrogVariant v : BY_ID) {
            if (v.id.equals(id) || v.id.equals("minecraft:" + id)) {
                return v;
            }
        }
        return TEMPERATE;
    }
}
