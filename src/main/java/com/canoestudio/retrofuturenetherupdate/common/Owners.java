package com.canoestudio.retrofuturenetherupdate.common;

import com.canoestudio.retrofuturecore.util.ModIds;

import net.minecraft.block.Block;
import net.minecraft.item.Item;
import net.minecraft.util.ResourceLocation;
import net.minecraftforge.fml.common.Loader;
import net.minecraftforge.fml.common.registry.ForgeRegistries;

import javax.annotation.Nullable;

/**
 * Lookups by registry name for things other mods of the family own, and for other streams' items.
 *
 * <h2>The rule</h2>
 * The mod that shipped a block first owns it (Rule 1). Nothing 1.16 added belongs to another family
 * mod, so this mod never registers copies; it only <i>uses</i> older mods' things (Village &amp;
 * Pillage's smithing table, campfire recipes, crossbow, composter, loom, blue ice) when they are
 * installed. The ownership table itself is RetroFutureCore's ({@code ownership.BlockOwnership}); this
 * class is the small by-name layer that never links against another mod's classes.
 */
public final class Owners {

    /** Owns the smithing table, campfire, lantern, crossbow, composter, loom and 1.13's stripped logs and blue ice. */
    public static final String VILLAGE_AND_PILLAGE = "village_and_pillage";

    /** Owns 1.13's blocks, and a copy of Village &amp; Pillage's 1.13 blocks when that is absent. */
    public static final String UPDATE_AQUATIC = "update_aquatic";

    /** Game Drops Backport: 26.x's drops (26.1's golden dandelion, which piglins love, and baby models). */
    public static final String GAME_DROPS = "game_drops";

    private Owners() {
    }

    /** @return true if the owning mod is installed, so its block is used and ours is never registered */
    public static boolean present(String owner) {
        return ModIds.loaded(owner);
    }

    /**
     * @return the block registered under {@code owner:name} if the owner is installed, else ours under
     * this mod's id; null if neither exists (the stream that would register ours is switched off)
     */
    @Nullable
    public static Block block(String owner, String name) {
        ResourceLocation id = present(owner) ? new ResourceLocation(owner, name) : Content.id(name);
        Block block = ForgeRegistries.BLOCKS.getValue(id);
        return block == null || !id.equals(block.getRegistryName()) ? null : block;
    }

    /** @return the item for {@code name} the same way as {@link #block}, or null */
    @Nullable
    public static Item item(String owner, String name) {
        ResourceLocation id = present(owner) ? new ResourceLocation(owner, name) : Content.id(name);
        Item item = ForgeRegistries.ITEMS.getValue(id);
        return item == null || !id.equals(item.getRegistryName()) ? null : item;
    }

    /**
     * Looks up another stream's item by name, so streams never link against each other's classes.
     *
     * @return this mod's item {@code name}, or null when its stream is switched off
     */
    @Nullable
    public static Item ours(String name) {
        Item item = ForgeRegistries.ITEMS.getValue(Content.id(name));
        return item == null || !Content.id(name).equals(item.getRegistryName()) ? null : item;
    }

    /** As {@link #ours(String)}, for blocks. */
    @Nullable
    public static Block ourBlock(String name) {
        Block block = ForgeRegistries.BLOCKS.getValue(Content.id(name));
        return block == null || !Content.id(name).equals(block.getRegistryName()) ? null : block;
    }

    /**
     * @return the first of these blocks that is registered ({@code "mod:name"} each), or null: for a block
     * this mod only uses and several mods may provide, owner first
     */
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

    /**
     * Blue ice for the basalt generator: RetroFutureCore's (its shared blocks, from Core 1.5.1), an older Village &amp;
     * Pillage's or Update Aquatic's, or another mod's.
     */
    public static final String[] BLUE_ICE = {"retrofuturecore:blue_ice", VILLAGE_AND_PILLAGE + ":blue_ice", UPDATE_AQUATIC + ":blue_ice",
            "futuremc:blue_ice"};
}
