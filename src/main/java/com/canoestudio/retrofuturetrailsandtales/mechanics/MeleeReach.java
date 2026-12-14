package com.canoestudio.retrofuturetrailsandtales.mechanics;

import com.canoestudio.retrofuturetrailsandtales.ModConfig;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLiving;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.util.math.AxisAlignedBB;

public final class MeleeReach {

    public static final double REACH = Math.sqrt(2.04F) - 0.6F;

    private MeleeReach() {
    }

    public static boolean enabled() {
        return ModConfig.mechanics.meleeReach;
    }

    public static double distance(EntityLiving attacker, EntityLivingBase target, double distSq, double reach) {
        if (!enabled() || attacker == null || target == null) {
            return distSq;
        }
        if (canHit(attacker, target)) {
            double inside = reach > 0.0D ? reach * 0.5D : reach - 1.0D;
            return Math.min(distSq, inside);
        }
        return Math.max(distSq, Math.nextUp(Math.max(reach, 0.0D)));
    }

    public static boolean canHit(EntityLiving attacker, EntityLivingBase target) {
        return withinRange(attacker, target) && attacker.getEntitySenses().canSee(target);
    }

    public static boolean withinRange(EntityLivingBase attacker, EntityLivingBase target) {
        AxisAlignedBB hitbox = hitbox(target);
        return hitbox != null && attackBox(attacker).intersects(hitbox);
    }

    public static AxisAlignedBB attackBox(EntityLivingBase attacker) {
        AxisAlignedBB own = attacker.getEntityBoundingBox();
        Entity vehicle = attacker.getRidingEntity();
        AxisAlignedBB box = own;
        if (vehicle != null) {
            AxisAlignedBB v = vehicle.getEntityBoundingBox();
            box = new AxisAlignedBB(Math.min(own.minX, v.minX), own.minY, Math.min(own.minZ, v.minZ),
                    Math.max(own.maxX, v.maxX), own.maxY, Math.max(own.maxZ, v.maxZ));
        }
        return box.grow(REACH, 0.0D, REACH);
    }

    public static AxisAlignedBB hitbox(EntityLivingBase target) {
        AxisAlignedBB box = target.getEntityBoundingBox();
        Entity vehicle = target.getRidingEntity();
        if (vehicle == null) {
            return box;
        }
        double seat = vehicle.posY + vehicle.getMountedYOffset();
        if (seat <= box.minY) {
            return box;
        }
        if (seat >= box.maxY) {
            return null;
        }
        return new AxisAlignedBB(box.minX, seat, box.minZ, box.maxX, box.maxY, box.maxZ);
    }
}
