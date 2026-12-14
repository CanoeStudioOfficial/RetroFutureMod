package com.canoestudio.retrofutureupdateaquatic.kelp;

import com.canoestudio.retrofutureupdateaquatic.common.BlockUnderwater;
import com.canoestudio.retrofutureupdateaquatic.common.SharedSounds;

import net.minecraft.block.Block;
import net.minecraft.block.IGrowable;
import net.minecraft.block.material.MapColor;
import net.minecraft.block.state.BlockStateContainer;
import net.minecraft.block.properties.PropertyInteger;
import net.minecraft.block.state.BlockFaceShape;
import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.Blocks;
import net.minecraft.init.SoundEvents;
import net.minecraft.item.Item;
import net.minecraft.item.ItemShears;
import net.minecraft.item.ItemStack;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.EnumHand;
import net.minecraft.util.SoundCategory;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.IBlockAccess;
import net.minecraft.world.World;
import net.minecraftforge.common.ForgeHooks;

import java.util.Random;

public class BlockKelp extends BlockUnderwater implements IGrowable {

    public static final PropertyInteger AGE = PropertyInteger.create("age", 0, 15);

    static final double GROW_CHANCE = 0.14;

    static final double AGE_STEP_CHANCE = 15.0 / 25.0;

    private static final AxisAlignedBB TOP_BOX = new AxisAlignedBB(0, 0, 0, 1, 9 / 16.0, 1);

    public final boolean top;

    BlockKelp other;

    public BlockKelp(boolean top) {
        super(OCEAN_PLANT, MapColor.WATER);
        this.top = top;
        this.setDefaultState(this.baseState().withProperty(AGE, 0));
        this.setHardness(0.0F);
        this.setSoundType(SharedSounds.WET_GRASS);
        this.setTickRandomly(top);
    }

    @Override
    public Need waterNeed(IBlockState state) {
        return Need.REQUIRED;
    }

    @Override
    protected BlockStateContainer createBlockState() {
        // The plant ignores its age; one property list keeps the two blocks' states alike.
        return this.container(AGE);
    }

    BlockKelp topBlock() {
        return this.top ? this : this.other;
    }

    BlockKelp plantBlock() {
        return this.top ? this.other : this;
    }

    // ------------------------------------------------------------------------------------------
    // Metadata: the top's age; the plant has none
    // ------------------------------------------------------------------------------------------

    @Override
    @SuppressWarnings("deprecation")
    public IBlockState getStateFromMeta(int meta) {
        return this.getDefaultState().withProperty(AGE, this.top ? meta & 15 : 0);
    }

    @Override
    public int getMetaFromState(IBlockState state) {
        return this.top ? state.getValue(AGE) : 0;
    }

    public IBlockState randomTop(Random random) {
        return this.topBlock().getDefaultState().withProperty(AGE, random.nextInt(15));
    }

    // ------------------------------------------------------------------------------------------
    // Where it can be
    // ------------------------------------------------------------------------------------------

    public boolean hasSupport(IBlockAccess world, BlockPos pos) {
        BlockPos below = pos.down();
        IBlockState state = world.getBlockState(below);
        Block block = state.getBlock();
        if (block == Blocks.MAGMA) {
            return false;
        }
        return block == this.topBlock() || block == this.plantBlock()
                || state.getBlockFaceShape(world, below, EnumFacing.UP) == BlockFaceShape.SOLID;
    }

    @Override
    public boolean canPlaceBlockAt(World world, BlockPos pos) {
        return fullWater(world, pos) && world.getBlockState(pos).getBlock() != this.plantBlock()
                && world.getBlockState(pos).getBlock() != this.topBlock() && this.hasSupport(world, pos);
    }

    @Override
    public IBlockState getStateForPlacement(World world, BlockPos pos, EnumFacing facing, float hitX, float hitY, float hitZ,
                                            int meta, EntityLivingBase placer) {
        return this.randomTop(world.rand);
    }

    @Override
    public void onBlockAdded(World world, BlockPos pos, IBlockState state) {
        super.onBlockAdded(world, pos, state);
        this.settle(world, pos);
        // The piece below, if kelp, stops being a top.
        BlockPos below = pos.down();
        IBlockState under = world.getBlockState(below);
        if (under.getBlock() == this.topBlock()) {
            world.setBlockState(below, this.plantBlock().getDefaultState(), 2);
        }
    }

