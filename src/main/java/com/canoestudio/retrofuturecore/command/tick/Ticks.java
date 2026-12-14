package com.canoestudio.retrofuturecore.command.tick;

import net.minecraft.world.World;

import javax.annotation.Nullable;

public final class Ticks {

    private static volatile ServerTickRateManager server;
    private static final TickRateManager CLIENT = new TickRateManager();

    private Ticks() {
    }

    @Nullable
    public static ServerTickRateManager server() {
        return server;
    }

    static void setServer(@Nullable ServerTickRateManager manager) {
        server = manager;
    }

    public static TickRateManager client() {
        return CLIENT;
    }

    @Nullable
    public static TickRateManager of(World world) {
        return world.isRemote ? CLIENT : server;
    }
}
