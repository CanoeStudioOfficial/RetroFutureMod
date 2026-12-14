package com.canoestudio.retrofuturevillageandpillage.building;

import net.minecraft.block.Block;
import net.minecraft.block.BlockWall;
import net.minecraft.block.state.IBlockState;
import net.minecraft.creativetab.CreativeTabs;
import net.minecraft.item.ItemStack;
import net.minecraft.util.NonNullList;

public final class BlockBuildingWall extends BlockWall implements com.canoestudio.retrofuturecore.waterlog.Waterloggable {

    BlockBuildingWall(Block base) {
        super(base);
    }

    @Override
    @SuppressWarnings("deprecation")
    public String getLocalizedName() {
        // Vanilla's appends ".normal", the name of the cobblestone variant.
        return net.minecraft.util.text.translation.I18n.translateToLocal(getTranslationKey() + ".name");
    }

    @Override
    public void getSubBlocks(CreativeTabs tab, NonNullList<ItemStack> items) {
        items.add(new ItemStack(this));
    }

    @Override
    public int damageDropped(IBlockState state) {
        return 0;
    }

    @Override
    @SuppressWarnings("deprecation")
    public IBlockState getStateFromMeta(int meta) {
        return getDefaultState();
    }

    @Override
    public int getMetaFromState(IBlockState state) {
        return 0;
    }
}
