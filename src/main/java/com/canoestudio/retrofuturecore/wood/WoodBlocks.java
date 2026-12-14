package com.canoestudio.retrofuturecore.wood;

import com.canoestudio.retrofuturecore.waterlog.Waterloggable;

import net.minecraft.block.Block;
import net.minecraft.block.BlockButtonWood;
import net.minecraft.block.BlockDoor;
import net.minecraft.block.BlockFence;
import net.minecraft.block.BlockFenceGate;
import net.minecraft.block.BlockPlanks;
import net.minecraft.block.BlockPressurePlate;
import net.minecraft.block.BlockRotatedPillar;
import net.minecraft.block.BlockSlab;
import net.minecraft.block.BlockStairs;
import net.minecraft.block.BlockTrapDoor;
import net.minecraft.block.SoundType;
import net.minecraft.block.material.MapColor;
import net.minecraft.block.material.Material;
import net.minecraft.block.properties.IProperty;
import net.minecraft.block.properties.PropertyEnum;
import net.minecraft.block.state.BlockStateContainer;
import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.EnumHand;
import net.minecraft.util.IStringSerializable;
import net.minecraft.util.SoundCategory;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.IBlockAccess;
import net.minecraft.world.World;

import javax.annotation.Nullable;
import java.util.Random;

public final class WoodBlocks {

    private WoodBlocks() {
    }

    public static class Planks extends Block {
        public Planks(WoodKind kind) {
            super(Material.WOOD, kind.planksColor);
            setHardness(2.0F);
            setResistance(5.0F);
            setSoundType(kind.sound);
        }
    }

    public static class Log extends BlockRotatedPillar {
        private final MapColor top;
        private final MapColor side;

        public Log(WoodKind kind, MapColor top, MapColor side, SoundType sound) {
            super(Material.WOOD, side);
            this.top = top;
            this.side = side;
            setHardness(2.0F);
            setSoundType(sound);
            // BlockRotatedPillar leaves the first axis value (x) as the default; upright, as vanilla logs.
            setDefaultState(this.blockState.getBaseState().withProperty(AXIS, EnumFacing.Axis.Y));
        }

        @Override
        @SuppressWarnings("deprecation")
        public MapColor getMapColor(IBlockState state, IBlockAccess world, BlockPos pos) {
            return state.getValue(AXIS) == EnumFacing.Axis.Y ? this.top : this.side;
        }

        @Override
        public boolean canSustainLeaves(IBlockState state, IBlockAccess world, BlockPos pos) {
            return true;
        }

        @Override
        public boolean isWood(IBlockAccess world, BlockPos pos) {
            return true;
        }

        @Override
        public void breakBlock(World world, BlockPos pos, IBlockState state) {
            if (world.isAreaLoaded(pos.add(-8, -8, -8), pos.add(8, 8, 8))) {
                for (BlockPos at : BlockPos.getAllInBoxMutable(pos.add(-7, -7, -7), pos.add(7, 7, 7))) {
                    IBlockState near = world.getBlockState(at);
                    if (near.getBlock().isLeaves(near, world, at)) {
                        near.getBlock().beginLeavesDecay(near, world, at.toImmutable());
                    }
                }
            }
        }
    }

    public static class Stairs extends BlockStairs {
        public Stairs(WoodKind kind, IBlockState planks) {
            super(planks);
            setHardness(2.0F);
            setResistance(5.0F);
            setSoundType(kind.sound);
            this.useNeighborBrightness = true;
        }
    }

    public static class WetStairs extends Stairs implements Waterloggable {
        public WetStairs(WoodKind kind, IBlockState planks) {
            super(kind, planks);
        }
    }

    public abstract static class Slab extends BlockSlab {

        public static final PropertyEnum<Variant> VARIANT = PropertyEnum.create("variant", Variant.class);

        public enum Variant implements IStringSerializable {
            DEFAULT;

            @Override
            public String getName() {
                return "default";
            }
        }

        protected Block half;

        Slab(WoodKind kind) {
            super(Material.WOOD, kind.planksColor);
            setHardness(2.0F);
            setResistance(5.0F);
            setSoundType(kind.sound);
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

        public static class Half extends Slab {
            public Half(WoodKind kind) {
                super(kind);
                this.half = this;
            }

            @Override
            public boolean isDouble() {
                return false;
            }
        }

        public static class Double extends Slab {
            public Double(WoodKind kind, Half half) {
                super(kind);
                this.half = half;
            }

            @Override
            public boolean isDouble() {
                return true;
            }
        }

        public static final class WetHalf extends Half implements Waterloggable {
            public WetHalf(WoodKind kind) {
                super(kind);
            }
        }

        public static final class WetDouble extends Double implements Waterloggable {
            public WetDouble(WoodKind kind, Half half) {
                super(kind, half);
            }

            @Override
            public boolean canHoldWater(IBlockState state, IBlockAccess world, BlockPos pos) {
                return false;
            }
        }
    }