    @Override
    @SuppressWarnings("deprecation")
    public void neighborChanged(IBlockState state, World world, BlockPos pos, Block neighbor, BlockPos from) {
        if (!this.hasSupport(world, pos)) {
            world.scheduleUpdate(pos, this, 1);
            return;
        }
        if (from.equals(pos.up())) {
            this.settle(world, pos);
        }
    }

    private void settle(World world, BlockPos pos) {
        IBlockState state = world.getBlockState(pos);
        Block above = world.getBlockState(pos.up()).getBlock();
        boolean kelpAbove = above == this.topBlock() || above == this.plantBlock();
        if (this.top && kelpAbove) {
            world.setBlockState(pos, this.plantBlock().getDefaultState(), 2);
        } else if (!this.top && !kelpAbove && state.getBlock() == this) {
            world.setBlockState(pos, this.randomTop(world.rand), 2);
        }
    }

    @Override
    public void updateTick(World world, BlockPos pos, IBlockState state, Random random) {
        if (!this.hasSupport(world, pos)) {
            breakLeavingWater(world, pos);
        }
    }

    // ------------------------------------------------------------------------------------------
    // Growing
    // ------------------------------------------------------------------------------------------

    @Override
    public void randomTick(World world, BlockPos pos, IBlockState state, Random random) {
        if (!this.top || !this.hasSupport(world, pos)) {
            return;
        }
        BlockPos up = pos.up();
        if (state.getValue(AGE) < 15 && isVanillaWaterSource(world, up)
                && ForgeHooks.onCropsGrowPre(world, up, state, random.nextDouble() < GROW_CHANCE)) {
            this.growFrom(world, pos, state, random);
            ForgeHooks.onCropsGrowPost(world, pos, state, world.getBlockState(pos));
        }
    }

    private void growFrom(World world, BlockPos pos, IBlockState state, Random random) {
        int age = state.getValue(AGE);
        int next = random.nextDouble() < AGE_STEP_CHANCE ? Math.min(15, age + 1) : age;
        world.setBlockState(pos.up(), this.topBlock().getDefaultState().withProperty(AGE, next), 3);
    }

    static boolean isVanillaWaterSource(IBlockAccess world, BlockPos pos) {
        return plainWaterSource(world, pos);
    }

    BlockPos findTop(World world, BlockPos pos) {
        BlockPos p = pos;
        while (world.getBlockState(p.up()).getBlock() == this.plantBlock() || world.getBlockState(p.up()).getBlock() == this.topBlock()) {
            p = p.up();
        }
        return p;
    }

    @Override
    public boolean canGrow(World world, BlockPos pos, IBlockState state, boolean isClient) {
        return isVanillaWaterSource(world, this.findTop(world, pos).up());
    }

    @Override
    public boolean canUseBonemeal(World world, Random rand, BlockPos pos, IBlockState state) {
        return true;
    }

    @Override
    public void grow(World world, Random rand, BlockPos pos, IBlockState state) {
        BlockPos top = this.findTop(world, pos);
        IBlockState topState = world.getBlockState(top);
        if (topState.getBlock() == this.topBlock() && isVanillaWaterSource(world, top.up())) {
            this.growFrom(world, top, topState, rand);
        }
    }

    @Override
    public boolean onBlockActivated(World world, BlockPos pos, IBlockState state, EntityPlayer player, EnumHand hand,
                                    EnumFacing facing, float hitX, float hitY, float hitZ) {
        ItemStack held = player.getHeldItem(hand);
        if (!this.top || !(held.getItem() instanceof ItemShears) || state.getValue(AGE) == 15) {
            return false;
        }
        world.playSound(player, pos, SoundEvents.ENTITY_SHEEP_SHEAR, SoundCategory.BLOCKS, 1.0F, 1.0F);
        if (!world.isRemote) {
            world.setBlockState(pos, state.withProperty(AGE, 15), 2);
            held.damageItem(1, player);
        }
        return true;
    }

    // ------------------------------------------------------------------------------------------
    // Drops and shape
    // ------------------------------------------------------------------------------------------

    @Override
    public Item getItemDropped(IBlockState state, Random rand, int fortune) {
        return Item.getItemFromBlock(this.topBlock());
    }

    @Override
    public ItemStack getItem(World world, BlockPos pos, IBlockState state) {
        return new ItemStack(this.topBlock());
    }

    @Override
    @SuppressWarnings("deprecation")
    public AxisAlignedBB getBoundingBox(IBlockState state, IBlockAccess source, BlockPos pos) {
        return this.top ? TOP_BOX : FULL_BLOCK_AABB;
    }
}
