package com.canoestudio.retrofuturevillageandpillage.block;

import net.minecraft.block.SoundType;
import net.minecraft.block.material.Material;
import net.minecraft.block.properties.PropertyInteger;
import net.minecraft.block.state.BlockStateContainer;
import net.minecraft.entity.item.EntityItem;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.Items;
import net.minecraft.item.ItemStack;
import net.minecraft.util.EnumHand;
import net.minecraft.util.SoundCategory;
import net.minecraft.block.state.BlockFaceShape;
import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.Entity;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.IBlockAccess;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.world.World;

import javax.annotation.Nullable;
import java.util.List;

public class BlockComposter extends BlockWorkstation {

    private static final double THICKNESS = 2.0D / 16.0D;

    private static final AxisAlignedBB NORTH_WALL = new AxisAlignedBB(0.0D, 0.0D, 0.0D, 1.0D, 1.0D, THICKNESS);
    private static final AxisAlignedBB SOUTH_WALL = new AxisAlignedBB(0.0D, 0.0D, 1.0D - THICKNESS, 1.0D, 1.0D, 1.0D);
    private static final AxisAlignedBB WEST_WALL = new AxisAlignedBB(0.0D, 0.0D, 0.0D, THICKNESS, 1.0D, 1.0D);
    private static final AxisAlignedBB EAST_WALL = new AxisAlignedBB(1.0D - THICKNESS, 0.0D, 0.0D, 1.0D, 1.0D, 1.0D);

    public static final PropertyInteger LEVEL = PropertyInteger.create("level", 0, 8);

    public static final int READY = 8;

    public static final int FULL = 7;

    private static final int FINISH_TICKS = 20;

    private static final int EVENT_FILL = 1;

    public BlockComposter(Material material, SoundType sound, float hardness) {
        super(material, sound, hardness, true);
        setLightOpacity(0);
        setDefaultState(this.blockState.getBaseState().withProperty(LEVEL, 0));
    }

    @Override
    protected BlockStateContainer createBlockState() {
        return new BlockStateContainer(this, LEVEL);
    }

    @Override
    public IBlockState getStateFromMeta(int meta) {
        return getDefaultState().withProperty(LEVEL, Math.min(meta, READY));
    }

    @Override
    public int getMetaFromState(IBlockState state) {
        return state.getValue(LEVEL);
    }

    @Override
    public boolean onBlockActivated(World world, BlockPos pos, IBlockState state, EntityPlayer player,
                                    EnumHand hand, EnumFacing facing, float hitX, float hitY, float hitZ) {
        int level = state.getValue(LEVEL);
        ItemStack held = player.getHeldItem(hand);

        if (level < READY && Compostables.chanceFor(held) > 0.0F) {
            if (level < FULL && !world.isRemote) {
                boolean grew = insert(world, pos, state, held);
                fillEffects(world, pos, grew);
                if (!player.capabilities.isCreativeMode) {
                    held.shrink(1);
                }
            }
            return true;
        }
        if (level == READY) {
            harvest(world, pos, state);
            return true;
        }
        return false;
    }

    private void harvest(World world, BlockPos pos, IBlockState state) {
        if (!world.isRemote) {
            EntityItem item = new EntityItem(world,
                    pos.getX() + world.rand.nextFloat() * 0.7F + 0.15F,
                    pos.getY() + world.rand.nextFloat() * 0.7F + 0.060000002F + 0.6D,
                    pos.getZ() + world.rand.nextFloat() * 0.7F + 0.15F, new ItemStack(Items.DYE, 1, 15));
            item.setDefaultPickupDelay();
            world.spawnEntity(item);
            world.setBlockState(pos, state.withProperty(LEVEL, 0), 3);
        }

        world.playSound(null, pos, ModSounds.composterEmpty, SoundCategory.BLOCKS, 1.0F, 1.0F);
    }

    private static boolean insert(World world, BlockPos pos, IBlockState state, ItemStack stack) {
        int level = state.getValue(LEVEL);
        float chance = Compostables.chanceFor(stack);
        if ((level != 0 || chance <= 0.0F) && !(world.rand.nextDouble() < chance)) {
            return false;
        }
        int next = level + 1;
        world.setBlockState(pos, state.withProperty(LEVEL, next), 3);
        if (next == FULL) {
            world.scheduleUpdate(pos, state.getBlock(), FINISH_TICKS);
        }
        return true;
    }

    @Override
    public void updateTick(World world, BlockPos pos, IBlockState state, java.util.Random rand) {
        if (state.getValue(LEVEL) == FULL) {
            world.setBlockState(pos, state.withProperty(LEVEL, READY), 3);
            world.playSound(null, pos, ModSounds.composterReady, SoundCategory.BLOCKS, 1.0F, 1.0F);
        }
    }

    @Override
    public void onBlockAdded(World world, BlockPos pos, IBlockState state) {
        super.onBlockAdded(world, pos, state);
        if (state.getValue(LEVEL) == FULL) {
            world.scheduleUpdate(pos, this, FINISH_TICKS);
        }
    }

