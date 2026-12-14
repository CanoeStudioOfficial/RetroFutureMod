package com.canoestudio.retrofuturevillageandpillage.building;

import net.minecraft.block.Block;
import net.minecraft.block.BlockSlab;
import net.minecraft.block.properties.IProperty;
import net.minecraft.block.properties.PropertyEnum;
import net.minecraft.block.state.BlockStateContainer;
import net.minecraft.block.state.IBlockState;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.util.IStringSerializable;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;

import java.util.Random;

public abstract class BlockBuildingSlab extends BlockSlab implements com.canoestudio.retrofuturecore.waterlog.Waterloggable {

    @Override
    public boolean canHoldWater(net.minecraft.block.state.IBlockState state, net.minecraft.world.IBlockAccess world, net.minecraft.util.math.BlockPos pos) {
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

    Block half;

    BlockBuildingSlab(Block base, IBlockState baseState) {
        super(baseState.getMaterial(), base.getMapColor(baseState, null, null));
        // 1.14 copies each new slab's strength from its block; the fields are protected, so this
        // reads them back through the getters that expose them. Resistance is stored tripled and
        // reported fifthed, hence the conversion.
        setHardness(base.getBlockHardness(baseState, null, null));
        setResistance(base.getExplosionResistance(null) * 5.0F / 3.0F);
        setSoundType(base.getSoundType());

        IBlockState state = this.blockState.getBaseState().withProperty(VARIANT, Variant.DEFAULT);
        if (!isDouble()) {
            state = state.withProperty(HALF, EnumBlockHalf.BOTTOM);
        }
        setDefaultState(state);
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

    public static final class Half extends BlockBuildingSlab {
        Half(Block base, IBlockState baseState) {
            super(base, baseState);
            this.half = this;
        }

        @Override
        public boolean isDouble() {
            return false;
        }
    }

    public static final class Double extends BlockBuildingSlab {
        Double(Block base, IBlockState baseState, Half half) {
            super(base, baseState);
            this.half = half;
        }

        @Override
        public boolean isDouble() {
            return true;
        }
    }
}
