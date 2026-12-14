package com.canoestudio.retrofuturetrailsandtales.smithing;

import com.canoestudio.retrofuturetrailsandtales.common.Owners;

import net.minecraft.init.Blocks;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;

import javax.annotation.Nullable;

public enum Templates {

    NETHERITE_UPGRADE("netherite_upgrade", null, "minecraft:netherrack"),
    COAST("coast", false, "minecraft:cobblestone"),
    DUNE("dune", false, "minecraft:sandstone"),
    EYE("eye", false, "minecraft:end_stone"),
    HOST("host", false, "minecraft:hardened_clay"),
    RAISER("raiser", false, "minecraft:hardened_clay"),
    RIB("rib", true, "minecraft:netherrack"),
    SENTRY("sentry", false, "minecraft:cobblestone"),
    SHAPER("shaper", false, "minecraft:hardened_clay"),
    SILENCE("silence", true, Owners.CAVES_AND_CLIFFS + ":cobbled_deepslate"),
    SNOUT("snout", true, Owners.NETHER_UPDATE + ":blackstone"),
    SPIRE("spire", true, "minecraft:purpur_block"),
    TIDE("tide", true, "minecraft:prismarine"),
    VEX("vex", true, "minecraft:cobblestone"),
    WARD("ward", true, Owners.CAVES_AND_CLIFFS + ":cobbled_deepslate"),
    WAYFINDER("wayfinder", true, "minecraft:hardened_clay"),
    WILD("wild", false, "minecraft:mossy_cobblestone");

    public final String pattern;
    @Nullable
    public final Boolean exclusive;
    public final String duplicatesWith;

    @Nullable
    Item item;

    Templates(String pattern, @Nullable Boolean exclusive, String duplicatesWith) {
        this.pattern = pattern;
        this.exclusive = exclusive;
        this.duplicatesWith = duplicatesWith;
    }

    public boolean isTrim() {
        return this != NETHERITE_UPGRADE;
    }

    public String itemName() {
        return isTrim() ? this.pattern + "_armor_trim_smithing_template" : "netherite_upgrade_smithing_template";
    }

    @Nullable
    public Item item() {
        return this.item;
    }

    @Nullable
    public static Templates of(ItemStack stack) {
        if (stack.isEmpty()) {
            return null;
        }
        for (Templates t : values()) {
            if (t.item != null && t.item == stack.getItem()) {
                return t;
            }
        }
        return null;
    }

    ItemStack duplicationBlock() {
        String[] id = this.duplicatesWith.split(":");
        if ("minecraft".equals(id[0])) {
            net.minecraft.block.Block b = net.minecraft.block.Block.getBlockFromName(this.duplicatesWith);
            return b == null || b == Blocks.AIR ? ItemStack.EMPTY : new ItemStack(b, 1, 0);
        }
        Item theirs = Owners.theirs(id[0], id[1]);
        return theirs == null ? ItemStack.EMPTY : new ItemStack(theirs);
    }
}
