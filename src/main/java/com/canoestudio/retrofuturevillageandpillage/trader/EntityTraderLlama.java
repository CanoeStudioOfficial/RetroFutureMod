package com.canoestudio.retrofuturevillageandpillage.trader;

import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityAgeable;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.ai.EntityAIPanic;
import net.minecraft.entity.ai.EntityAITarget;
import net.minecraft.entity.passive.EntityLlama;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.world.World;

import javax.annotation.Nullable;

public class EntityTraderLlama extends EntityLlama {

    private static final String TAG_DESPAWN = "DespawnDelay";

    private int despawnDelay = 47999;

    public EntityTraderLlama(World world) {
        super(world);
    }

    @Override
    protected void initEntityAI() {
        super.initEntityAI();
        this.tasks.addTask(1, new EntityAIPanic(this, 2.0D));
        this.targetTasks.addTask(1, new DefendTrader(this));
    }

    @Override
    protected void mountTo(EntityPlayer player) {
        if (!(getLeashHolder() instanceof EntityWanderingTrader)) {
            super.mountTo(player);
        }
    }

    @Override
    public void onLivingUpdate() {
        super.onLivingUpdate();
        if (!this.world.isRemote) {
            tickDespawn();
        }
    }

    private void tickDespawn() {
        if (!canLeave()) {
            return;
        }
        Entity holder = getLeashHolder();
        this.despawnDelay = holder instanceof EntityWanderingTrader
                ? ((EntityWanderingTrader) holder).getDespawnDelay() - 1
                : this.despawnDelay - 1;
        if (this.despawnDelay <= 0) {
            clearLeashed(true, false);
            setDead();
        }
    }

    private boolean canLeave() {
        boolean otherLead = getLeashed() && !(getLeashHolder() instanceof EntityWanderingTrader);
        return !isTame() && !otherLead && !isBeingRidden();
    }

    public int getDespawnDelay() {
        return this.despawnDelay;
    }

    public void setDespawnDelay(int ticks) {
        this.despawnDelay = ticks;
    }

    @Override
    public EntityLlama createChild(EntityAgeable other) {
        EntityLlama plain = super.createChild(other);
        EntityTraderLlama foal = new EntityTraderLlama(this.world);
        NBTTagCompound tag = new NBTTagCompound();
        plain.writeEntityToNBT(tag);
        foal.readEntityFromNBT(tag);
        return foal;
    }

    @Override
    public void writeEntityToNBT(NBTTagCompound compound) {
        super.writeEntityToNBT(compound);
        compound.setInteger(TAG_DESPAWN, this.despawnDelay);
    }

    @Override
    public void readEntityFromNBT(NBTTagCompound compound) {
        super.readEntityFromNBT(compound);
        if (compound.hasKey(TAG_DESPAWN, 99)) {
            this.despawnDelay = compound.getInteger(TAG_DESPAWN);
        }
    }

    static final class DefendTrader extends EntityAITarget {

        private final EntityLlama llama;

        @Nullable
        private EntityLivingBase offender;

        private int handledTimer = -1;

        DefendTrader(EntityLlama llama) {
            super(llama, false);
            this.llama = llama;
            setMutexBits(1);
        }

        @Override
        public boolean shouldExecute() {
            if (!this.llama.getLeashed() || !(this.llama.getLeashHolder() instanceof EntityWanderingTrader)) {
                return false;
            }
            EntityWanderingTrader trader = (EntityWanderingTrader) this.llama.getLeashHolder();
            this.offender = trader.getRevengeTarget();
            return trader.getRevengeTimer() != this.handledTimer && this.offender != null
                    && isSuitableTarget(this.offender, false);
        }

        @Override
        public void startExecuting() {
            this.llama.setAttackTarget(this.offender);
            Entity holder = this.llama.getLeashHolder();
            if (holder instanceof EntityWanderingTrader) {
                this.handledTimer = ((EntityWanderingTrader) holder).getRevengeTimer();
            }
            super.startExecuting();
        }
    }
}
