package com.canoestudio.retrofuturecore.pose;

import net.minecraft.entity.player.EntityPlayer;

public interface PlayerMovement {

    default void beforeTravel(EntityPlayer player) {
    }

    default float waterSlowDown(EntityPlayer player, float slowDown) {
        return slowDown;
    }

    default double waterGravity(EntityPlayer player, double gravity) {
        return gravity;
    }

    default void beforeClientMove(EntityPlayer player) {
    }
}
