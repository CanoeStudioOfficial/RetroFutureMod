package com.canoestudio.retrofuturecore.waterlog.builtin;

import com.canoestudio.retrofuturecore.RetroFutureCore;
import com.canoestudio.retrofuturecore.waterlog.Waterloggable;

import net.minecraft.block.BlockDynamicLiquid;
import net.minecraft.block.BlockLiquid;
import net.minecraft.block.state.BlockFaceShape;
import net.minecraft.block.state.IBlockState;
import net.minecraft.init.Blocks;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import net.minecraft.block.material.Material;
import net.minecraftforge.event.world.BlockEvent;
import net.minecraftforge.event.world.ChunkEvent;
import net.minecraftforge.event.world.WorldEvent;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.gameevent.TickEvent;
import net.minecraftforge.fml.relauncher.ReflectionHelper;

import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.WeakHashMap;

public final class WaterTicks {

    static final int DELAY = 5;

    private static final Map<World, Map<BlockPos, Long>> PENDING = new WeakHashMap<World, Map<BlockPos, Long>>();

    private static Method possible;
    private static Method canFlowInto;
    private static Method tryFlowInto;
    private static volatile boolean reflected;

    static void schedule(World world, BlockPos pos) {
        if (world.isRemote) {
            return;
        }
        synchronized (PENDING) {
            Map<BlockPos, Long> map = PENDING.computeIfAbsent(world, w -> new LinkedHashMap<BlockPos, Long>());
            map.putIfAbsent(pos.toImmutable(), world.getTotalWorldTime() + DELAY);
        }
    }

    @SubscribeEvent
    public void neighborNotify(BlockEvent.NeighborNotifyEvent event) {
        World world = event.getWorld();
        if (world.isRemote || !BuiltinWater.active()) {
            return;
        }
        BlockPos pos = event.getPos();
        int x = pos.getX();
        int y = pos.getY();
        int z = pos.getZ();
        // Every block change lands here: one store lookup, and nothing more where the chunk keeps no water and no
        // neighbor lies in another chunk.
        ChunkWater store = WaterStore.of(world, x >> 4, z >> 4);
        boolean empty = store == null || store.size() == 0;
        int lx = x & 15;
        int lz = z & 15;
        boolean edge = lx == 0 || lx == 15 || lz == 0 || lz == 15;
        if (empty && !edge) {
            return;
        }
        if (!empty) {
            if (store.has(x, y, z)) {
                schedule(world, pos);
            }
            if (store.has(x, y + 1, z)) {
                schedule(world, pos.up());
            }
            if (store.has(x, y - 1, z)) {
                schedule(world, pos.down());
            }
        }
        for (EnumFacing side : EnumFacing.Plane.HORIZONTAL) {
            int nx = x + side.getXOffset();
            int nz = z + side.getZOffset();
            ChunkWater there = (nx >> 4) == (x >> 4) && (nz >> 4) == (z >> 4) ? store : WaterStore.of(world, nx >> 4, nz >> 4);
            if (there != null && there.has(nx, y, nz)) {
                schedule(world, pos.offset(side));
            }
        }
    }

    @SubscribeEvent
    public void chunkLoad(ChunkEvent.Load event) {
        net.minecraft.world.chunk.Chunk chunk = event.getChunk();
        World world = chunk.getWorld();
        if (world == null || world.isRemote || !BuiltinWater.active()) {
            return;
        }
        ChunkWater store = WaterStore.of(chunk);
        if (store == null || store.size() == 0 || world.provider.doesWaterVaporize()) {
            return;
        }
        BlockPos.MutableBlockPos next = new BlockPos.MutableBlockPos();
        for (BlockPos pos : store.positions()) {
            IBlockState holder = chunk.getBlockState(pos);
            for (EnumFacing side : EnumFacing.VALUES) {
                if (side == EnumFacing.UP) {
                    continue;
                }
                next.setPos(pos.getX() + side.getXOffset(), pos.getY() + side.getYOffset(), pos.getZ() + side.getZOffset());
                IBlockState there;
                if ((next.getX() >> 4) == chunk.x && (next.getZ() >> 4) == chunk.z) {
                    there = chunk.getBlockState(next);
                } else if (world.isBlockLoaded(next)) {
                    there = world.getBlockState(next);
                } else {
                    continue;
                }
                if (there.getMaterial() == Material.AIR && passes(world, pos, holder, side)) {
                    schedule(world, pos);
                    break;
                }
            }
        }
    }

    @SubscribeEvent
    public void worldTick(TickEvent.WorldTickEvent event) {
        if (event.phase != TickEvent.Phase.END) {
            return;
        }
        World world = event.world;
        WaterHooks.flush(world);
        if (world.isRemote) {
            return;
        }
        List<BlockPos> due = new ArrayList<BlockPos>();
        synchronized (PENDING) {
            Map<BlockPos, Long> map = PENDING.get(world);
            if (map == null || map.isEmpty()) {
                return;
            }
            long now = world.getTotalWorldTime();
            for (Iterator<Map.Entry<BlockPos, Long>> it = map.entrySet().iterator(); it.hasNext(); ) {
                Map.Entry<BlockPos, Long> e = it.next();
                if (e.getValue() <= now) {
                    due.add(e.getKey());
                    it.remove();
                }
            }
        }
        long t0 = System.nanoTime();
        for (BlockPos pos : due) {
            if (world.isBlockLoaded(pos) && BuiltinWater.kept(world, pos)) {
                spread(world, pos);
            }
        }
        long spent = System.nanoTime() - t0;
        if (spent > maxTickNanos) {
            maxTickNanos = spent;
        }
    }

