package com.canoestudio.retrofuturegamedrops.poplar;

import net.minecraft.block.Block;
import net.minecraft.init.Blocks;
import net.minecraft.util.ResourceLocation;
import net.minecraftforge.fml.common.Loader;
import net.minecraftforge.fml.common.registry.ForgeRegistries;

import javax.annotation.Nullable;

final class LeafLitter {

    private static final ResourceLocation OWNER = new ResourceLocation(Owners.TRICKY_TRIALS, "leaf_litter");

    private LeafLitter() {
    }

    @Nullable
    static Block block() {
        if (!Loader.isModLoaded(Owners.TRICKY_TRIALS)) {
            return null;
        }
        Block b = ForgeRegistries.BLOCKS.getValue(OWNER);
        return b == null || b == Blocks.AIR || !OWNER.equals(b.getRegistryName()) ? null : b;
    }
}
