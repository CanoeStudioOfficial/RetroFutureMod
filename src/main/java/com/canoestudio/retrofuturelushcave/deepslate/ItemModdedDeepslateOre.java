package com.canoestudio.retrofuturelushcave.deepslate;

import net.minecraft.creativetab.CreativeTabs;
import net.minecraft.item.ItemBlock;
import net.minecraft.item.ItemStack;

import javax.annotation.Nullable;

public class ItemModdedDeepslateOre extends ItemBlock {

    private static final CreativeTabs[] NONE = new CreativeTabs[0];

    private final ModdedOres.Form form;

    ItemModdedDeepslateOre(BlockModdedDeepslateOre block) {
        super(block);
        this.form = block.form;
    }

    @Override
    public String getItemStackDisplayName(ItemStack stack) {
        return this.form.displayName();
    }

    @Nullable
    @Override
    public CreativeTabs getCreativeTab() {
        if (!this.form.confirmed) {
            return null;
        }
        ItemStack original = this.form.originalStack();
        CreativeTabs tab = original.isEmpty() ? null : original.getItem().getCreativeTab();
        return tab != null ? tab : CreativeTabs.BUILDING_BLOCKS;
    }

    @Override
    public CreativeTabs[] getCreativeTabs() {
        CreativeTabs tab = getCreativeTab();
        return tab == null ? NONE : new CreativeTabs[] {tab};
    }
}
