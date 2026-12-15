package com.canoestudio.retrofuturelushcave.changes;

import net.minecraft.block.Block;
import net.minecraft.block.BlockDynamicLiquid;
import net.minecraft.block.BlockLiquid;
import net.minecraft.block.material.Material;
import net.minecraft.block.state.IBlockState;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;

import java.util.ArrayDeque;

public final class LavaChain {

    public static final int DEPTH = 32;

    public static int limit = DEPTH;

    private static final ThreadLocal<LavaChain> CHAIN = ThreadLocal.withInitial(LavaChain::new);

    private final ArrayDeque<BlockPos> waiting = new ArrayDeque<BlockPos>();
    private int depth;
    private boolean body;

    private LavaChain() {
    }

    public static int step(BlockLiquid liquid, World world, BlockPos pos, IBlockState state) {
        if (world.isRemote || state.getMaterial() != Material.LAVA) {
            return -1;
        }
        LavaChain c = CHAIN.get();
        if (c.body) {
            c.body = false;
            return -1;
        }
        if (c.depth >= limit) {
            c.waiting.add(pos.toImmutable());
            return 1;
        }
        c.depth++;
        try {
            c.body = true;
            boolean mixed = liquid.checkForMixing(world, pos, state);
            c.body = false;
            if (c.depth == 1) {
                c.workOff(world);
            }
            return mixed ? 1 : 0;
        } finally {
            c.body = false;
            if (--c.depth == 0) {
                c.waiting.clear();
            }
        }
    }

    private void workOff(World world) {
        for (BlockPos pos = this.waiting.poll(); pos != null; pos = this.waiting.poll()) {
            IBlockState state = world.getBlockState(pos);
            Block block = state.getBlock();
            if (!(block instanceof BlockLiquid) || state.getMaterial() != Material.LAVA) {
                continue;
            }
            world.neighborChanged(pos, block, pos);
            // Flowing lava asks from onBlockAdded too, which schedules its tick when nothing mixes.
            if (block instanceof BlockDynamicLiquid && world.getBlockState(pos).getBlock() == block) {
                world.scheduleUpdate(pos, block, block.tickRate(world));
            }
        }
    }
}
