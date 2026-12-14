package com.canoestudio.retrofuturetrickytrials.common;

import com.canoestudio.retrofuturecore.ownership.BlockOwnership;

import net.minecraft.block.Block;
import net.minecraft.item.Item;
import net.minecraft.potion.Potion;
import net.minecraft.util.ResourceLocation;
import net.minecraftforge.fml.common.Loader;
import net.minecraftforge.fml.common.registry.ForgeRegistries;

import javax.annotation.Nullable;

public final class Owners {

    public static final String UPDATE_AQUATIC = "retrofutureupdateaquatic";
    public static final String VILLAGE_AND_PILLAGE = "retrofuturevillageandpillage";
    public static final String BUZZY_BEES = "retrofuturebuzzybees";
    public static final String NETHER_UPDATE = "retrofuturenetherupdate";
    public static final String CAVES_AND_CLIFFS = "retrofuturelushcave";
    public static final String WILD_UPDATE = "retrofuturethewildupdate";
    public static final String TRAILS_AND_TALES = "retrofuturetrailsandtales";
    public static final String GAME_DROPS = "retrofuturegamedrops";

    public static final String[] OXIDATION = {"", "exposed_", "weathered_", "oxidized_"};

    private Owners() {
    }

    public static boolean present(String owner) {
        return Loader.isModLoaded(owner);
    }

    public static boolean copy(String path) {
        return BlockOwnership.shouldRegister(Content.MOD_ID, path);
    }

    @Nullable
    public static Block block(String path) {
        return BlockOwnership.resolve(path, Content.MOD_ID);
    }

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

    @Nullable
    public static Item ours(String name) {
        return exact(ForgeRegistries.ITEMS.getValue(Content.id(name)), Content.id(name));
    }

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
