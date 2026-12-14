package com.canoestudio.retrofuturetrailsandtales.armadillo;

public final class AnimationClock {

    private static final float STOPPED = Float.NEGATIVE_INFINITY;
    private float startTick = STOPPED;

    public void start(int tick) {
        this.startTick = tick;
    }

    public void startIfStopped(int tick) {
        if (!isStarted()) {
            start(tick);
        }
    }

    public void stop() {
        this.startTick = STOPPED;
    }

    public boolean isStarted() {
        return this.startTick != STOPPED;
    }

    public void fastForward(int ticks, float speed) {
        if (isStarted()) {
            this.startTick -= ticks * speed;
        }
    }

    public long timeInMillis(float ageInTicks) {
        return (long) ((ageInTicks - this.startTick) * 50.0F);
    }
}