    public static class Fence extends BlockFence {
        public Fence(WoodKind kind) {
            super(Material.WOOD, kind.planksColor);
            setHardness(2.0F);
            setResistance(5.0F);
            setSoundType(kind.sound);
        }
    }

    public static class WetFence extends Fence implements Waterloggable {
        public WetFence(WoodKind kind) {
            super(kind);
        }
    }

    public static class FenceGate extends BlockFenceGate {
        private final WoodKind kind;

        public FenceGate(WoodKind kind) {
            super(BlockPlanks.EnumType.OAK);
            this.kind = kind;
            setHardness(2.0F);
            setResistance(5.0F);
            setSoundType(kind.sound);
        }

        @Override
        @SuppressWarnings("deprecation")
        public MapColor getMapColor(IBlockState state, IBlockAccess world, BlockPos pos) {
            return this.kind.planksColor;
        }

        @Override
        public boolean onBlockActivated(World world, BlockPos pos, IBlockState state, EntityPlayer player, EnumHand hand,
                                        EnumFacing facing, float hitX, float hitY, float hitZ) {
            if (state.getValue(OPEN)) {
                state = state.withProperty(OPEN, false);
            } else {
                EnumFacing look = EnumFacing.fromAngle(player.rotationYaw);
                if (state.getValue(FACING) == look.getOpposite()) {
                    state = state.withProperty(FACING, look);
                }
                state = state.withProperty(OPEN, true);
            }
            world.setBlockState(pos, state, 10);
            playSound(world, player, pos, state.getValue(OPEN));
            return true;
        }

        @Override
        public void neighborChanged(IBlockState state, World world, BlockPos pos, Block block, BlockPos from) {
            if (world.isRemote) {
                return;
            }
            boolean powered = world.isBlockPowered(pos);
            if (state.getValue(POWERED) != powered) {
                world.setBlockState(pos, state.withProperty(POWERED, powered).withProperty(OPEN, powered), 2);
                if (state.getValue(OPEN) != powered) {
                    playSound(world, null, pos, powered);
                }
            }
        }

        private void playSound(World world, @Nullable EntityPlayer player, BlockPos pos, boolean open) {
            world.playSound(player, pos, open ? this.kind.gateOpen : this.kind.gateClose, SoundCategory.BLOCKS,
                    1.0F, world.rand.nextFloat() * 0.1F + 0.9F);
        }
    }

    public static class Door extends BlockDoor {
        private final WoodKind kind;
        private Item item;

        public Door(WoodKind kind) {
            super(Material.WOOD);
            this.kind = kind;
            setHardness(3.0F);
            setSoundType(kind.sound);
            disableStats();
        }

        public void setItem(Item item) {
            this.item = item;
        }

        @Override
        @SuppressWarnings("deprecation")
        public MapColor getMapColor(IBlockState state, IBlockAccess world, BlockPos pos) {
            return this.kind.planksColor;
        }

        @Override
        public Item getItemDropped(IBlockState state, Random rand, int fortune) {
            return state.getValue(HALF) == EnumDoorHalf.UPPER ? net.minecraft.init.Items.AIR : this.item;
        }

        @Override
        public ItemStack getItem(World world, BlockPos pos, IBlockState state) {
            return new ItemStack(this.item);
        }

        @Override
        public boolean onBlockActivated(World world, BlockPos pos, IBlockState state, EntityPlayer player, EnumHand hand,
                                        EnumFacing facing, float hitX, float hitY, float hitZ) {
            BlockPos lower = state.getValue(HALF) == EnumDoorHalf.LOWER ? pos : pos.down();
            IBlockState door = pos.equals(lower) ? state : world.getBlockState(lower);
            if (door.getBlock() != this) {
                return false;
            }
            door = door.cycleProperty(OPEN);
            world.setBlockState(lower, door, 10);
            world.markBlockRangeForRenderUpdate(lower, pos);
            playSound(world, player, pos, door.getValue(OPEN));
            return true;
        }

        @Override
        public void toggleDoor(World world, BlockPos pos, boolean open) {
            IBlockState state = world.getBlockState(pos);
            if (state.getBlock() != this) {
                return;
            }
            BlockPos lower = state.getValue(HALF) == EnumDoorHalf.LOWER ? pos : pos.down();
            IBlockState door = pos == lower ? state : world.getBlockState(lower);
            if (door.getBlock() == this && door.getValue(OPEN) != open) {
                world.setBlockState(lower, door.withProperty(OPEN, open), 10);
                world.markBlockRangeForRenderUpdate(lower, pos);
                playSound(world, null, pos, open);
            }
        }

