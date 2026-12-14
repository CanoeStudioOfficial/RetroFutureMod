package com.canoestudio.retrofuturelushcave.common;

import net.minecraft.block.Block;
import net.minecraft.item.Item;
import net.minecraft.util.ResourceLocation;
import net.minecraftforge.fml.common.Loader;
import net.minecraftforge.fml.common.registry.ForgeRegistries;

import javax.annotation.Nullable;

public final class Owners {

    public static final String UPDATE_AQUATIC = "retrofutureupdateaquatic";

    public static final String VILLAGE_AND_PILLAGE = "retrofuturevillageandpillage";

    public static final String BUZZY_BEES = "retrofuturebuzzybees";

    public static final String NETHER_UPDATE = "retrofuturenetherupdate";

    public static final String GAME_DROPS = "retrofuturegamedrops";

    private Owners() {
    }

    public static void declare(boolean enabled, String... names) {
        String us = com.canoestudio.retrofuturelushcave.RetroFutureLushCave.MOD_ID;
        for (String n : names) {
            String had = com.canoestudio.retrofuturecore.ownership.BlockOwnership.owner(n);
            if (had != null && !had.equals(us)) {
                com.canoestudio.retrofuturelushcave.RetroFutureLushCave.LOGGER.warn(
                        "Block {} was declared for {} before this mod's pre-init; Core keeps that.", n, had);
            }
        }
        com.canoestudio.retrofuturecore.ownership.BlockOwnership.declare(us, names);
        com.canoestudio.retrofuturecore.ownership.BlockOwnership.provides(us, () -> enabled, names);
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
}