    public static void fillEffects(World world, BlockPos pos, boolean success) {
        world.playSound(null, pos, success ? ModSounds.composterFillSuccess : ModSounds.composterFill,
                SoundCategory.BLOCKS, 1.0F, 1.0F);
        IBlockState state = world.getBlockState(pos);
        if (state.getBlock() instanceof BlockComposter) {
            world.addBlockEvent(pos, state.getBlock(), EVENT_FILL, success ? 1 : 0);
        }
    }

    @Override
    public boolean eventReceived(IBlockState state, World world, BlockPos pos, int id, int param) {
        if (id != EVENT_FILL) {
            return super.eventReceived(state, world, pos, id, param);
        }
        if (world.isRemote) {
            com.canoestudio.retrofuturevillageandpillage.client.ComposterParticles.fill(world, pos, floorHeight(state));
        }
        return true;
    }

    public static void empty(World world, BlockPos pos) {
        IBlockState state = world.getBlockState(pos);
        if (state.getBlock() instanceof BlockComposter && state.getValue(LEVEL) == READY) {
            world.setBlockState(pos, state.withProperty(LEVEL, 0), 3);
        }
    }

    public static void compostFromHopper(World world, BlockPos pos, ItemStack stack) {
        compostOne(world, pos, stack, true);
    }

    public static boolean compostOne(World world, BlockPos pos, ItemStack stack, boolean effects) {
        IBlockState state = world.getBlockState(pos);
        if (!(state.getBlock() instanceof BlockComposter) || state.getValue(LEVEL) >= FULL
                || Compostables.chanceFor(stack) <= 0.0F) {
            return false;
        }
        boolean grew = insert(world, pos, state, stack);
        if (effects) {
            fillEffects(world, pos, grew);
        }
        return grew;
    }

    public static boolean isFull(World world, BlockPos pos) {
        IBlockState state = world.getBlockState(pos);
        return state.getBlock() instanceof BlockComposter && state.getValue(LEVEL) >= FULL;
    }

    public static boolean isReady(World world, BlockPos pos) {
        IBlockState state = world.getBlockState(pos);
        return state.getBlock() instanceof BlockComposter && state.getValue(LEVEL) == READY;
    }

    public static void takeBoneMeal(World world, BlockPos pos) {
        IBlockState state = world.getBlockState(pos);
        if (state.getBlock() instanceof BlockComposter && state.getValue(LEVEL) == READY) {
            ((BlockComposter) state.getBlock()).harvest(world, pos, state);
        }
    }

    // A tile entity purely so hoppers have an IInventory to talk to - see TileEntityComposter.
    @Override
    public boolean hasTileEntity(IBlockState state) {
        return true;
    }

    @Override
    public TileEntity createTileEntity(World world, IBlockState state) {
        return new TileEntityComposter();
    }

    @Override
    public boolean hasComparatorInputOverride(IBlockState state) {
        return true;
    }

    @Override
    public int getComparatorInputOverride(IBlockState state, World world, BlockPos pos) {
        return state.getValue(LEVEL);
    }

    @Override
    public void addCollisionBoxToList(IBlockState state, World world, BlockPos pos, AxisAlignedBB entityBox,
                                      List<AxisAlignedBB> collidingBoxes, @Nullable Entity entity,
                                      boolean isActualState) {
        double floor = floorHeight(state);

        if (entity instanceof net.minecraft.entity.passive.EntityVillager || floor >= 1.0D) {
            addCollisionBoxToList(pos, entityBox, collidingBoxes, FULL_BLOCK_AABB);
            return;
        }

        addCollisionBoxToList(pos, entityBox, collidingBoxes,
                new AxisAlignedBB(0.0D, 0.0D, 0.0D, 1.0D, floor, 1.0D));
        addCollisionBoxToList(pos, entityBox, collidingBoxes, NORTH_WALL);
        addCollisionBoxToList(pos, entityBox, collidingBoxes, SOUTH_WALL);
        addCollisionBoxToList(pos, entityBox, collidingBoxes, WEST_WALL);
        addCollisionBoxToList(pos, entityBox, collidingBoxes, EAST_WALL);
    }

    private static double floorHeight(IBlockState state) {
        int level = state.getValue(LEVEL);
        return Math.min(16, Math.max(2, 1 + level * 2)) / 16.0D;
    }

    @Override
    public AxisAlignedBB getBoundingBox(IBlockState state, IBlockAccess source, BlockPos pos) {
        return FULL_BLOCK_AABB;
    }

    @Override
    public boolean isOpaqueCube(IBlockState state) {
        return false;
    }

    @Override
    public boolean isFullCube(IBlockState state) {
        return false;
    }

    @Override
    public BlockFaceShape getBlockFaceShape(IBlockAccess world, IBlockState state, BlockPos pos, EnumFacing face) {
        return face == EnumFacing.UP ? BlockFaceShape.UNDEFINED : BlockFaceShape.SOLID;
    }
}