        @Override
        public void neighborChanged(IBlockState state, World world, BlockPos pos, Block block, BlockPos from) {
            if (state.getValue(HALF) == EnumDoorHalf.UPPER) {
                // Vanilla's upper half only passes the update down, or breaks without its lower half.
                super.neighborChanged(state, world, pos, block, from);
                return;
            }
            BlockPos up = pos.up();
            IBlockState upper = world.getBlockState(up);
            if (upper.getBlock() != this || !world.getBlockState(pos.down()).isSideSolid(world, pos.down(), EnumFacing.UP)) {
                // Vanilla's own handling: breaking, dropping. No sound involved.
                super.neighborChanged(state, world, pos, block, from);
                return;
            }
            boolean powered = world.isBlockPowered(pos) || world.isBlockPowered(up);
            if (block != this && (powered || block.getDefaultState().canProvidePower())
                    && powered != upper.getValue(POWERED)) {
                world.setBlockState(up, upper.withProperty(POWERED, powered), 2);
                if (powered != state.getValue(OPEN)) {
                    world.setBlockState(pos, state.withProperty(OPEN, powered), 2);
                    world.markBlockRangeForRenderUpdate(pos, pos);
                    playSound(world, null, pos, powered);
                }
            }
        }

        private void playSound(World world, @Nullable EntityPlayer player, BlockPos pos, boolean open) {
            world.playSound(player, pos, open ? this.kind.doorOpen : this.kind.doorClose, SoundCategory.BLOCKS,
                    1.0F, world.rand.nextFloat() * 0.1F + 0.9F);
        }
    }

    public static class TrapDoor extends BlockTrapDoor {
        private final WoodKind kind;

        public TrapDoor(WoodKind kind) {
            super(Material.WOOD);
            this.kind = kind;
            setHardness(3.0F);
            setSoundType(kind.sound);
            disableStats();
        }

        @Override
        @SuppressWarnings("deprecation")
        public MapColor getMapColor(IBlockState state, IBlockAccess world, BlockPos pos) {
            return this.kind.planksColor;
        }

        @Override
        protected void playSound(@Nullable EntityPlayer player, World world, BlockPos pos, boolean open) {
            world.playSound(player, pos, open ? this.kind.trapdoorOpen : this.kind.trapdoorClose, SoundCategory.BLOCKS,
                    1.0F, world.rand.nextFloat() * 0.1F + 0.9F);
        }
    }

    public static class WetTrapDoor extends TrapDoor implements Waterloggable {
        public WetTrapDoor(WoodKind kind) {
            super(kind);
        }
    }

    public static class PressurePlate extends BlockPressurePlate {
        private final WoodKind kind;

        public PressurePlate(WoodKind kind) {
            super(Material.WOOD, Sensitivity.EVERYTHING);
            this.kind = kind;
            setHardness(0.5F);
            setSoundType(kind.sound);
        }

        @Override
        @SuppressWarnings("deprecation")
        public MapColor getMapColor(IBlockState state, IBlockAccess world, BlockPos pos) {
            return this.kind.planksColor;
        }

        @Override
        protected void playClickOnSound(World world, BlockPos pos) {
            if (this.kind.vanilla) {
                super.playClickOnSound(world, pos);
                return;
            }
            world.playSound(null, pos, this.kind.plateOn, SoundCategory.BLOCKS, 1.0F, 1.0F);
        }

        @Override
        protected void playClickOffSound(World world, BlockPos pos) {
            if (this.kind.vanilla) {
                super.playClickOffSound(world, pos);
                return;
            }
            world.playSound(null, pos, this.kind.plateOff, SoundCategory.BLOCKS, 1.0F, 1.0F);
        }
    }

    public static class Button extends BlockButtonWood {
        private final WoodKind kind;

        public Button(WoodKind kind) {
            this.kind = kind;
            setHardness(0.5F);
            setSoundType(kind.sound);
        }

        @Override
        protected void playClickSound(@Nullable EntityPlayer player, World world, BlockPos pos) {
            if (this.kind.vanilla) {
                super.playClickSound(player, world, pos);
                return;
            }
            world.playSound(player, pos, this.kind.buttonOn, SoundCategory.BLOCKS, 1.0F, 1.0F);
        }

        @Override
        protected void playReleaseSound(World world, BlockPos pos) {
            if (this.kind.vanilla) {
                super.playReleaseSound(world, pos);
                return;
            }
            world.playSound(null, pos, this.kind.buttonOff, SoundCategory.BLOCKS, 1.0F, 1.0F);
        }
    }
}
