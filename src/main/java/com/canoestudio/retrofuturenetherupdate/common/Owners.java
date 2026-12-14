package com.canoestudio.retrofuturenetherupdate.common;

import net.minecraft.block.Block;
import net.minecraft.item.Item;
import net.minecraft.util.ResourceLocation;
import net.minecraftforge.fml.common.Loader;
import net.minecraftforge.fml.common.registry.ForgeRegistries;

import javax.annotation.Nullable;

public final class Owners {

    public static final String VILLAGE_AND_PILLAGE = "retrofuturevillageandpillage";

    public static final String UPDATE_AQUATIC = "retrofutureupdateaquatic";

    public static final String GAME_DROPS = "retrofuturegamedrops";

    private Owners() {
    }

    public static boolean present(String owner) {
        return Loader.isModLoaded(owner);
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
    public static Item ours(String name) {
        Item item = ForgeRegistries.ITEMS.getValue(Content.id(name));
        return item == null || !Content.id(name).equals(item.getRegistryName()) ? null : item;
    }

    @Nullable
    public static Block ourBlock(String name) {
        Block block = ForgeRegistries.BLOCKS.getValue(Content.id(name));
        return block == null || !Content.id(name).equals(block.getRegistryName()) ? null : block;
    }

    @Nullable
    public static Block first(String... ids) {
        for (String name : ids) {
            ResourceLocation id = new ResourceLocation(name);
            Block block = ForgeRegistries.BLOCKS.getValue(id);
            if (block != null && id.equals(block.getRegistryName())) {
                return block;
            }
        }
        return null;
    }

    public static final String[] BLUE_ICE = {"retrofuturecore:blue_ice", VILLAGE_AND_PILLAGE + ":blue_ice", UPDATE_AQUATIC + ":blue_ice",
            "futuremc:blue_ice"};
}
