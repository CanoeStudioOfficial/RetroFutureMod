package com.canoestudio.retrofuturevillageandpillage.illager;

import com.canoestudio.retrofuturevillageandpillage.raid.Raids;

import net.minecraft.entity.EntityCreature;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.ai.EntityAIHurtByTarget;

public final class EntityAIRaiderHurtByTarget extends EntityAIHurtByTarget {

    public EntityAIRaiderHurtByTarget(EntityCreature creature) {
        super(creature, true);
    }

    @Override
    public boolean shouldExecute() {
        EntityLivingBase attacker = this.taskOwner.getRevengeTarget();
        return attacker != null && !Raids.isRaider(attacker) && super.shouldExecute();
    }
}
