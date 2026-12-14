package com.canoestudio.retrofutureupdateaquatic.blocks;

import net.minecraft.block.BlockShulkerBox;
import net.minecraft.block.SoundType;
import net.minecraft.block.material.MapColor;
import net.minecraft.block.state.IBlockState;
import net.minecraft.item.EnumDyeColor;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.IBlockAccess;
import net.minecraft.world.World;

public final class BlockUndyedShulkerBox extends BlockShulkerBox {

    BlockUndyedShulkerBox() {
        super(EnumDyeColor.PURPLE);
        setHardness(2.0F);
        setSoundType(SoundType.STONE);
    }

    @Override
    public TileEntity createNewTileEntity(World world, int meta) {
        return new TileEntityUndyedShulkerBox();
    }

    @Override
    @SuppressWarnings("deprecation")
    public MapColor getMapColor(IBlockState state, IBlockAccess world, BlockPos pos) {
        return MapColor.PURPLE;
    }
}
