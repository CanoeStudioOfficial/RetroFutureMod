package com.canoestudio.retrofuturevillageandpillage.mechanics;

import com.canoestudio.retrofuturevillageandpillage.ModConfig;

import net.minecraft.block.Block;
import net.minecraft.block.BlockReed;
import net.minecraft.block.state.IBlockState;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.world.BlockEvent;
import net.minecraftforge.event.world.WorldEvent;
import net.minecraftforge.fml.common.eventhandler.EventPriority;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.gameevent.TickEvent;

import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.WeakHashMap;

/**
 * Sugar cane breaks one segment at a time, as since 1.14: a cane that loses what holds it up breaks a tick later
 * ({@code SugarCaneBlock.updateShape} schedules a tick, {@code tick} calls {@code destroyBlock}), so a column comes
 * down from the bottom one segment a tick, each with its break particles. 1.12.2's {@code BlockReed.neighborChanged}
 * drops it at once, and the whole column with it in the same tick.
 *
 * <p>No patch: a neighbor update that would reach a cane that can no longer stay is cancelled and sent again here,
 * in vanilla's order, with that cane given a tick instead. The block passed along is the one now at the changed
 * position (Forge's event does not say which was there before), which only differs for a block that gives power.
 * Unloaded with its chunk before its tick, a cane still breaks on its own next random tick, as in 1.12.2.
 */
public final class SugarCane {

    /** {@code World.notifyNeighborsOfStateChange}'s order. */
    private static final EnumFacing[] ORDER = {EnumFacing.WEST, EnumFacing.EAST, EnumFacing.DOWN, EnumFacing.UP,
            EnumFacing.NORTH, EnumFacing.SOUTH};

    /** Canes waiting for their tick, by world: position to the world time it is due. */
    private static final Map<World, Map<BlockPos, Long>> PENDING = java.util.Collections.synchronizedMap(new WeakHashMap<World, Map<BlockPos, Long>>());

    private SugarCane() {
    }

    static void register() {
        MinecraftForge.EVENT_BUS.register(new SugarCane());
    }

    /** @return true if a cane stands here that can no longer stay */
    public static boolean doomed(World world, BlockPos pos) {
        IBlockState state = world.getBlockState(pos);
        return state.getBlock() instanceof BlockReed && !((BlockReed) state.getBlock()).canBlockStay(world, pos);
    }

    /** @return how many canes are waiting for their tick in this world; for the self-test */
    public static int pending(World world) {
        Map<BlockPos, Long> map = PENDING.get(world);
        return map == null ? 0 : map.size();
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public void onNeighborNotify(BlockEvent.NeighborNotifyEvent event) {
        World world = event.getWorld();
        if (world.isRemote || !ModConfig.mechanics.sugarCaneSegments) {
            return;
        }
        BlockPos pos = event.getPos();
        boolean any = false;
        net.minecraft.world.chunk.Chunk chunk = world.getChunk(pos);
        for (EnumFacing side : event.getNotifiedSides()) {
            BlockPos at = pos.offset(side);
            // Most changes have no cane beside them: read the neighbor from the changed block's chunk when it is in
            // it (no second chunk lookup; the same state World.getBlockState gives after its height check).
            IBlockState near = at.getX() >> 4 == chunk.x && at.getZ() >> 4 == chunk.z && !world.isOutsideBuildHeight(at)
                    ? chunk.getBlockState(at) : world.getBlockState(at);
            if (near.getBlock() instanceof BlockReed && doomed(world, at)) {
                any = true;
                break;
            }
        }
        if (!any) {
            return;
        }
        event.setCanceled(true);
        Block from = event.getState().getBlock();
        for (EnumFacing side : ORDER) {
            if (!event.getNotifiedSides().contains(side)) {
                continue;
            }
            BlockPos at = pos.offset(side);
            if (doomed(world, at)) {
                schedule(world, at);
            } else {
                world.neighborChanged(at, from, pos);
            }
        }
        if (event.getForceRedstoneUpdate()) {
            world.updateObservingBlocksAt(pos, from);
        }
    }

    private static void schedule(World world, BlockPos pos) {
        Map<BlockPos, Long> map = PENDING.get(world);
        if (map == null) {
            map = new LinkedHashMap<BlockPos, Long>();
            PENDING.put(world, map);
        }
        if (!map.containsKey(pos)) {
            map.put(pos.toImmutable(), world.getTotalWorldTime() + 1L);
        }
    }

    @SubscribeEvent
    public void onWorldTick(TickEvent.WorldTickEvent event) {
        if (event.phase != TickEvent.Phase.END || event.world.isRemote) {
            return;
        }
        tick(event.world);
    }

    /** Breaks the canes due by now; public for the self-test. */
    public static void tick(World world) {
        Map<BlockPos, Long> map = PENDING.get(world);
        if (map == null || map.isEmpty()) {
            return;
        }
        long now = world.getTotalWorldTime();
        Map<BlockPos, Long> due = new LinkedHashMap<BlockPos, Long>();
        for (Iterator<Map.Entry<BlockPos, Long>> it = map.entrySet().iterator(); it.hasNext(); ) {
            Map.Entry<BlockPos, Long> entry = it.next();
            if (entry.getValue() <= now) {
                due.put(entry.getKey(), entry.getValue());
                it.remove();
            }
        }
        for (BlockPos pos : due.keySet()) {
            if (world.isBlockLoaded(pos) && doomed(world, pos)) {
                world.destroyBlock(pos, true);
            }
        }
    }

    @SubscribeEvent
    public void onUnload(WorldEvent.Unload event) {
        PENDING.remove(event.getWorld());
    }
}
