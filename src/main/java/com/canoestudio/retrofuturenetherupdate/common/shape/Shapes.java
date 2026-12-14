package com.canoestudio.retrofuturenetherupdate.common.shape;

import com.canoestudio.retrofuturecore.waterlog.Waterloggable;

import net.minecraft.block.Block;
import net.minecraft.block.BlockButtonStone;
import net.minecraft.block.BlockButtonWood;
import net.minecraft.block.BlockPressurePlate;
import net.minecraft.block.BlockRotatedPillar;
import net.minecraft.block.BlockStairs;
import net.minecraft.block.BlockWall;
import net.minecraft.block.SoundType;
import net.minecraft.block.material.MapColor;
import net.minecraft.block.material.Material;
import net.minecraft.block.state.IBlockState;
import net.minecraft.creativetab.CreativeTabs;
import net.minecraft.item.ItemStack;
import net.minecraft.util.NonNullList;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.IBlockAccess;

public final class Shapes {

    private Shapes() {
    }

    public static <B extends Block> B strength(B block, float hardness, float blast) {
        block.setHardness(hardness);
        block.setResistance(blast * 5.0F / 3.0F);
        return block;
    }

    public static class Plain extends Block {
        public Plain(Material material, MapColor color, float hardness, float resistance, SoundType sound) {
            super(material, color);
            strength(this, hardness, resistance);
            setSoundType(sound);
        }
    }

    public static class Pillar extends BlockRotatedPillar {
        private final MapColor color;

        public Pillar(Material material, MapColor color, float hardness, float resistance, SoundType sound) {
            super(material, color);
            this.color = color;
            strength(this, hardness, resistance);
            setSoundType(sound);
            // BlockRotatedPillar leaves the first axis (X) as the default; logs, stems and chains stand upright.
            setDefaultState(this.blockState.getBaseState().withProperty(AXIS, net.minecraft.util.EnumFacing.Axis.Y));
        }

        @Override
        @SuppressWarnings("deprecation")
        public MapColor getMapColor(IBlockState state, IBlockAccess world, BlockPos pos) {
            return this.color;
        }
    }

    public static final class Stairs extends BlockStairs implements Waterloggable {
        public Stairs(IBlockState base) {
            super(base);
            this.useNeighborBrightness = true;
        }
    }

    public static final class Wall extends BlockWall implements Waterloggable {
        public Wall(Block base) {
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

    public static final class StoneButton extends BlockButtonStone {
        public StoneButton() {
            strength(this, 0.5F, 0.5F);
            setSoundType(SoundType.STONE);
        }
    }

    public static final class WoodButton extends BlockButtonWood {
        public WoodButton() {
            strength(this, 0.5F, 0.5F);
            setSoundType(SoundType.WOOD);
        }
    }

    public static final class PressurePlate extends BlockPressurePlate {
        private final MapColor color;

        public PressurePlate(Material material, MapColor color, Sensitivity sensitivity, SoundType sound) {
            super(material, sensitivity);
            this.color = color;
            strength(this, 0.5F, 0.5F);
            setSoundType(sound);
        }

        @Override
        @SuppressWarnings("deprecation")
        public MapColor getMapColor(IBlockState state, IBlockAccess world, BlockPos pos) {
            return this.color;
        }
    }

    public static final class Door extends net.minecraft.block.BlockDoor {
        private net.minecraft.item.Item item;

        public Door(Material material, SoundType sound, float hardness) {
            super(material);
            strength(this, hardness, hardness);
            setSoundType(sound);
        }

        public void setItem(net.minecraft.item.Item item) {
            this.item = item;
        }

        @Override
        public net.minecraft.item.Item getItemDropped(IBlockState state, java.util.Random rand, int fortune) {
            return state.getValue(HALF) == EnumDoorHalf.UPPER ? net.minecraft.init.Items.AIR : this.item;
        }

        @Override
        public ItemStack getItem(net.minecraft.world.World world, BlockPos pos, IBlockState state) {
            return new ItemStack(this.item);
        }
    }

    public static final class Trapdoor extends net.minecraft.block.BlockTrapDoor implements Waterloggable {
        public Trapdoor(Material material, SoundType sound, float hardness) {
            super(material);
            strength(this, hardness, hardness);
            setSoundType(sound);
        }
    }

    public static final class Fence extends net.minecraft.block.BlockFence implements Waterloggable {
        public Fence(Material material, MapColor color, SoundType sound, float hardness, float blast) {
            super(material, color);
            strength(this, hardness, blast);
            setSoundType(sound);
        }
    }

    public static final class FenceGate extends net.minecraft.block.BlockFenceGate {
        private final MapColor color;

        public FenceGate(MapColor color, SoundType sound, float hardness, float blast) {
            super(net.minecraft.block.BlockPlanks.EnumType.OAK);
            this.color = color;
            strength(this, hardness, blast);
            setSoundType(sound);
        }

        @Override
        @SuppressWarnings("deprecation")
        public MapColor getMapColor(IBlockState state, IBlockAccess world, BlockPos pos) {
            return this.color;
        }
    }
}
