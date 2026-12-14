package com.canoestudio.retrofuturetrickytrials.shelf;

import com.canoestudio.retrofuturetrickytrials.RetroFutureTrickyTrials;

import net.minecraft.block.state.IBlockState;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;

import javax.annotation.Nullable;
import java.lang.reflect.Method;

public final class ShelfGameEvents {

    public static final String BLOCK_ACTIVATE = "block_activate";
    public static final String BLOCK_DEACTIVATE = "block_deactivate";
    public static final String ITEM_INTERACT_FINISH = "item_interact_finish";
    public static final String ENTITY_INTERACT = "entity_interact";

    private static boolean looked;
    @Nullable
    private static Method get;
    @Nullable
    private static Method context;
    @Nullable
    private static Method emit;

    @Nullable
    private static String last;
    @Nullable
    private static BlockPos lastPos;

    private ShelfGameEvents() {
    }

    public static synchronized boolean available() {
        if (!looked) {
            looked = true;
            try {
                Class<?> events = Class.forName("com.canoestudio.retrofuturecore.gameevent.GameEvents");
                Class<?> event = Class.forName("com.canoestudio.retrofuturecore.gameevent.GameEvent");
                Class<?> ctx = Class.forName("com.canoestudio.retrofuturecore.gameevent.GameEventContext");
                get = event.getMethod("get", ResourceLocation.class);
                context = ctx.getMethod("of", IBlockState.class);
                emit = events.getMethod("emit", World.class, event, BlockPos.class, ctx);
            } catch (ReflectiveOperationException | LinkageError e) {
                get = null;
                context = null;
                emit = null;
            }
        }
        return emit != null;
    }

    static void post(World world, BlockPos pos, String name, IBlockState state) {
        if (world == null || world.isRemote) {
            return;
        }
        synchronized (ShelfGameEvents.class) {
            last = name;
            lastPos = pos.toImmutable();
        }
        if (!available()) {
            return;
        }
        try {
            Object event = get.invoke(null, new ResourceLocation(name));
            if (event != null) {
                emit.invoke(null, world, event, pos, context.invoke(null, state));
            }
        } catch (ReflectiveOperationException | RuntimeException e) {
            RetroFutureTrickyTrials.LOGGER.warn("Shelf game event {} not sent", name, e);
        }
    }

    @Nullable
    public static synchronized String last() {
        return last;
    }

    @Nullable
    public static synchronized BlockPos lastPos() {
        return lastPos;
    }

    public static synchronized void clearLast() {
        last = null;
        lastPos = null;
    }
}
