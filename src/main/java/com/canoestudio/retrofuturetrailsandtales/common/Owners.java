package com.canoestudio.retrofuturetrailsandtales.common;

import com.canoestudio.retrofuturecore.ownership.BlockOwnership;
import com.canoestudio.retrofuturetrailsandtales.RetroFutureTrailsAndTales;

import net.minecraft.block.Block;
import net.minecraft.item.Item;
import net.minecraft.util.ResourceLocation;
import net.minecraftforge.fml.common.Loader;
import net.minecraftforge.fml.common.registry.ForgeRegistries;

import javax.annotation.Nullable;

public final class Owners {

    public static final String UPDATE_AQUATIC = "updateaquaticbackport";
    public static final String VILLAGE_AND_PILLAGE = "villagerbackport";
    public static final String BUZZY_BEES = "buzzybeesbackport";
    public static final String NETHER_UPDATE = "netherupdatebackport";
    public static final String CAVES_AND_CLIFFS = "cavesandcliffsbackport";
    public static final String WILD_UPDATE = "wildupdatebackport";
    public static final String GAME_DROPS = "gamedropsbackport";

    private Owners() {
    }

    public static boolean present(String owner) {
        return Loader.isModLoaded(owner);
    }

    public static boolean shouldRegisterCopy(String path) {
        return BlockOwnership.shouldRegister(RetroFutureTrailsAndTales.MOD_ID, path);
    }

    @Nullable
    public static Block block(String owner, String name) {
        ResourceLocation id = present(owner) ? new ResourceLocation(owner, name) : Content.id(name);
        Block block = ForgeRegistries.BLOCKS.getValue(id);
        return block == null || !id.equals(block.getRegistryName()) ? null : block;
    }

    @Nullable
    public static Item item(String owner, String name) {
        ResourceLocation id = present(owner) ? new ResourceLocation(owner, name) : Content.id(name);
        Item item = ForgeRegistries.ITEMS.getValue(id);
        return item == null || !id.equals(item.getRegistryName()) ? null : item;
    }

    @Nullable
    public static Item theirs(String owner, String name) {
        if (!present(owner)) {
            return null;
        }
        ResourceLocation id = new ResourceLocation(owner, name);
        Item item = ForgeRegistries.ITEMS.getValue(id);
        return item == null || !id.equals(item.getRegistryName()) ? null : item;
    }

    @Nullable
    public static Block theirBlock(String owner, String name) {
        if (!present(owner)) {
            return null;
        }
        ResourceLocation id = new ResourceLocation(owner, name);
        Block block = ForgeRegistries.BLOCKS.getValue(id);
        return block == null || !id.equals(block.getRegistryName()) ? null : block;
    }

    @Nullable
    public static Item ours(String name) {
        Item item = ForgeRegistries.ITEMS.getValue(Content.id(name));
        return item == null || !Content.id(name).equals(item.getRegistryName()) ? null : item;
    }

    @Nullable
    public static Block ourBlock(String name) {
        Block block = ForgeRegistries.BLOCKS.getValue(Content.id(name));
        return block == null || !Content.id(name).equals(block.getRegistryName()) ? null : block;
    }
}
