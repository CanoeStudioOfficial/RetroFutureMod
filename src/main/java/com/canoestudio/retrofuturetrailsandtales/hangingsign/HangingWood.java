package com.canoestudio.retrofuturetrailsandtales.hangingsign;

import com.canoestudio.retrofuturetrailsandtales.ModConfig;
import com.canoestudio.retrofuturetrailsandtales.common.Owners;

import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraftforge.fml.common.Loader;

import javax.annotation.Nullable;

public enum HangingWood {
    OAK("oak", "hanging_sign", null, 0),
    SPRUCE("spruce", "hanging_sign", null, 1),
    BIRCH("birch", "hanging_sign", null, 2),
    JUNGLE("jungle", "hanging_sign", null, 3),
    ACACIA("acacia", "hanging_sign", null, 4),
    DARK_OAK("dark_oak", "hanging_sign", null, 5),
    CHERRY("cherry", "cherry_wood_hanging_sign", null, -1),
    BAMBOO("bamboo", "bamboo_wood_hanging_sign", null, -1),
    CRIMSON("crimson", "nether_wood_hanging_sign", Owners.NETHER_UPDATE, -1),
    WARPED("warped", "nether_wood_hanging_sign", Owners.NETHER_UPDATE, -1),
    MANGROVE("mangrove", "hanging_sign", Owners.WILD_UPDATE, -1),
    POPLAR("poplar", "hanging_sign", Owners.GAME_DROPS, -1);

    public final String name;
    public final String soundSet;
    @Nullable
    public final String mod;
    private final int vanillaMeta;

    HangingWood(String name, String soundSet, @Nullable String mod, int vanillaMeta) {
        this.name = name;
        this.soundSet = soundSet;
        this.mod = mod;
        this.vanillaMeta = vanillaMeta;
    }

    public boolean present() {
        if (this == CHERRY) {
            return ModConfig.cherry.enabled;
        }
        if (this == BAMBOO) {
            return ModConfig.bamboo.enabled;
        }
        return this.mod == null || Loader.isModLoaded(this.mod);
    }

    @Nullable
    public ItemStack log() {
        switch (this) {
            case CHERRY:
                return stack(Owners.ours("stripped_cherry_log"));
            case BAMBOO:
                return stack(Owners.ours("stripped_bamboo_block"));
            case CRIMSON:
                return stack(Owners.theirs(this.mod, "stripped_crimson_stem"));
            case WARPED:
                return stack(Owners.theirs(this.mod, "stripped_warped_stem"));
            case MANGROVE:
                return stack(Owners.theirs(this.mod, "stripped_mangrove_log"));
            case POPLAR:
                return stack(Owners.theirs(this.mod, "stripped_poplar_log"));
            default:
                Item stripped = Owners.theirs("retrofuturecore", "stripped_" + this.name + "_log");
                if (stripped == null) {
                    stripped = Owners.theirs(Owners.VILLAGE_AND_PILLAGE, "stripped_" + this.name + "_log");
                }
                if (stripped == null) {
                    stripped = Owners.theirs(Owners.UPDATE_AQUATIC, "stripped_" + this.name + "_log");
                }
                return stack(stripped);
        }
    }

    @Nullable
    private static ItemStack stack(@Nullable Item item) {
        return item == null ? null : new ItemStack(item);
    }
}
