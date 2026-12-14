package com.canoestudio.retrofuturecore.command.tick;

import net.minecraft.entity.Entity;
import net.minecraft.entity.player.EntityPlayer;

public class TickRateManager {

    public static final float MIN_TICKRATE = 1.0F;
    public static final long NANOS_PER_SECOND = 1_000_000_000L;
    public static final long NANOS_PER_MILLI = 1_000_000L;

    protected float tickrate = 20.0F;
    protected long nanosecondsPerTick = NANOS_PER_SECOND / 20L;
    protected int frozenTicksToRun;
    protected boolean runGameElements = true;
    protected boolean isFrozen;

    public void setTickRate(float rate) {
        tickrate = Math.max(rate, MIN_TICKRATE);
        nanosecondsPerTick = (long) ((double) NANOS_PER_SECOND / (double) tickrate);
    }

    public float tickrate() {
        return tickrate;
    }

    public float millisecondsPerTick() {
        return (float) nanosecondsPerTick / (float) NANOS_PER_MILLI;
    }

    public long nanosecondsPerTick() {
        return nanosecondsPerTick;
    }

    public boolean runsNormally() {
        return runGameElements;
    }

    public boolean isSteppingForward() {
        return frozenTicksToRun > 0;
    }

    public void setFrozenTicksToRun(int timeout) {
        frozenTicksToRun = timeout;
    }

    public int frozenTicksToRun() {
        return frozenTicksToRun;
    }

    public void setFrozen(boolean state) {
        isFrozen = state;
    }

    public boolean isFrozen() {
        return isFrozen;
    }

    public void tick() {
        runGameElements = !isFrozen || frozenTicksToRun > 0;
        if (frozenTicksToRun > 0) {
            frozenTicksToRun--;
        }
    }

    public boolean isEntityFrozen(Entity entity) {
        return !runsNormally() && !(entity instanceof EntityPlayer) && !hasPlayerPassenger(entity);
    }

    static boolean hasPlayerPassenger(Entity entity) {
        if (!entity.isBeingRidden()) {
            return false;
        }
        for (Entity passenger : entity.getRecursivePassengers()) {
            if (passenger instanceof EntityPlayer) {
                return true;
            }
        }
        return false;
    }

    public void reset() {
        setTickRate(20.0F);
        frozenTicksToRun = 0;
        runGameElements = true;
        isFrozen = false;
    }
}
