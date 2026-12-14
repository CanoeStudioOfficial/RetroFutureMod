package com.canoestudio.retrofuturecore.waterlog;

import com.canoestudio.retrofuturecore.RetroFutureCore;

import net.minecraft.block.state.BlockFaceShape;
import net.minecraft.block.state.IBlockState;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import net.minecraftforge.event.world.BlockEvent;
import net.minecraftforge.event.world.WorldEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.gameevent.TickEvent;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;

@Mod.EventBusSubscriber(modid = RetroFutureCore.MOD_ID)
public final class SourceForming {

    static final int DELAY = 5;

    private static final Map<World, Map<BlockPos, Long>> PENDING = new WeakHashMap<World, Map<BlockPos, Long>>();

    private SourceForming() {
    }

    @SubscribeEvent
    public static void neighborNotify(BlockEvent.NeighborNotifyEvent event) {
        World world = event.getWorld();
        if (world.isRemote || !Waterlogging.isAvailable()) {
            return;
        }
        BlockPos pos = event.getPos();
        net.minecraft.world.chunk.Chunk chunk = world.getChunk(pos);
        consider(world, chunk, pos);
        for (EnumFacing side : EnumFacing.Plane.HORIZONTAL) {
            consider(world, chunk, pos.offset(side));
        }
        consider(world, chunk, pos.up());
    }

    private static void consider(World world, net.minecraft.world.chunk.Chunk chunk, BlockPos pos) {
        IBlockState state;
        if (pos.getX() >> 4 == chunk.x && pos.getZ() >> 4 == chunk.z) {
            // In the changed block's chunk (loaded): read it there, as isBlockLoaded and getBlockState would.
            if (world.isOutsideBuildHeight(pos)) {
                return;
            }
            state = chunk.getBlockState(pos);
        } else {
            if (!world.isBlockLoaded(pos)) {
                return;
            }
            state = world.getBlockState(pos);
        }
        if (!(state.getBlock() instanceof Waterloggable) || Waterlogging.hasWater(world, pos)) {
            return;
        }
        synchronized (PENDING) {
            Map<BlockPos, Long> pending = PENDING.get(world);
            if (pending == null) {
                pending = new LinkedHashMap<BlockPos, Long>();
                PENDING.put(world, pending);
            }
            if (!pending.containsKey(pos)) {
                pending.put(pos.toImmutable(), world.getTotalWorldTime() + DELAY);
            }
        }
    }

    @SubscribeEvent
    public static void worldTick(TickEvent.WorldTickEvent event) {
        if (event.phase != TickEvent.Phase.END || event.world.isRemote) {
            return;
        }
        World world = event.world;
        List<BlockPos> due = new ArrayList<BlockPos>();
        synchronized (PENDING) {
            Map<BlockPos, Long> pending = PENDING.get(world);
            if (pending == null || pending.isEmpty()) {
                return;
            }
            long now = world.getTotalWorldTime();
            for (Iterator<Map.Entry<BlockPos, Long>> it = pending.entrySet().iterator(); it.hasNext(); ) {
                Map.Entry<BlockPos, Long> e = it.next();
                if (e.getValue() <= now) {
                    due.add(e.getKey());
                    it.remove();
                }
            }
        }
        for (BlockPos pos : due) {
            if (world.isBlockLoaded(pos) && formsSource(world, pos)) {
                Waterlogging.setWater(world, pos, true, 3);
            }
        }
    }

    @SubscribeEvent
    public static void unload(WorldEvent.Unload event) {
        synchronized (PENDING) {
            PENDING.remove(event.getWorld());
        }
    }

    public static boolean formsSource(World world, BlockPos pos) {
        IBlockState state = world.getBlockState(pos);
        if (!(state.getBlock() instanceof Waterloggable) || world.provider.doesWaterVaporize()
                || Waterlogging.hasWater(world, pos) || !Waterlogging.canHoldWater(state, world, pos)) {
            return false;
        }
        int sources = 0;
        for (EnumFacing side : EnumFacing.Plane.HORIZONTAL) {
            BlockPos next = pos.offset(side);
            if (!world.isBlockLoaded(next) || !Waterlogging.hasWaterSource(world, next)) {
                continue;
            }
            IBlockState there = world.getBlockState(next);
            if (state.getBlockFaceShape(world, pos, side) == BlockFaceShape.SOLID
                    || there.getBlockFaceShape(world, next, side.getOpposite()) == BlockFaceShape.SOLID) {
                continue;
            }
            sources++;
        }
        if (sources < 2) {
            return false;
        }
        BlockPos below = pos.down();
        return world.getBlockState(below).getMaterial().isSolid() || Waterlogging.hasWaterSource(world, below);
    }
}
