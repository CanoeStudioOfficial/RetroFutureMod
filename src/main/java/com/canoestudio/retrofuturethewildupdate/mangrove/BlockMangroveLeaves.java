package com.canoestudio.retrofuturethewildupdate.mangrove;

import com.canoestudio.retrofuturecore.waterlog.Waterloggable;

import net.minecraft.block.BlockLeaves;
import net.minecraft.block.BlockPlanks;
import net.minecraft.block.IGrowable;
import net.minecraft.block.material.MapColor;
import net.minecraft.block.state.BlockStateContainer;
import net.minecraft.block.state.IBlockState;
import net.minecraft.init.Items;
import net.minecraft.item.ItemStack;
import net.minecraft.util.NonNullList;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.IBlockAccess;
import net.minecraft.world.World;

import java.util.Collections;
import java.util.List;
import java.util.Random;

public class BlockMangroveLeaves extends BlockLeaves implements IGrowable, Waterloggable {

    private static final float[] STICK_CHANCE = {0.02F, 0.022222223F, 0.025F, 0.033333335F, 0.1F};

    public BlockMangroveLeaves() {
        this.setDefaultState(this.blockState.getBaseState().withProperty(CHECK_DECAY, true).withProperty(DECAYABLE, true));
    }

    @Override
    protected BlockStateContainer createBlockState() {
        return new BlockStateContainer(this, CHECK_DECAY, DECAYABLE);
    }

    @Override
    @SuppressWarnings("deprecation")
    public IBlockState getStateFromMeta(int meta) {
        return this.getDefaultState().withProperty(DECAYABLE, (meta & 4) == 0).withProperty(CHECK_DECAY, (meta & 8) > 0);
    }

    @Override
    public int getMetaFromState(IBlockState state) {
        int meta = 0;
        if (!state.getValue(DECAYABLE)) {
            meta |= 4;
        }
        if (state.getValue(CHECK_DECAY)) {
            meta |= 8;
        }
        return meta;
    }

    @Override
    public IBlockState getStateForPlacement(World world, BlockPos pos, net.minecraft.util.EnumFacing facing, float hitX,
                                            float hitY, float hitZ, int meta, net.minecraft.entity.EntityLivingBase placer) {
        return this.getDefaultState().withProperty(DECAYABLE, false).withProperty(CHECK_DECAY, false);
    }

    @Override
    public BlockPlanks.EnumType getWoodType(int meta) {
        // Only vanilla's own leaves use this, for their sapling and item variant; ours have neither.
        return BlockPlanks.EnumType.OAK;
    }

    @Override
    @SuppressWarnings("deprecation")
    public MapColor getMapColor(IBlockState state, IBlockAccess world, BlockPos pos) {
        return MapColor.FOLIAGE;
    }

    @Override
    public int damageDropped(IBlockState state) {
        return 0;
    }

    @Override
    public void getDrops(NonNullList<ItemStack> drops, IBlockAccess world, BlockPos pos, IBlockState state, int fortune) {
        Random random = world instanceof World ? ((World) world).rand : RANDOM;
        if (random.nextFloat() < STICK_CHANCE[Math.max(0, Math.min(fortune, 4))]) {
            drops.add(new ItemStack(Items.STICK, 1 + random.nextInt(2)));
        }
    }

    @Override
    public List<ItemStack> onSheared(ItemStack item, IBlockAccess world, BlockPos pos, int fortune) {
        return Collections.singletonList(new ItemStack(this));
    }

    static final int RANGE = 6;

    @Override
    public void updateTick(World world, BlockPos pos, IBlockState state, Random random) {
        if (world.isRemote || !state.getValue(CHECK_DECAY) || !state.getValue(DECAYABLE)) {
            return;
        }
        if (logWithin(world, pos, RANGE)) {
            world.setBlockState(pos, state.withProperty(CHECK_DECAY, false), 4);
        } else {
            this.dropBlockAsItem(world, pos, state, 0);
            world.setBlockToAir(pos);
        }
    }

    @Override
    @SuppressWarnings("deprecation")
    public void neighborChanged(IBlockState state, World world, BlockPos pos, net.minecraft.block.Block block, BlockPos from) {
        if (!world.isRemote && state.getValue(DECAYABLE) && !state.getValue(CHECK_DECAY)) {
            world.setBlockState(pos, state.withProperty(CHECK_DECAY, true), 4);
        }
    }

    static boolean logWithin(World world, BlockPos pos, int range) {
        java.util.Set<BlockPos> seen = new java.util.HashSet<BlockPos>();
        java.util.ArrayDeque<BlockPos> frontier = new java.util.ArrayDeque<BlockPos>();
        frontier.add(pos);
        seen.add(pos);
        for (int step = 1; step <= range && !frontier.isEmpty(); step++) {
            java.util.ArrayDeque<BlockPos> next = new java.util.ArrayDeque<BlockPos>();
            for (BlockPos p : frontier) {
                for (net.minecraft.util.EnumFacing f : net.minecraft.util.EnumFacing.values()) {
                    BlockPos q = p.offset(f);
                    if (!seen.add(q) || !world.isBlockLoaded(q)) {
                        continue;
                    }
                    IBlockState s = world.getBlockState(q);
                    if (s.getBlock().canSustainLeaves(s, world, q)) {
                        return true;
                    }
                    if (s.getBlock().isLeaves(s, world, q)) {
                        next.add(q);
                    }
                }
            }
            frontier = next;
        }
        return false;
    }

    public void setFancy(boolean fancy) {
        this.setGraphicsLevel(fancy);
    }

    // --- bone meal ----------------------------------------------------------------------------

    @Override
    public boolean canGrow(World world, BlockPos pos, IBlockState state, boolean isClient) {
        return world.isAirBlock(pos.down()) && MangroveContent.propagule() != null;
    }

    @Override
    public boolean canUseBonemeal(World world, Random random, BlockPos pos, IBlockState state) {
        return true;
    }

    @Override
    public void grow(World world, Random random, BlockPos pos, IBlockState state) {
        BlockPropagule propagule = MangroveContent.propagule();
        if (propagule != null) {
            world.setBlockState(pos.down(), propagule.hanging(0), 2);
        }
    }

    @Override
    public Boolean waterFlowsThrough(IBlockState state, net.minecraft.world.IBlockAccess world, BlockPos pos,
                                     net.minecraft.util.EnumFacing side) {
        return false;
    }
}
