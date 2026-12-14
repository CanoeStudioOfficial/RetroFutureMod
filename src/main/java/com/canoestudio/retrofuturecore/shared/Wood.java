package com.canoestudio.retrofuturecore.shared;

import net.minecraft.block.BlockPlanks;

import javax.annotation.Nullable;

public enum Wood {
    OAK("oak", BlockPlanks.EnumType.OAK, "planks_oak"),
    SPRUCE("spruce", BlockPlanks.EnumType.SPRUCE, "planks_spruce"),
    BIRCH("birch", BlockPlanks.EnumType.BIRCH, "planks_birch"),
    JUNGLE("jungle", BlockPlanks.EnumType.JUNGLE, "planks_jungle"),
    ACACIA("acacia", BlockPlanks.EnumType.ACACIA, "planks_acacia"),
    DARK_OAK("dark_oak", BlockPlanks.EnumType.DARK_OAK, "planks_big_oak");

    public final String name;

    public final BlockPlanks.EnumType planks;

    public final String planksTexture;

    Wood(String name, BlockPlanks.EnumType planks, String planksTexture) {
        this.name = name;
        this.planks = planks;
        this.planksTexture = planksTexture;
    }

    public int planksMeta() {
        return this.planks.getMetadata();
    }

    public boolean hasOwnRedstone() {
        return this != OAK;
    }

    @Nullable
    public static Wood of(BlockPlanks.EnumType type) {
        for (Wood wood : values()) {
            if (wood.planks == type) {
                return wood;
            }
        }
        return null;
    }
}
