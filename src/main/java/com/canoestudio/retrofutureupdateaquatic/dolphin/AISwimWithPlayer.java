package com.canoestudio.retrofutureupdateaquatic.dolphin;

import net.minecraft.entity.ai.EntityAIBase;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.potion.PotionEffect;

import javax.annotation.Nullable;

final class AISwimWithPlayer extends EntityAIBase {

    static final int GRACE_TICKS = 100;
    static final double START_RANGE = 10.0D;
    static final double KEEP_RANGE_SQ = 256.0D;

    private final EntityDolphin dolphin;
    private final double speed;
    @Nullable
    private EntityPlayer player;

    AISwimWithPlayer(EntityDolphin dolphin, double speed) {
        this.dolphin = dolphin;
        this.speed = speed;
        this.setMutexBits(3);
    }

    static boolean isSwimming(EntityPlayer player) {
        return player.isInWater() && player.isSprinting() && !player.isSpectator();
    }

    @Override
    public boolean shouldExecute() {
        this.player = this.closestVisiblePlayer();
        return this.player != null && isSwimming(this.player);
    }

    @Nullable
    private EntityPlayer closestVisiblePlayer() {
        EntityPlayer best = null;
        double bestDistance = Double.MAX_VALUE;
        for (EntityPlayer candidate : this.dolphin.world.playerEntities) {
            if (candidate.isSpectator() || !candidate.isEntityAlive()) {
                continue;
            }
            double range = START_RANGE * visibility(candidate);
            double d = this.dolphin.getDistanceSq(candidate);
            if (d > range * range || d >= bestDistance || !this.dolphin.getEntitySenses().canSee(candidate)) {
                continue;
            }
            best = candidate;
            bestDistance = d;
        }
        return best;
    }

    static double visibility(EntityPlayer player) {
        double v = 1.0D;
        if (player.isSneaking()) {
            v *= 0.8D;
        }
        if (player.isInvisible()) {
            float cover = player.getArmorVisibility();
            if (cover < 0.1F) {
                cover = 0.1F;
            }
            v *= 0.7D * cover;
        }
        return v;
    }

    @Override
    public boolean shouldContinueExecuting() {
        return this.player != null && isSwimming(this.player) && this.dolphin.getDistanceSq(this.player) < KEEP_RANGE_SQ;
    }

    @Override
    public void startExecuting() {
        this.player.addPotionEffect(new PotionEffect(DolphinContent.dolphinsGrace(), GRACE_TICKS));
    }

    @Override
    public void resetTask() {
        this.player = null;
        this.dolphin.getNavigator().clearPath();
    }

    @Override
    public void updateTask() {
        this.dolphin.getLookHelper().setLookPositionWithEntity(this.player,
                this.dolphin.getHorizontalFaceSpeed() + 20, this.dolphin.getVerticalFaceSpeed());
        if (this.dolphin.getDistanceSq(this.player) < 6.25D) {
            this.dolphin.getNavigator().clearPath();
        } else {
            this.dolphin.getNavigator().tryMoveToEntityLiving(this.player, this.speed);
        }
        if (isSwimming(this.player) && this.player.world.rand.nextInt(6) == 0) {
            this.player.addPotionEffect(new PotionEffect(DolphinContent.dolphinsGrace(), GRACE_TICKS));
        }
    }
}
