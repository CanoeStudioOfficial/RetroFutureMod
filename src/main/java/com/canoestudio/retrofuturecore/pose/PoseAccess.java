package com.canoestudio.retrofuturecore.pose;

import net.minecraft.entity.player.EntityPlayer;

import java.util.function.Predicate;

public final class PoseAccess {

    private PoseAccess() {
    }

    public static void setOwnPlayer(Predicate<EntityPlayer> own) {
        Poses.ownPlayer = own;
    }

    public static void setCrawlKey(EntityPlayer player, boolean down) {
        Poses.setCrawlKey(player, down);
    }

    public static void received(EntityPlayer player, Pose pose) {
        Poses.received(player, pose);
    }
}
