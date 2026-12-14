package com.canoestudio.retrofuturevillageandpillage.job;

import com.canoestudio.retrofuturevillageandpillage.ModConfig;
import com.canoestudio.retrofuturevillageandpillage.restock.RestockRules;

import net.minecraft.entity.ai.EntityAIBase;
import net.minecraft.entity.passive.EntityVillager;
import net.minecraft.util.math.BlockPos;

public class EntityAIWorkAtSite extends EntityAIBase {

    private static final int WALK_TIMEOUT = 400;

    private static final long WORK_INTERVAL = 300L;

    private final EntityVillager villager;

    private BlockPos target;

    private int walkTime;

    private boolean onTheWay;

    private static final long RETRY_TICKS = 200L;

    private long retryAt;

    public EntityAIWorkAtSite(EntityVillager villager) {
        this.villager = villager;

        // Movement only. Leaving look control alone means this never fights the villager's own
        // head-tracking, including while a player is trading with it.
        this.setMutexBits(1);
    }

    @Override
    public boolean shouldExecute() {
        if (!ModConfig.jobs.enabled || this.villager.isChild() || this.villager.getCustomer() != null) {
            return false;
        }

        if (this.villager.world.getTotalWorldTime() < this.retryAt) {
            return false;
        }

        boolean unemployed = Employment.isUnemployed(this.villager);

        if (unemployed) {
            // An unemployed villager is looking for any workstation at all, so it is not waiting on
            // one being registered for a career it does not have.
            if (!ModConfig.jobs.professionsFromWorkstations) {
                return false;
            }
        } else {
            // A career with no workstation registered has nowhere to go, and nothing is gated on it.
            if (!JobSiteRegistry.hasSite(this.villager)) {
                return false;
            }

            // 1.14's working day. Every employed villager goes to its workstation during work hours,
            // whether or not it has anything to restock, and uses it - which is what stamps it as
            // having worked, plays its work sound, and restocks it if a restock is due. Going only
            // when a trade had sold out left a village nobody traded with looking idle all day, and
            // after a day and a half no longer able to raise a golem, because golems need villagers
            // who have worked.
            if (!RestockRules.isWorkingHours(this.villager.world)) {
                return false;
            }

            // And no more often than 1.14 uses a workstation: once every fifteen seconds. Between
            // uses the villager is free to wander off and come back, as it does in 1.14.
            if (com.canoestudio.retrofuturevillageandpillage.home.GolemSpawner.workedWithin(this.villager, WORK_INTERVAL)) {
                return false;
            }
        }

        // Nothing claimed yet means there is nowhere to walk. Claiming happens on the villager's
        // own tick rather than here, so it is not waiting on this goal winning the movement mutex.
        BlockPos site = JobSite.validated(this.villager);
        if (site == null) {
            return false;
        }

        if (JobSite.isAtSite(this.villager)) {
            JobSiteClaims.onArrival(this.villager);
            return false;
        }

        this.target = site;
        return true;
    }

    @Override
    public void startExecuting() {
        this.walkTime = 0;
        walkToTarget();
    }

    @Override
    public boolean shouldContinueExecuting() {
        if (this.target == null || this.villager.getCustomer() != null) {
            return false;
        }

        // No way there: let the villager get on with something else, and do not ask again for a
        // while - a path search is not free. The failure is on record, and a minute of them costs
        // the villager the claim - see ClaimReach.
        if (!this.onTheWay) {
            this.retryAt = this.villager.world.getTotalWorldTime() + RETRY_TICKS;
            return false;
        }

        // Unreachable, or something keeps interrupting. Only stops walking - whether the claim is
        // worth keeping is decided on the villager's own tick, so that one owner decides it whether
        // or not this goal ever gets to run. See JobSiteClaims.
        if (++this.walkTime > WALK_TIMEOUT) {
            JobSiteClaims.noteUnreachable(this.villager, this.target);
            ClaimReach.failed(this.villager, ClaimReach.Claim.JOB);
            return false;
        }

        if (JobSite.isAtSite(this.villager)) {
            JobSiteClaims.onArrival(this.villager);
            return false;
        }

        // As 1.14's walk task: when the path runs out, a new one is asked for within half a second.
        if (this.villager.getNavigator().noPath() && this.walkTime % 10 == 0) {
            walkToTarget();
        }

        return true;
    }

    @Override
    public void resetTask() {
        this.target = null;
        this.villager.getNavigator().clearPath();
    }

    private void walkToTarget() {
        // Walks a path that falls short, as 1.14 does; only one that arrives stops the clock.
        WorkPathing.Walk walk = WorkPathing.walk(this.villager, this.target, ModConfig.jobs.walkSpeed);
        this.onTheWay = walk.moving();
        if (walk.answered()) {
            ClaimReach.walked(this.villager, ClaimReach.Claim.JOB, walk == WorkPathing.Walk.REACHES);
        }
    }
}
