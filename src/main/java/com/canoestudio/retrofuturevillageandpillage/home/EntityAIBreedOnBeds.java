package com.canoestudio.retrofuturevillageandpillage.home;

import com.canoestudio.retrofuturevillageandpillage.ModConfig;
import com.canoestudio.retrofuturevillageandpillage.job.Employment;
import com.canoestudio.retrofuturevillageandpillage.restock.RestockRules;

import net.minecraft.entity.EntityAgeable;
import net.minecraft.entity.ai.EntityAIBase;
import net.minecraft.entity.passive.EntityVillager;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.entity.living.BabyEntitySpawnEvent;

public final class EntityAIBreedOnBeds extends EntityAIBase {

    private static final int COURTSHIP = 275;
    private static final int COURTSHIP_SPREAD = 50;

    private static final double CLOSE_ENOUGH_SQ = 5.0D;

    private static final double SEARCH_RANGE = 8.0D;

    private static final byte HEARTS = 12;
    private static final byte ANGRY = 13;

    private final EntityVillager villager;
    private final World world;

    private EntityVillager mate;
    private long endsAt;
    private boolean done;

    public EntityAIBreedOnBeds(EntityVillager villager) {
        this.villager = villager;
        this.world = villager.world;

        // Movement and looking, the same pair vanilla's mating task reserves.
        this.setMutexBits(3);
    }

    @Override
    public boolean shouldExecute() {
        if (!ModConfig.homes.enabled || !ModConfig.homes.bedsForBreeding) {
            return false;
        }

        // Vanilla's rate. Breeding is meant to be something that happens eventually, not on cue.
        if (this.villager.getRNG().nextInt(500) != 0 || !ready(this.villager)) {
            return false;
        }

        for (EntityVillager other : this.world.getEntitiesWithinAABB(EntityVillager.class,
                this.villager.getEntityBoundingBox().grow(SEARCH_RANGE, 3.0D, SEARCH_RANGE))) {
            if (other != this.villager && ready(other) && this.villager.canEntityBeSeen(other)) {
                this.mate = other;
                return true;
            }
        }

        return false;
    }

    private static boolean ready(EntityVillager villager) {
        return villager.isEntityAlive()
                && villager.getGrowingAge() == 0
                && villager.getCustomer() == null
                && !HomeSite.isSleeping(villager)
                && !EntityAISleep.isBedtime(villager)
                && !PanicWatch.isPanicking(villager)
                && !atWork(villager)
                && HomeSite.validated(villager) != null
                && VillagerFood.isWilling(villager);
    }

    private static boolean atWork(EntityVillager villager) {
        return !Employment.isUnemployed(villager) && !Employment.isNitwit(villager)
                && RestockRules.isWorkingHours(villager.world);
    }

    @Override
    public void startExecuting() {
        this.done = false;
        this.endsAt = this.world.getTotalWorldTime() + COURTSHIP
                + this.villager.getRNG().nextInt(COURTSHIP_SPREAD);
        this.villager.setMating(true);
        this.mate.setMating(true);
    }

    @Override
    public boolean shouldContinueExecuting() {
        return !this.done && this.mate != null && this.mate.isEntityAlive()
                && this.world.getTotalWorldTime() <= this.endsAt
                && ready(this.villager) && ready(this.mate);
    }

    @Override
    public void updateTask() {
        this.villager.getLookHelper().setLookPositionWithEntity(this.mate, 10.0F, 30.0F);

        if (this.villager.getDistanceSq(this.mate) > CLOSE_ENOUGH_SQ) {
            this.villager.getNavigator().tryMoveToEntityLiving(this.mate, 0.5D);
            return;
        }

        if (this.world.getTotalWorldTime() >= this.endsAt) {
            this.done = true;
            breed();
        } else if (this.villager.getRNG().nextInt(35) == 0) {
            this.world.setEntityState(this.villager, HEARTS);
            this.world.setEntityState(this.mate, HEARTS);
        }
    }

    @Override
    public void resetTask() {
        this.villager.setMating(false);
        if (this.mate != null) {
            this.mate.setMating(false);
        }
        this.mate = null;
    }

    private void breed() {
        // Eaten first, whatever comes of it.
        VillagerFood.eatForBreeding(this.villager);
        VillagerFood.eatForBreeding(this.mate);

        BlockPos bed = HomeClaims.freeBedFor(this.villager, true);
        if (bed == null) {
            this.world.setEntityState(this.villager, ANGRY);
            this.world.setEntityState(this.mate, ANGRY);
            VillageDebug.say(this.villager, "breeding: no free bed it could reach, so no baby");
            return;
        }

        EntityAgeable child = this.villager.createChild(this.mate);
        if (child == null) {
            return;
        }

        BabyEntitySpawnEvent event = new BabyEntitySpawnEvent(this.villager, this.mate, child);
        if (MinecraftForge.EVENT_BUS.post(event) || event.getChild() == null) {
            return;
        }

        this.villager.setGrowingAge(6000);
        this.mate.setGrowingAge(6000);

        child = event.getChild();
        child.setGrowingAge(-24000);
        // 1.14's rule for the baby's biome type, settled before it enters the world.
        if (child instanceof EntityVillager) {
            com.canoestudio.retrofuturevillageandpillage.data.VillagerTypes.set((EntityVillager) child,
                    com.canoestudio.retrofuturevillageandpillage.data.VillagerTypes.forBaby(this.villager, this.mate,
                            this.villager.getRNG()));
        }
        child.setLocationAndAngles(this.villager.posX, this.villager.posY, this.villager.posZ, 0.0F, 0.0F);

        // Another mod can refuse the spawn; a baby that never entered the world takes no bed.
        if (!this.world.spawnEntity(child)) {
            return;
        }
        this.world.setEntityState(child, HEARTS);

        // The bed that made the birth possible is the baby's.
        if (child instanceof EntityVillager) {
            HomeSite.set((EntityVillager) child, bed);
        }

        VillageDebug.say(this.villager, "breeding: a child was born");
    }
}
