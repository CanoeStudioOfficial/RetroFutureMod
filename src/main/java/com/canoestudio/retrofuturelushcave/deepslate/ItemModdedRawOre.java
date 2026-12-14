package com.canoestudio.retrofuturelushcave.deepslate;

import net.minecraft.creativetab.CreativeTabs;
import net.minecraft.item.Item;
import net.minecraft.item.ItemBlock;
import net.minecraft.item.ItemStack;

public class ItemModdedRawOre extends Item {

    private static final CreativeTabs[] NONE = new CreativeTabs[0];

    final ModdedRawOres.Metal metal;

    ItemModdedRawOre(ModdedRawOres.Metal metal) {
        this.metal = metal;
    }

    public ModdedRawOres.Metal metal() {
        return this.metal;
    }

    @Override
    public CreativeTabs getCreativeTab() {
        return this.metal.active() ? CreativeTabs.MATERIALS : null;
    }

    @Override
    public CreativeTabs[] getCreativeTabs() {
        CreativeTabs tab = getCreativeTab();
        return tab == null ? NONE : new CreativeTabs[] {tab};
    }

    @Override
    public String getItemStackDisplayName(ItemStack stack) {
        return ModdedRawOres.displayName(getTranslationKey(stack), this.metal, false);
    }

    public static class RawBlockItem extends ItemBlock {

        final ModdedRawOres.Metal metal;

        RawBlockItem(net.minecraft.block.Block block, ModdedRawOres.Metal metal) {
            super(block);
            this.metal = metal;
        }

        @Override
        public CreativeTabs getCreativeTab() {
            return this.metal.active() ? CreativeTabs.BUILDING_BLOCKS : null;
        }

        @Override
        public CreativeTabs[] getCreativeTabs() {
            CreativeTabs tab = getCreativeTab();
            return tab == null ? NONE : new CreativeTabs[] {tab};
        }

        @Override
        public String getItemStackDisplayName(ItemStack stack) {
            return ModdedRawOres.displayName(getTranslationKey(stack), this.metal, true);
        }
    }

    public static boolean isRawBlock(net.minecraft.block.Block b) {
        Item i = Item.getItemFromBlock(b);
        return i instanceof RawBlockItem;
    }
}
