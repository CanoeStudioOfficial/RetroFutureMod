package com.canoestudio.retrofuturevillageandpillage.building;

import net.minecraft.util.ResourceLocation;

import com.canoestudio.retrofuturevillageandpillage.RetroFutureVillageAndPillage;

public enum SignWood {
    SPRUCE("spruce", 1, "planks_spruce"),
    BIRCH("birch", 2, "planks_birch"),
    JUNGLE("jungle", 3, "planks_jungle"),
    ACACIA("acacia", 4, "planks_acacia"),
    DARK_OAK("dark_oak", 5, "planks_big_oak");

    public final String name;

    public final int planksMeta;

    public final String planksTexture;

    public final ResourceLocation texture;

    SignWood(String name, int planksMeta, String planksTexture) {
        this.name = name;
        this.planksMeta = planksMeta;
        this.planksTexture = planksTexture;
        this.texture = new ResourceLocation(RetroFutureVillageAndPillage.MOD_ID, "textures/entity/signs/" + name + ".png");
    }
}
