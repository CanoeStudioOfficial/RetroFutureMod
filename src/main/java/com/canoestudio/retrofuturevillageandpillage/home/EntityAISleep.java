package com.canoestudio.retrofuturevillageandpillage.home;

import com.canoestudio.retrofuturevillageandpillage.ModConfig;
import com.canoestudio.retrofuturevillageandpillage.job.ClaimReach;
import com.canoestudio.retrofuturevillageandpillage.job.WorkPathing;

import net.minecraft.entity.ai.EntityAIBase;
import net.minecraft.entity.passive.EntityVillager;
import net.minecraft.util.math.BlockPos;

public final class EntityAISleep extends EntityAIBase {

    private static final long TICKS_PER_DAY = 24000L;

    private static final double SLEEP_HEIGHT = 0.75D;

    private static final double BED_TOP = 0.5625D;

    private static final double SHOVED_OUT = 1.14D;

    private static final double LOWEST = 0.4D;

    private static final int SHOVED_COOLDOWN = 40;

    private static final int NO_PATH_RETRY = 20;

    private final EntityVillager villager;

    private BlockPos bed;

    private int repathIn;

    public EntityAISleep(EntityVillager villager) {
        this.villager = villager;

        // Movement and looking. Holding both is what keeps a sleeping villager in bed.
        this.setMutexBits(3);
    }

    @Override
    public boolean shouldExecute() {
        if (!ModConfig.homes.enabled || !ModConfig.homes.sleepAtNight) {
            return false;
        }

        // Babies sleep too, as they do from 1.14 - see the VILLAGER_BABY schedule, which rests at
        // 12000 alongside everybody else.
        if (this.villager.getCustomer() != null) {
            return false;
        }

        if (!isBedtime(this.villager) || HomeSite.isDisturbed(this.villager)) {
            return false;
        }

        // A frightened villager does not go to bed, and one already in bed gets out - see below.
        if (PanicWatch.isPanicking(this.villager)) {
            return false;
        }

        this.bed = HomeSite.validated(this.villager);
        return this.bed != null;
    }

    @Override
    public void startExecuting() {
        this.repathIn = 0;
    }

    @Override
    public boolean shouldContinueExecuting() {
        if (this.bed == null || this.villager.getCustomer() != null) {
            return false;
        }

        if (!isBedtime(this.villager) || HomeSite.validated(this.villager) == null) {
            return false;
        }

        // Turned out of bed by a player. Stop rather than climb back in.
        if (HomeSite.isDisturbed(this.villager)) {
            return false;
        }

        // Attacked, or a zombie or illager in sight: the villager wakes and runs, and goes back to
        // bed once the fright has passed, as the game's villagers do.
        if (PanicWatch.isPanicking(this.villager)) {
            return false;
        }

        if (HomeSite.isSleeping(this.villager)) {
            return stillInBed();
        }

        // 1.14's rest activity: with a home, the villager does nothing else all night but head for it
        // (StayNearPointTask aims the walk at the bed every tick). Holding the goal is what keeps the
        // wandering and idle goals from walking it off between tries. A bed it truly cannot reach is
        // given up after a minute by HomeClaims (ClaimReach), which ends this goal.
        return true;
    }

    @Override
    public void updateTask() {
        if (HomeSite.isSleeping(this.villager)) {
            lieStill();
            return;
        }

        if (HomeSite.isAtBed(this.villager)) {
            // 1.14's SleepAtHomeTask will not start in an occupied bed. The villager stays up beside
            // it, and HomeClaims has it give the bed up - see there.
            // Not into bed in the last moments of the night: after a player sleeps the night away, the
            // day starts with a few ticks of bedtime left and the bed just freed, and the villager would
            // climb in only to get up again a moment later.
            if (!HomeSite.isOccupiedByOther(this.villager, this.bed) && bedtimeLeft(this.villager) > LATE) {
                fallAsleep();
            }
            return;
        }

        // As 1.14's walk task: when the path runs out - arrived short of the bed, interrupted, or never
        // found - a new one is asked for straight away; only a search that found nothing waits a second.
        if (this.villager.getNavigator().noPath() && --this.repathIn <= 0) {
            walkToBed();
        }
    }

    private void walkToBed() {
        WorkPathing.Walk walk = WorkPathing.walk(this.villager, this.bed, ModConfig.jobs.walkSpeed);
        this.repathIn = walk.moving() ? this.villager.getRNG().nextInt(10) : NO_PATH_RETRY;
        if (walk.answered()) {
            ClaimReach.walked(this.villager, ClaimReach.Claim.HOME, walk == WorkPathing.Walk.REACHES);
        }
    }

