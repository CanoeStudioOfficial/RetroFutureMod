package com.canoestudio.retrofuturethewildupdate.frog;

import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLiving;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.Items;
import net.minecraft.item.ItemStack;
import net.minecraft.util.EnumHand;

import javax.annotation.Nullable;
import java.util.Random;

public final class FrogMemory {

    public static final double TEMPT_RANGE = 10.0D;
    public static final int TEMPT_COOLDOWN = 100;

    public boolean panicking;
    public int temptCooldown;
    public boolean tempted;
    @Nullable
    public EntityPlayer temptingPlayer;

    @Nullable
    public Entity lookTarget;
    public int lookTicks;
    public int nextLook;

    public int idleTicks;

    void tick(EntityLiving mob, Random random) {
        if (this.temptCooldown > 0) {
            this.temptCooldown--;
        }
        this.temptingPlayer = findTempter(mob);
        if (this.lookTarget != null && (--this.lookTicks <= 0 || !this.lookTarget.isEntityAlive())) {
            this.lookTarget = null;
        }
        if (--this.nextLook <= 0) {
            this.nextLook = 30 + random.nextInt(31);
            EntityPlayer player = mob.world.getClosestPlayerToEntity(mob, 6.0D);
            if (player != null && !player.isSpectator() && mob.getEntitySenses().canSee(player)) {
                look(player, random);
            }
        }
        if (this.lookTarget != null) {
            mob.getLookHelper().setLookPositionWithEntity(this.lookTarget, 35.0F, 40.0F);
        }
        if (this.idleTicks > 0) {
            this.idleTicks--;
        }
    }

    void look(Entity target, Random random) {
        this.lookTarget = target;
        this.lookTicks = 45 + random.nextInt(45);
    }

    @Nullable
    static EntityPlayer findTempter(EntityLiving mob) {
        EntityPlayer best = null;
        double bestD = TEMPT_RANGE * TEMPT_RANGE;
        for (EntityPlayer p : mob.world.playerEntities) {
            if (p.isSpectator() || !p.isEntityAlive()) {
                continue;
            }
            double d = p.getDistanceSq(mob);
            if (d <= bestD && (tempts(p.getHeldItem(EnumHand.MAIN_HAND)) || tempts(p.getHeldItem(EnumHand.OFF_HAND)))) {
                best = p;
                bestD = d;
            }
        }
        return best;
    }

    public static boolean tempts(ItemStack stack) {
        return !stack.isEmpty() && stack.getItem() == Items.SLIME_BALL;
    }
}
