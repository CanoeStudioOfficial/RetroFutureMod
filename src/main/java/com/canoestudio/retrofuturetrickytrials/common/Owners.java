package com.canoestudio.retrofuturetrickytrials.common;

import com.canoestudio.retrofuturetrickytrials.RetroFutureTrickyTrials;

import com.canoestudio.retrofuturecore.util.ModIds;

import com.canoestudio.retrofuturecore.ownership.BlockOwnership;

import net.minecraft.block.Block;
import net.minecraft.item.Item;
import net.minecraft.potion.Potion;
import net.minecraft.util.ResourceLocation;
import net.minecraftforge.fml.common.Loader;
import net.minecraftforge.fml.common.registry.ForgeRegistries;

import javax.annotation.Nullable;

/**
 * Who owns the things from older updates this mod needs (family Rule 1), and the lookups for them.
 *
 * <h2>The rule</h2>
 * The mod for the version line in which a thing first shipped owns it. When the owner is installed this
 * mod registers nothing for it and uses the owner's; when it is not, this mod registers its own copy
 * under its own id, with the same states and metadata, so the owner can later rename it in place.
 * Blocks go through RetroFutureCore's {@link BlockOwnership}; items and effects are looked up here by name,
 *
 * <h2>Core's tables</h2>
 * Caves &amp; Cliffs' tuff and copper set are in Core's {@code BlockOwnership} table, and the items and effects
 * this mod copies (copper ingot, raw copper, honeycomb, Bad Omen) in its {@code ItemOwnership}
 * (RetroFutureCore 1.2.0, CORE_REQUESTS #1). Caves &amp; Cliffs hands a switched-off stream's blocks to a
 * pseudo-owner, so {@link BlockOwnership#owner} can return one; ask {@link #present} or {@link #copy}, never
 * compare an owner with a mod id. When an owner is added to a world that has our copies, Core renames them
 * ({@code ownership.CopyRemapping}, #2).
 */
public final class Owners {

    public static final String UPDATE_AQUATIC = "update_aquatic";
    /** Bad Omen, raids, Raid Omen; the loom, smithing table, lantern, composter. The ominous bottle is ours (1.21). */
    public static final String VILLAGE_AND_PILLAGE = "village_and_pillage";
    /** Honeycomb (copper waxing), bees. */
    public static final String BUZZY_BEES = "buzzy_bees";
    /** Netherite, chains, crimson and warped wood. */
    public static final String NETHER_UPDATE = "nether_update";
    /** Copper, tuff, the lightning rod, moss. */
    public static final String CAVES_AND_CLIFFS = "lush_caves";
    /** Mangrove wood and swamps, chest boats. */
    public static final String WILD_UPDATE = "wild_update";
    /** Decorated pots and sherds, armor trims, hanging signs, cherry and bamboo wood, camels. */
    public static final String TRAILS_AND_TALES = "trails_and_tales";
    /** Game Drops Backport (26.x): poplar, the dappled forest. */
    public static final String GAME_DROPS = "game_drops";

    /** The four oxidation stages, in order, as vanilla names their blocks' prefixes. */
    public static final String[] OXIDATION = {"", "exposed_", "weathered_", "oxidized_"};

    private Owners() {
    }

    /** @return true if the owning mod is installed */
    public static boolean present(String owner) {
        return ModIds.loaded(owner);
    }

    /** @return true if this mod should register its own copy of an owned block */
    public static boolean copy(String path) {
        return BlockOwnership.shouldRegister(RetroFutureTrickyTrials.MODULE_ID, path);
    }

    /** @return the owner's block if it provides it, else ours; null if neither is registered */
    @Nullable
    public static Block block(String path) {
        return BlockOwnership.resolve(path, RetroFutureTrickyTrials.MODULE_ID);
    }

    /**
     * @return the item {@code owner:name} if the owner is installed and has it, else ours under this mod's
     * id; null if neither exists
     */
    @Nullable
    public static Item item(String owner, String name) {
        if (present(owner)) {
            Item theirs = exact(ForgeRegistries.ITEMS.getValue(new ResourceLocation(owner, name)), new ResourceLocation(owner, name));
            if (theirs != null) {
                return theirs;
            }
        }
        return ours(name);
    }

    /**
     * As {@link #item}, for effects. The family registers its effects under {@code minecraft:} (current Java's ids), so
     * that is looked at first; {@code owner:name} is an older owner jar's.
     */
    @Nullable
    public static Potion effect(String owner, String name) {
        ResourceLocation vanilla = new ResourceLocation("minecraft", name);
        Potion modern = ForgeRegistries.POTIONS.getValue(vanilla);
        if (modern != null && vanilla.equals(modern.getRegistryName())) {
            return modern;
        }
        if (present(owner)) {
            ResourceLocation id = new ResourceLocation(owner, name);
            Potion theirs = ForgeRegistries.POTIONS.getValue(id);
            if (theirs != null && id.equals(theirs.getRegistryName())) {
                return theirs;
            }
        }
        Potion ours = ForgeRegistries.POTIONS.getValue(Content.id(name));
        return ours != null && Content.id(name).equals(ours.getRegistryName()) ? ours : null;
    }

    /**
     * Looks up another stream's item by name, so streams never link against each other's classes.
     *
     * @return this mod's item {@code name}, or null when its stream is switched off
     */
    @Nullable
    public static Item ours(String name) {
        return exact(ForgeRegistries.ITEMS.getValue(Content.id(name)), Content.id(name));
    }

    /** As {@link #ours(String)}, for blocks. */
    @Nullable
    public static Block ourBlock(String name) {
        Block block = ForgeRegistries.BLOCKS.getValue(Content.id(name));
        return block == null || !Content.id(name).equals(block.getRegistryName()) ? null : block;
    }

    @Nullable
    private static Item exact(@Nullable Item item, ResourceLocation id) {
        return item == null || !id.equals(item.getRegistryName()) ? null : item;
    }
}