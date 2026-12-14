package com.canoestudio.retrofuturecore.pose;

import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.player.EntityPlayer;

public final class MovementHooks {

    public static final double WATER_GRAVITY = 0.02D;

    private MovementHooks() {
    }

    public static void beforeTravel(EntityLivingBase entity) {
        if (entity instanceof EntityPlayer && Poses.moving()) {
            for (PlayerMovement m : Poses.movement()) {
                m.beforeTravel((EntityPlayer) entity);
            }
        }
    }

    public static float waterSlowDown(float slowDown, EntityLivingBase entity) {
        if (entity instanceof EntityPlayer && Poses.moving()) {
            for (PlayerMovement m : Poses.movement()) {
                slowDown = m.waterSlowDown((EntityPlayer) entity, slowDown);
            }
        }
        return slowDown;
    }

    public static double waterGravity(EntityLivingBase entity) {
        double gravity = WATER_GRAVITY;
        if (entity instanceof EntityPlayer && Poses.moving()) {
            for (PlayerMovement m : Poses.movement()) {
                gravity = m.waterGravity((EntityPlayer) entity, gravity);
            }
        }
        return gravity;
    }

    private static final ThreadLocal<EntityPlayer> EYES_OF = new ThreadLocal<EntityPlayer>();

    public static void eyesFor(EntityPlayer player) {
        EYES_OF.set(player);
    }

    public static float eyeHeight(float eyes) {
        EntityPlayer player = EYES_OF.get();
        if (player == null) {
            return eyes;
        }
        EYES_OF.set(null); // holds no player past the call
        return eyeHeight(eyes, player);
    }

    public static float eyeHeight(float eyes, EntityPlayer player) {
        if (player.height == Poses.CROUCH_HEIGHT && Poses.get(player) == Pose.SNEAKING && !player.isPlayerSleeping()
                && Poses.shortCrouch(player)) {
            return Poses.CROUCH_EYES;
        }
        return eyes;
    }

    public static void beforeClientMove(EntityPlayer player) {
        if (Poses.moving()) {
            for (PlayerMovement m : Poses.movement()) {
                m.beforeClientMove(player);
            }
        }
    }
}
