package com.canoestudio.retrofuturevillageandpillage.home;

import net.minecraft.entity.Entity;
import net.minecraft.entity.ai.EntityAIBase;
import net.minecraft.entity.ai.RandomPositionGenerator;
import net.minecraft.entity.passive.EntityVillager;
import net.minecraft.util.math.Vec3d;

import javax.annotation.Nullable;

public final class EntityAIVillagerPanic extends EntityAIBase {

    private static final double SPEED = 0.75D;

    private static final double FLEE_WITHIN = 6.0D;

    private final EntityVillager villager;

    public EntityAIVillagerPanic(EntityVillager villager) {
        this.villager = villager;
        this.setMutexBits(1);
    }

    @Override
    public boolean shouldExecute() {
        if (!PanicWatch.isPanicking(this.villager)) {
            return false;
        }

        Vec3d target = pickTarget();
        if (target == null) {
            return false;
        }

        return this.villager.getNavigator().tryMoveToXYZ(target.x, target.y, target.z, SPEED);
    }

    @Override
    public boolean shouldContinueExecuting() {
        return !this.villager.getNavigator().noPath() && PanicWatch.isPanicking(this.villager);
    }

    @Nullable
    private Vec3d pickTarget() {
        Entity threat = PanicWatch.threatOf(this.villager);

        if (threat != null && threat.getDistanceSq(this.villager) < FLEE_WITHIN * FLEE_WITHIN) {
            Vec3d from = new Vec3d(threat.posX, threat.posY, threat.posZ);

            // The game tries ten times for somewhere away from the threat before giving up.
            for (int attempt = 0; attempt < 10; attempt++) {
                Vec3d away = RandomPositionGenerator.findRandomTargetBlockAwayFrom(this.villager, 16, 7, from);
                if (away != null) {
                    return away;
                }
            }
            return null;
        }

        return RandomPositionGenerator.findRandomTarget(this.villager, 2, 2);
    }
}
