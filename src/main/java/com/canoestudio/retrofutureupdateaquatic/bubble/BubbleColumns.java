package com.canoestudio.retrofutureupdateaquatic.bubble;

import net.minecraft.block.Block;
import net.minecraft.block.BlockLiquid;
import net.minecraft.block.state.IBlockState;
import net.minecraft.init.Blocks;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;

public final class BubbleColumns {

    public static final int BASE_DELAY = 20;

    private static final Map<World, Map<BlockPos, Long>> PENDING = new WeakHashMap<World, Map<BlockPos, Long>>();

    private BubbleColumns() {
    }

    public static boolean isBase(Block block) {
        return block == Blocks.SOUL_SAND || block == Blocks.MAGMA;
    }

    public static boolean isVanillaSource(IBlockState state) {
        Block block = state.getBlock();
        return (block == Blocks.WATER || block == Blocks.FLOWING_WATER) && state.getValue(BlockLiquid.LEVEL) == 0;
    }

    public static boolean canExistIn(IBlockState state) {
        BlockBubbleColumn column = BubbleContent.column();
        return (column != null && state.getBlock() == column) || isVanillaSource(state);
    }

    public static IBlockState columnFor(IBlockState below) {
        BlockBubbleColumn column = BubbleContent.column();
        Block block = below.getBlock();
        if (column == null) {
            return Blocks.WATER.getDefaultState();
        }
        if (block == column) {
            return column.withDrag(below.getValue(BlockBubbleColumn.DRAG));
        }
        if (block == Blocks.SOUL_SAND) {
            return column.withDrag(false);
        }
        if (block == Blocks.MAGMA) {
            return column.withDrag(true);
        }
        return Blocks.WATER.getDefaultState();
    }

    public static int updateColumn(World world, BlockPos pos, IBlockState below) {
        if (!canExistIn(world.getBlockState(pos))) {
            return 0;
        }
        IBlockState target = columnFor(below);
        List<BlockPos> changed = new ArrayList<BlockPos>();
        if (world.setBlockState(pos, target, 2)) {
            changed.add(pos);
        }
        BlockPos.MutableBlockPos m = new BlockPos.MutableBlockPos(pos);
        for (m.move(net.minecraft.util.EnumFacing.UP); m.getY() < world.getHeight() && canExistIn(world.getBlockState(m));
             m.move(net.minecraft.util.EnumFacing.UP)) {
            if (!world.setBlockState(m, target, 2)) {
                break;
            }
            changed.add(m.toImmutable());
        }
        if (target.getBlock() == Blocks.WATER) {
            for (BlockPos p : changed) {
                world.neighborChanged(p, Blocks.WATER, p);
            }
        }
        return changed.size();
    }

    // ------------------------------------------------------------------------------------------
    // Bases waiting their 20 ticks
    // ------------------------------------------------------------------------------------------

    public static void scheduleBase(World world, BlockPos base) {
        Map<BlockPos, Long> pending = PENDING.get(world);
        if (pending == null) {
            pending = new LinkedHashMap<BlockPos, Long>();
            PENDING.put(world, pending);
        }
        BlockPos key = base.toImmutable();
        if (!pending.containsKey(key)) {
            pending.put(key, world.getTotalWorldTime() + BASE_DELAY);
        }
    }

    @Nullable
    public static Long due(World world, BlockPos base) {
        Map<BlockPos, Long> pending = PENDING.get(world);
        return pending == null ? null : pending.get(base);
    }

    public static int runDue(World world, long now) {
        Map<BlockPos, Long> pending = PENDING.get(world);
        if (pending == null || pending.isEmpty()) {
            return 0;
        }
        List<BlockPos> due = new ArrayList<BlockPos>();
        for (Iterator<Map.Entry<BlockPos, Long>> it = pending.entrySet().iterator(); it.hasNext(); ) {
            Map.Entry<BlockPos, Long> e = it.next();
            if (e.getValue() <= now) {
                due.add(e.getKey());
                it.remove();
            }
        }
        for (BlockPos base : due) {
            if (world.isBlockLoaded(base)) {
                IBlockState state = world.getBlockState(base);
                if (isBase(state.getBlock())) {
                    updateColumn(world, base.up(), state);
                }
            }
        }
        return due.size();
    }
}