    private static volatile long maxTickNanos;

    public static long maxTickNanos() {
        return maxTickNanos;
    }

    public static void resetTiming() {
        maxTickNanos = 0;
    }

    @SubscribeEvent
    public void unload(WorldEvent.Unload event) {
        synchronized (PENDING) {
            PENDING.remove(event.getWorld());
        }
        WaterHooks.unload(event.getWorld());
    }

    static boolean passes(World world, BlockPos pos, IBlockState holder, EnumFacing side) {
        if (holder.getBlock() instanceof Waterloggable) {
            Boolean flows = ((Waterloggable) holder.getBlock()).waterFlowsThrough(holder, world, pos, side);
            if (flows != null) {
                return flows;
            }
        }
        if (holder.getBlock() instanceof net.minecraft.block.BlockTrapDoor) {
            return side != trapdoorClosedFace(holder);
        }
        return holder.getBlockFaceShape(world, pos, side) != BlockFaceShape.SOLID;
    }

    static EnumFacing trapdoorClosedFace(IBlockState trapdoor) {
        if (trapdoor.getValue(net.minecraft.block.BlockTrapDoor.OPEN)) {
            return trapdoor.getValue(net.minecraft.block.BlockTrapDoor.FACING).getOpposite();
        }
        return trapdoor.getValue(net.minecraft.block.BlockTrapDoor.HALF) == net.minecraft.block.BlockTrapDoor.DoorHalf.TOP
                ? EnumFacing.UP : EnumFacing.DOWN;
    }

    private static boolean reflect() {
        return reflected ? possible != null : reflectOnce();
    }

    private static synchronized boolean reflectOnce() {
        if (!reflected) {
            try {
                possible = ReflectionHelper.findMethod(BlockDynamicLiquid.class, "getPossibleFlowDirections", "func_176376_e",
                        World.class, BlockPos.class);
                canFlowInto = ReflectionHelper.findMethod(BlockDynamicLiquid.class, "canFlowInto", "func_176373_h",
                        World.class, BlockPos.class, IBlockState.class);
                tryFlowInto = ReflectionHelper.findMethod(BlockDynamicLiquid.class, "tryFlowInto", "func_176375_a",
                        World.class, BlockPos.class, IBlockState.class, int.class);
            } catch (RuntimeException e) {
                RetroFutureCore.LOGGER.warn("Waterlogging: vanilla's water flow methods not found; kept water will not flow out.", e);
                possible = null;
            }
            reflected = true;
        }
        return possible != null;
    }

    @SuppressWarnings("unchecked")
    static void spread(World world, BlockPos pos) {
        if (!reflect() || world.provider.doesWaterVaporize()) {
            return;
        }
        BlockDynamicLiquid water = Blocks.FLOWING_WATER;
        IBlockState holder = world.getBlockState(pos);
        try {
            BlockPos down = pos.down();
            IBlockState below = world.getBlockState(down);
            boolean downOpen = passes(world, pos, holder, EnumFacing.DOWN);
            if (downOpen && (Boolean) canFlowInto.invoke(water, world, down, WaterHooks.view(world, down))) {
                tryFlowInto.invoke(water, world, down, below, 8);
                return;
            }
            // Fast path: no open side water could enter (a holder walled in, or among other holders) costs no search.
            boolean any = false;
            for (EnumFacing side : EnumFacing.Plane.HORIZONTAL) {
                if (!passes(world, pos, holder, side)) {
                    continue;
                }
                BlockPos next = pos.offset(side);
                IBlockState there = world.getBlockState(next);
                if (there.getBlockFaceShape(world, next, side.getOpposite()) != BlockFaceShape.SOLID
                        && (Boolean) canFlowInto.invoke(water, world, next, there)) {
                    any = true;
                    break;
                }
            }
            if (!any) {
                return;
            }
            Set<EnumFacing> sides = (Set<EnumFacing>) possible.invoke(water, world, pos);
            for (EnumFacing side : sides) {
                if (!passes(world, pos, holder, side)) {
                    continue;
                }
                BlockPos next = pos.offset(side);
                IBlockState there = world.getBlockState(next);
                if (there.getBlockFaceShape(world, next, side.getOpposite()) == BlockFaceShape.SOLID) {
                    continue;
                }
                tryFlowInto.invoke(water, world, next, there, 1);
            }
        } catch (ReflectiveOperationException e) {
            RetroFutureCore.LOGGER.warn("Waterlogging: kept water could not flow at {}", pos, e);
        }
    }

    public static int level(World world, BlockPos pos) {
        IBlockState s = world.getBlockState(pos);
        if (s.getBlock() instanceof BlockLiquid) {
            return s.getValue(BlockLiquid.LEVEL);
        }
        return BuiltinWater.kept(world, pos) ? 0 : -1;
    }
}
