package com.canoestudio.retrofuturecore.command.tick;

import net.minecraft.advancements.FunctionManager;
import net.minecraft.entity.Entity;
import net.minecraft.server.MinecraftServer;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.ITickable;
import net.minecraft.world.World;
import net.minecraft.world.WorldServer;

import java.util.function.BooleanSupplier;

public final class TickHooks {

    private static final long SPRINT_BATCH_NANOS = 50L * TickRateManager.NANOS_PER_MILLI;

    public static volatile BooleanSupplier paused = () -> false;

    private static long slotMs = 50L;
    private static long carryNanos;

    private TickHooks() {
    }

    // ---- P38: MinecraftServer.run --------------------------------------------------------------------------------

    public static long overloadMs() {
        return 1000L + 20L * slotMs;
    }

    public static long overloaded(long lagMs) {
        return lagMs % slotMs;
    }

    public static long msPerTick() {
        return slotMs;
    }

    public static long msPerTick(long llibraryMs) {
        return llibraryMs == 50L ? slotMs : Math.max(1L, llibraryMs * slotMs / 50L);
    }

    public static void runTick(MinecraftServer server) {
        ServerTickRateManager manager = Ticks.server();
        if (manager == null) {
            slotMs = 50L;
            carryNanos = 0L;
            server.tick();
            return;
        }
        if (manager.isSprinting() && !paused.getAsBoolean()) {
            long start = System.nanoTime();
            boolean ran = false;
            while (manager.isSprinting() && manager.checkShouldSprintThisTick()) {
                server.tick();
                manager.endTickWork();
                ran = true;
                if (System.nanoTime() - start >= SPRINT_BATCH_NANOS || !server.isServerRunning()) {
                    break;
                }
            }
            if (ran) {
                // The loop takes the batch's wall time off its budget, so nothing is caught up afterwards.
                slotMs = Math.max(1L, (System.nanoTime() - start) / TickRateManager.NANOS_PER_MILLI);
                carryNanos = 0L;
                return;
            }
        }
        long period = manager.nanosecondsPerTick();
        do {
            server.tick();
            carryNanos += period;
        } while (carryNanos < TickRateManager.NANOS_PER_MILLI && server.isServerRunning());
        slotMs = carryNanos / TickRateManager.NANOS_PER_MILLI;
        carryNanos -= slotMs * TickRateManager.NANOS_PER_MILLI;
    }

    public static void functions(FunctionManager functions) {
        ServerTickRateManager manager = Ticks.server();
        if (manager == null || manager.runsNormally()) {
            functions.update();
        }
    }

    // ---- P39: freezing ---------------------------------------------------------------------------------------------

    public static boolean frozenWorldTick(WorldServer world) {
        ServerTickRateManager manager = Ticks.server();
        if (manager == null || manager.runsNormally()) {
            return false;
        }
        world.getChunkProvider().tick();
        world.getPlayerChunkMap().tick();
        chunkHousekeeping(world);
        return true;
    }

    private static void chunkHousekeeping(WorldServer world) {
        java.util.Iterator<net.minecraft.world.chunk.Chunk> chunks =
                world.getPersistentChunkIterable(world.getPlayerChunkMap().getChunkIterator());
        while (chunks.hasNext()) {
            net.minecraft.world.chunk.Chunk chunk = chunks.next();
            chunk.enqueueRelightChecks();
            chunk.onTick(false);
        }
    }

    public static boolean skipEntity(World world, Entity entity) {
        TickRateManager manager = Ticks.of(world);
        return manager != null && manager.isEntityFrozen(entity);
    }

    public static void updateTile(ITickable tickable) {
        if (tickable instanceof TileEntity) {
            World world = ((TileEntity) tickable).getWorld();
            TickRateManager manager = world == null ? null : Ticks.of(world);
            if (manager != null && !manager.runsNormally()) {
                return;
            }
        }
        tickable.update();
    }

    static void resetLoop() {
        slotMs = 50L;
        carryNanos = 0L;
    }
}
