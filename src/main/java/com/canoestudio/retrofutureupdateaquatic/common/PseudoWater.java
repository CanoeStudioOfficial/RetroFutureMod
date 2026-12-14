package com.canoestudio.retrofutureupdateaquatic.common;

import com.canoestudio.retrofuturecore.waterlog.Waterlogging;

import net.minecraft.block.Block;
import net.minecraft.block.BlockLiquid;
import net.minecraft.block.material.Material;
import net.minecraft.block.properties.IProperty;
import net.minecraft.block.properties.PropertyBool;
import net.minecraft.block.properties.PropertyInteger;
import net.minecraft.block.state.BlockStateContainer;
import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.Blocks;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.Explosion;
import net.minecraft.world.IBlockAccess;
import net.minecraft.world.World;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

public final class PseudoWater {

    public static final PropertyInteger LEVEL = BlockLiquid.LEVEL;

    public static final PropertyBool WATERLOGGED = PropertyBool.create("waterlogged");

    public static final PropertyBool SURFACE = PropertyBool.create("surface");

    public static final int WATER_OPACITY = 3;

    private static final ThreadLocal<Boolean> FORCED = new ThreadLocal<Boolean>();

    private PseudoWater() {
    }

    public static boolean active() {
        Boolean forced = FORCED.get();
        return forced != null ? forced : !Waterlogging.isAvailable();
    }

    public static void forceForTest(Boolean on) {
        if (on == null) {
            FORCED.remove();
        } else {
            FORCED.set(on);
        }
    }

    public static boolean isPseudoWater(Block block) {
        return block.getBlockState().getProperties().contains(LEVEL);
    }

    public static BlockStateContainer container(Block block, boolean canBeDry, IProperty<?>... own) {
        if (!active()) {
            return new BlockStateContainer(block, own);
        }
        List<IProperty<?>> all = new ArrayList<IProperty<?>>(Arrays.asList(own));
        all.add(LEVEL);
        all.add(SURFACE);
        if (canBeDry) {
            all.add(WATERLOGGED);
        }
        return new BlockStateContainer(block, all.toArray(new IProperty[0]));
    }

    public static IBlockState base(IBlockState state) {
        if (!state.getPropertyKeys().contains(LEVEL)) {
            return state;
        }
        state = state.withProperty(LEVEL, 0).withProperty(SURFACE, false);
        return state.getPropertyKeys().contains(WATERLOGGED) ? state.withProperty(WATERLOGGED, true) : state;
    }

    public static boolean isWater(IBlockState state) {
        return !state.getPropertyKeys().contains(WATERLOGGED) || state.getValue(WATERLOGGED);
    }

    public static IBlockState withWater(IBlockState state, boolean water) {
        return state.getPropertyKeys().contains(WATERLOGGED) ? state.withProperty(WATERLOGGED, water) : state;
    }

    public static int waterloggedBit(IBlockState state, int bit) {
        return state.getPropertyKeys().contains(WATERLOGGED) && state.getValue(WATERLOGGED) ? bit : 0;
    }

    public static IBlockState fromBit(IBlockState state, int meta, int bit) {
        return withWater(state, (meta & bit) != 0);
    }

    public static Material material(IBlockState state, Material dry) {
        return isWater(state) ? Material.WATER : dry;
    }

    public static int lightOpacity(IBlockState state) {
        return isWater(state) ? WATER_OPACITY : 0;
    }

    public static IBlockState actualState(IBlockState state, IBlockAccess world, BlockPos pos) {
        boolean surface = isWater(state) && world.getBlockState(pos.up()).getMaterial() != Material.WATER;
        return state.withProperty(LEVEL, 0).withProperty(SURFACE, surface);
    }

    public static IBlockState leftBehind(IBlockState state) {
        return isWater(state) ? Blocks.WATER.getDefaultState() : Blocks.AIR.getDefaultState();
    }

    public static boolean removedByPlayer(Block block, IBlockState state, World world, BlockPos pos, EntityPlayer player) {
        block.onBlockHarvested(world, pos, state, player);
        return world.setBlockState(pos, leftBehind(state), world.isRemote ? 11 : 3);
    }

    public static void exploded(Block block, World world, BlockPos pos, Explosion explosion) {
        world.setBlockState(pos, leftBehind(world.getBlockState(pos)), 3);
        block.onExplosionDestroy(world, pos, explosion);
    }

    public static void breakNaturally(World world, BlockPos pos, IBlockState state) {
        state.getBlock().dropBlockAsItem(world, pos, state, 0);
        world.setBlockState(pos, leftBehind(state), 3);
    }
}
