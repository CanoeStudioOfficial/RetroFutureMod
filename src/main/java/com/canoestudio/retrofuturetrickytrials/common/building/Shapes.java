package com.canoestudio.retrofuturetrickytrials.common.building;

import com.canoestudio.retrofuturecore.block.ModernWall;

import com.canoestudio.retrofuturetrickytrials.common.Content;

import net.minecraft.block.Block;
import net.minecraft.block.BlockSlab;
import net.minecraft.block.state.IBlockState;
import net.minecraft.item.Item;
import net.minecraft.item.ItemSlab;
import net.minecraftforge.registries.IForgeRegistry;

import javax.annotation.Nullable;

public final class Shapes {

    public final String prefix;
    @Nullable public final BlockShapedStairs stairs;
    @Nullable public final BlockShapedSlab.Half slab;
    @Nullable public final BlockShapedSlab.Double doubleSlab;
    @Nullable public final ModernWall wall;

    private Shapes(String prefix, BlockShapedStairs stairs, BlockShapedSlab.Half slab, BlockShapedSlab.Double doubleSlab,
                   ModernWall wall) {
        this.prefix = prefix;
        this.stairs = stairs;
        this.slab = slab;
        this.doubleSlab = doubleSlab;
        this.wall = wall;
    }

    public static Shapes register(IForgeRegistry<Block> registry, String prefix, Block base, boolean stairs, boolean slab,
                                  boolean wall) {
        IBlockState state = base.getDefaultState();
        String tool = base.getHarvestTool(state);
        BlockShapedStairs st = null;
        BlockShapedSlab.Half half = null;
        BlockShapedSlab.Double full = null;
        ModernWall wa = null;
        if (stairs) {
            st = Content.block(registry, prefix + "_stairs", new BlockShapedStairs(state), tool);
        }
        if (slab) {
            half = Content.block(registry, prefix + "_slab", new BlockShapedSlab.Half(base, state), tool);
            full = Content.block(registry, prefix + "_double_slab", new BlockShapedSlab.Double(base, state, half), tool);
            full.setCreativeTab(null);
            Content.ignoreProperties(half, BlockShapedSlab.VARIANT);
            Content.ignoreProperties(full, BlockShapedSlab.VARIANT);
        }
        if (wall) {
            // Backport Core's 1.16+ wall (low and tall sides), the family's one wall class (CORE_REQUESTS #8).
            wa = Content.block(registry, prefix + "_wall", new ModernWall(state), tool);
            Content.multipartFile(wa);
        }
        return new Shapes(prefix, st, half, full, wa);
    }

    public void registerItems(IForgeRegistry<Item> registry) {
        if (this.stairs != null) {
            Content.registerBlockItem(registry, this.stairs);
        }
        if (this.slab != null) {
            Content.blockItem(registry, this.slab, new ItemSlab(this.slab, (BlockSlab) this.slab, (BlockSlab) this.doubleSlab));
        }
        if (this.wall != null) {
            Content.registerBlockItem(registry, this.wall);
        }
    }
}
