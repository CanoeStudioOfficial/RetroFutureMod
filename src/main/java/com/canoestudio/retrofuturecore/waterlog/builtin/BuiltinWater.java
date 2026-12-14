package com.canoestudio.retrofuturecore.waterlog.builtin;

import com.canoestudio.retrofuturecore.RetroFutureCore;
import com.canoestudio.retrofuturecore.waterlog.WaterBackend;
import com.canoestudio.retrofuturecore.waterlog.Waterloggable;
import com.canoestudio.retrofuturecore.waterlog.Waterlogging;

import net.minecraft.block.Block;
import net.minecraft.block.BlockLiquid;
import net.minecraft.block.material.Material;
import net.minecraft.block.state.IBlockState;
import net.minecraft.init.Blocks;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.IBlockAccess;
import net.minecraft.world.World;
import net.minecraft.world.chunk.Chunk;
import net.minecraft.world.chunk.ChunkPrimer;
import net.minecraftforge.common.MinecraftForge;

public final class BuiltinWater implements WaterBackend {

    private static volatile boolean active;

    private static volatile Boolean server;

    static final int DRY = Waterlogging.REMOVE_WATER;

    public BuiltinWater() {
    }

    public static boolean active() {
        return active;
    }

    public static boolean activeClient() {
        return active && server != Boolean.FALSE;
    }

    public static boolean active(World world) {
        return world.isRemote ? activeClient() : active;
    }

    static void serverSaid(Boolean on) {
        server = on;
        if (Boolean.TRUE.equals(on) && !active) {
            RetroFutureCore.LOGGER.warn("This server keeps water in blocks with RetroFutureCore's own waterlogging, but it is "
                    + "off here (waterlogging.builtIn false, or an older backport): blocks holding water will look dry. "
                    + "Turn it on and restart to see it.");
        }
    }

    public static void start() {
        if (active) {
            return;
        }
        active = true;
        WaterStore.register();
        WaterNetwork.init();
        MinecraftForge.EVENT_BUS.register(new WaterNetwork.Events());
        MinecraftForge.EVENT_BUS.register(new WaterTicks());
        MinecraftForge.EVENT_BUS.register(new WaterBuckets());
        WaterBuckets.registerDispense();
        RetroFutureCore.LOGGER.info("Waterlogging: RetroFutureCore's own (Fluidlogged API is not installed).");
    }

    static ChunkWater store(World world, BlockPos pos) {
        Chunk chunk = world.getChunkProvider().getLoadedChunk(pos.getX() >> 4, pos.getZ() >> 4);
        return chunk == null ? null : WaterStore.of(chunk);
    }

    public static boolean kept(IBlockAccess world, BlockPos pos) {
        if (world instanceof World) {
            ChunkWater water = store((World) world, pos);
            return water != null && water.has(pos);
        }
        return WaterStore.has(world, pos);
    }

    static boolean isSource(IBlockState state) {
        Block block = state.getBlock();
        return (block == Blocks.WATER || block == Blocks.FLOWING_WATER) && state.getValue(BlockLiquid.LEVEL) == 0;
    }

    @Override
    public boolean hasWater(IBlockAccess world, BlockPos pos) {
        IBlockState state = world.getBlockState(pos);
        if (state.getMaterial() == Material.WATER) {
            return true;
        }
        return Holders.holds(state.getBlock()) && kept(world, pos);
    }

    @Override
    public boolean hasWaterSource(IBlockAccess world, BlockPos pos) {
        IBlockState state = world.getBlockState(pos);
        if (state.getMaterial() == Material.WATER) {
            return !state.getPropertyKeys().contains(BlockLiquid.LEVEL) || state.getValue(BlockLiquid.LEVEL) == 0;
        }
        return Holders.holds(state.getBlock()) && kept(world, pos);
    }

    @Override
    public boolean canHoldWater(IBlockState state, World world, BlockPos pos) {
        return ChunkWater.inRange(pos.getY()) && Holders.canHold(state, world, pos);
    }

    @Override
    public boolean setWater(World world, BlockPos pos, boolean water, int flags) {
        IBlockState state = world.getBlockState(pos);
        if (state.getMaterial().isLiquid()) {
            return false;
        }
        ChunkWater store = store(world, pos);
        if (store == null) {
            return false;
        }
        boolean had = store.has(pos);
        if (water) {
            if (had) {
                return true;
            }
            if (!canHoldWater(state, world, pos) || world.provider.doesWaterVaporize()) {
                return false;
            }
            store.set(pos, true);
            changed(world, pos, state, true, flags);
            return true;
        }
        if (!had) {
            return true;
        }
        store.set(pos, false);
        if (Holders.required(state)) {
            // The water is already gone, so nothing is left behind: no drop, no source.
            world.setBlockState(pos, Blocks.AIR.getDefaultState(), flags | DRY);
            if (!world.isRemote) {
                WaterNetwork.sendChange(world, pos, false);
            }
            return true;
        }
        changed(world, pos, state, false, flags);
        return true;
    }

    static void relight(World world, BlockPos pos) {
        if (!world.isRemote && !world.isAreaLoaded(pos, 17, false)) {
            com.canoestudio.retrofuturecore.light.LateLight.later(world, pos);
            return;
        }
        world.checkLight(pos);
    }

    static void changed(World world, BlockPos pos, IBlockState state, boolean water, int flags) {
        if (!world.isRemote) {
            WaterNetwork.sendChange(world, pos, water);
        } else {
            world.markBlockRangeForRenderUpdate(pos, pos);
        }
        relight(world, pos);
        if (state.getBlock() instanceof Waterloggable) {
            ((Waterloggable) state.getBlock()).onWaterChanged(world, pos, world.getBlockState(pos), water);
        }
        if ((flags & 1) != 0 && !world.isRemote) {
            world.notifyNeighborsOfStateChange(pos, state.getBlock(), false);
            if (water) {
                WaterTicks.schedule(world, pos);
            }
        }
    }

    @Override
    public boolean placeKeepingWater(World world, BlockPos pos, IBlockState state, int flags) {
        boolean wet = hasWaterSource(world, pos);
        if (!world.setBlockState(pos, state, flags & ~DRY) && world.getBlockState(pos) != state) {
            return false;
        }
        if (wet && !hasWaterSource(world, pos) && canHoldWater(world.getBlockState(pos), world, pos)) {
            setWater(world, pos, true, flags);
        }
        return true;
    }

    @Override
    public boolean placeWithWater(World world, BlockPos pos, IBlockState state, int flags) {
        if (!world.setBlockState(pos, state, flags & ~DRY) && world.getBlockState(pos) != state) {
            return false;
        }
        return setWater(world, pos, true, flags);
    }

    @Override
    public boolean placeDry(World world, BlockPos pos, IBlockState state, int flags) {
        boolean placed = world.setBlockState(pos, state, flags | DRY);
        IBlockState now = world.getBlockState(pos);
        if (now == state && kept(world, pos)) {
            setWater(world, pos, false, flags);
        }
        return placed || now == state;
    }

    @Override
    public void setWater(ChunkPrimer primer, int x, int y, int z, boolean water) {
        // A primer has no room for it; generation sets water once the chunk exists (populate, decoration).
    }
}
