package com.canoestudio.retrofutureupdateaquatic.dolphin;

import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.ai.EntityAIHurtByTarget;
import net.minecraft.entity.monster.EntityGuardian;

final class AIDefendPod extends EntityAIHurtByTarget {

    private final EntityDolphin dolphin;

    AIDefendPod(EntityDolphin dolphin) {
        super(dolphin, true);
        this.dolphin = dolphin;
    }

    @Override
    public boolean shouldExecute() {
        EntityLivingBase attacker = this.dolphin.getRevengeTarget();
        return !(attacker instanceof EntityGuardian) && super.shouldExecute();
    }
}
