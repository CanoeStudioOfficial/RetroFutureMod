package com.canoestudio.retrofuturecore.gameevent;

import net.minecraft.util.math.Vec3d;
import net.minecraft.world.WorldServer;

public interface GameEventListener {

    enum Rules {
        V1_19, V1_20
    }

    PositionSource position();

    int radius();

    boolean handle(WorldServer world, GameEvent event, Vec3d origin, GameEventContext context);

    default Rules rules() {
        return Rules.V1_20;
    }

    default boolean immediate() {
        return false;
    }

    default boolean active() {
        return true;
    }
}
