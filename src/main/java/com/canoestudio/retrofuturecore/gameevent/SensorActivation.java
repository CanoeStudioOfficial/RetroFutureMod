package com.canoestudio.retrofuturecore.gameevent;

import net.minecraft.entity.Entity;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;

import javax.annotation.Nullable;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;

public final class SensorActivation {

    public interface Handler {
        void activated(@Nullable Entity source, World world, BlockPos pos, int frequency);
    }

    private static final List<Handler> HANDLERS = new CopyOnWriteArrayList<Handler>();

    private SensorActivation() {
    }

    public static void addHandler(Handler handler) {
        HANDLERS.add(handler);
    }

    public static void activated(@Nullable Entity source, World world, BlockPos pos, int frequency) {
        if (world.isRemote || frequency < 1 || frequency > 15) {
            return;
        }
        for (Handler h : HANDLERS) {
            h.activated(source, world, pos, frequency);
        }
    }
}