    @Override
    public void resetTask() {
        if (HomeSite.isSleeping(this.villager)) {
            if (stillInBed()) {
                wakeUp();
            } else {
                // Shoved out rather than woken by the morning, so it waits before trying again -
                // otherwise it climbs straight back in against whoever is pushing it.
                HomeSite.disturb(this.villager, SHOVED_COOLDOWN);
                this.villager.setNoGravity(false);
                SleepPose.apply(this.villager, false);
                VillageDebug.say(this.villager, "sleep: pushed out of bed");
            }
        }

        this.bed = null;
    }

    private void fallAsleep() {
        ClaimReach.reached(this.villager, ClaimReach.Claim.HOME);
        this.villager.getNavigator().clearPath();
        HomeSite.setSleeping(this.villager, true);

        // Put squarely in the bed once, on the way in. Every tick after this it is free to be moved.
        this.villager.setPosition(
                this.bed.getX() + 0.5D,
                this.bed.getY() + SLEEP_HEIGHT,
                this.bed.getZ() + 0.5D);
        this.villager.motionX = 0.0D;
        this.villager.motionZ = 0.0D;

        SleepPose.apply(this.villager, true);
        lieStill();
        SleepSync.broadcast(this.villager);
        VillageDebug.say(this.villager, "sleep: went to bed");
    }

    private void lieStill() {
        this.villager.getNavigator().clearPath();

        // Gravity is what made a sleeping villager bounce: holding it at a fixed height while the
        // physics pulled it down meant the two fought every tick. Turning gravity off settles that,
        // and a villager asleep has no business falling anywhere.
        this.villager.setNoGravity(true);
        this.villager.motionY = 0.0D;
        this.villager.fallDistance = 0.0F;
        this.villager.onGround = true;

        // Sideways is left alone on purpose, because in 1.14 a sleeping villager can be shoved. The
        // motion another entity imparts is allowed to move it, damped so a nudge settles rather than
        // sending it sliding across the room, and if it ends up far enough from the bed the test in
        // stillInBed has it up - which is exactly how a player pushes a villager out of bed.
        this.villager.motionX *= 0.8D;
        this.villager.motionZ *= 0.8D;

        // Pinned to 180 so vanilla's applyRotations - rotate(180 - yaw) - comes out as no rotation
        // at all. That is what lets the renderer apply vanilla's sleeping angles unmodified, rather
        // than composing them with whichever way the villager happened to be facing when it lay
        // down, which is what had them sleeping sideways.
        this.villager.rotationYaw = 180.0F;
        this.villager.renderYawOffset = 180.0F;
        this.villager.rotationYawHead = 180.0F;
        this.villager.prevRotationYaw = 180.0F;
        this.villager.prevRenderYawOffset = 180.0F;

        // Only the height is held. Pinning where it lies as well would undo any push before anybody
        // saw it, which is what stopped villagers being movable at all.
        this.villager.setPosition(
                this.villager.posX,
                this.bed.getY() + SLEEP_HEIGHT,
                this.villager.posZ);
    }

    private boolean stillInBed() {
        if (this.villager.posY <= this.bed.getY() + LOWEST) {
            return false;
        }

        double dx = this.villager.posX - (this.bed.getX() + 0.5D);
        double dz = this.villager.posZ - (this.bed.getZ() + 0.5D);

        return dx * dx + dz * dz <= SHOVED_OUT * SHOVED_OUT;
    }

    private void wakeUp() {
        HomeSite.setSleeping(this.villager, false);
        this.villager.setNoGravity(false);

        // Stood on top of the bed rather than inside it.
        //
        // A bed's collision box is nine sixteenths high, so putting the villager a tenth of a block
        // above the block position drops it inside the frame - waist deep in its own bed, stuck
        // there until something pushes it out. Standing it on the mattress instead lets it simply
        // walk off, and gravity has it on the floor a moment later.
        this.villager.setPosition(
                this.bed.getX() + 0.5D,
                this.bed.getY() + BED_TOP,
                this.bed.getZ() + 0.5D);
        SleepPose.apply(this.villager, false);

        SleepSync.broadcast(this.villager);
        VillageDebug.say(this.villager, "sleep: woke up");
    }

    private static final int LATE = 100;

    static long bedtimeLeft(EntityVillager villager) {
        long timeOfDay = villager.world.getWorldTime() % TICKS_PER_DAY;
        return Math.floorMod(ModConfig.homes.sleepEndTime - timeOfDay, (long) TICKS_PER_DAY);
    }

    public static boolean isBedtime(EntityVillager villager) {
        long timeOfDay = villager.world.getWorldTime() % TICKS_PER_DAY;
        int start = ModConfig.homes.sleepStartTime;
        int end = ModConfig.homes.sleepEndTime;

        if (start <= end) {
            return timeOfDay >= start && timeOfDay < end;
        }

        return timeOfDay >= start || timeOfDay < end;
    }
}
