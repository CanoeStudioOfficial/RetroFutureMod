package com.canoestudio.retrofuturevillageandpillage.building;

import net.minecraft.block.BlockStandingSign;
import net.minecraft.block.BlockWallSign;
import net.minecraft.block.SoundType;
import net.minecraft.block.state.IBlockState;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;

import java.util.Random;

public final class BlockWoodSign {

    private BlockWoodSign() {
    }

    public static SignWood woodOf(net.minecraft.block.Block block) {
        if (block instanceof Standing) {
            return ((Standing) block).wood;
        }
        if (block instanceof Wall) {
            return ((Wall) block).wood;
        }
        return null;
    }

    public static final class Standing extends BlockStandingSign implements com.canoestudio.retrofuturecore.waterlog.Waterloggable {
        final SignWood wood;

        Standing(SignWood wood) {
            this.wood = wood;
            setHardness(1.0F);
            setSoundType(SoundType.WOOD);
            disableStats();
        }

        @Override
        public TileEntity createNewTileEntity(World world, int meta) {
            return new TileEntityWoodSign();
        }

        @Override
        public Item getItemDropped(IBlockState state, Random rand, int fortune) {
            return BuildingContent.signItem(this.wood);
        }

        @Override
        public ItemStack getItem(World world, BlockPos pos, IBlockState state) {
            return new ItemStack(BuildingContent.signItem(this.wood));
        }
    }

    public static final class Wall extends BlockWallSign implements com.canoestudio.retrofuturecore.waterlog.Waterloggable {
        final SignWood wood;

        Wall(SignWood wood) {
            this.wood = wood;
            setHardness(1.0F);
            setSoundType(SoundType.WOOD);
            disableStats();
        }

        @Override
        public TileEntity createNewTileEntity(World world, int meta) {
            return new TileEntityWoodSign();
        }

        @Override
        public Item getItemDropped(IBlockState state, Random rand, int fortune) {
            return BuildingContent.signItem(this.wood);
        }

        @Override
        public ItemStack getItem(World world, BlockPos pos, IBlockState state) {
            return new ItemStack(BuildingContent.signItem(this.wood));
        }
    }
}
