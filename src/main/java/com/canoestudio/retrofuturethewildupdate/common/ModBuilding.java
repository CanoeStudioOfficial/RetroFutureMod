package com.canoestudio.retrofuturethewildupdate.common;

import com.canoestudio.retrofuturecore.waterlog.Waterloggable;

import net.minecraft.block.Block;
import net.minecraft.block.BlockSlab;
import net.minecraft.block.BlockStairs;
import net.minecraft.block.BlockWall;
import net.minecraft.block.SoundType;
import net.minecraft.block.material.MapColor;
import net.minecraft.block.material.Material;
import net.minecraft.block.properties.IProperty;
import net.minecraft.block.properties.PropertyEnum;
import net.minecraft.block.state.BlockStateContainer;
import net.minecraft.block.state.IBlockState;
import net.minecraft.creativetab.CreativeTabs;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.util.IStringSerializable;
import net.minecraft.util.NonNullList;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.IBlockAccess;
import net.minecraft.world.World;

import java.util.Random;

public final class ModBuilding {

    private ModBuilding() {
    }

    public static class Stairs extends BlockStairs implements Waterloggable {
        public Stairs(IBlockState base) {
            super(base);
            this.useNeighborBrightness = true;
        }
    }

    public static class Wall extends BlockWall implements Waterloggable {
        private final MapColor color;

        public Wall(Block base, MapColor color) {
            super(base);
            this.color = color;
        }

        @Override
        @SuppressWarnings("deprecation")
        public String getLocalizedName() {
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

        @Override
        @SuppressWarnings("deprecation")
        public MapColor getMapColor(IBlockState state, IBlockAccess world, BlockPos pos) {
            return this.color;
        }
    }

    public abstract static class Slab extends BlockSlab implements Waterloggable {

        @Override
        public boolean canHoldWater(IBlockState state, IBlockAccess world, BlockPos pos) {
            return !isDouble();
        }

        public static final PropertyEnum<Variant> VARIANT = PropertyEnum.create("variant", Variant.class);

        public enum Variant implements IStringSerializable {
            DEFAULT;

            @Override
            public String getName() {
                return "default";
            }
        }

        protected Block half;

        protected Slab(Material material, MapColor color, float hardness, float resistance, SoundType sound) {
            super(material, color);
            this.setHardness(hardness);
            // Stored tripled and reported fifthed: this makes getExplosionResistance return 1.19's number.
            this.setResistance(resistance * 5.0F / 3.0F);
            this.setSoundType(sound);
            IBlockState state = this.blockState.getBaseState().withProperty(VARIANT, Variant.DEFAULT);
            if (!isDouble()) {
                state = state.withProperty(HALF, EnumBlockHalf.BOTTOM);
            }
            this.setDefaultState(state);
            this.useNeighborBrightness = !isDouble();
        }

        @Override
        protected BlockStateContainer createBlockState() {
            return isDouble() ? new BlockStateContainer(this, VARIANT) : new BlockStateContainer(this, HALF, VARIANT);
        }

        @Override
        public String getTranslationKey(int meta) {
            return getTranslationKey();
        }

        @Override
        public IProperty<?> getVariantProperty() {
            return VARIANT;
        }

        @Override
        public Comparable<?> getTypeForItem(ItemStack stack) {
            return Variant.DEFAULT;
        }

        @Override
        @SuppressWarnings("deprecation")
        public IBlockState getStateFromMeta(int meta) {
            IBlockState state = getDefaultState();
            if (!isDouble()) {
                state = state.withProperty(HALF, (meta & 8) != 0 ? EnumBlockHalf.TOP : EnumBlockHalf.BOTTOM);
            }
            return state;
        }

        @Override
        public int getMetaFromState(IBlockState state) {
            return !isDouble() && state.getValue(HALF) == EnumBlockHalf.TOP ? 8 : 0;
        }

        @Override
        public Item getItemDropped(IBlockState state, Random rand, int fortune) {
            return Item.getItemFromBlock(this.half);
        }

        @Override
        public ItemStack getItem(World world, BlockPos pos, IBlockState state) {
            return new ItemStack(this.half);
        }

        @Override
        public int damageDropped(IBlockState state) {
            return 0;
        }

        public static class Half extends Slab {
            public Half(Material material, MapColor color, float hardness, float resistance, SoundType sound) {
                super(material, color, hardness, resistance, sound);
                this.half = this;
            }

            @Override
            public boolean isDouble() {
                return false;
            }
        }

        public static class Double extends Slab {
            public Double(Half half, Material material, MapColor color, float hardness, float resistance, SoundType sound) {
                super(material, color, hardness, resistance, sound);
                this.half = half;
            }

            @Override
            public boolean isDouble() {
                return true;
            }
        }
    }
}
