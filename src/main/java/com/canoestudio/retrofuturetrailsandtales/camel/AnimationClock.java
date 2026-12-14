package com.canoestudio.retrofuturetrailsandtales.camel;

public final class AnimationClock {

    private static final long STOPPED = Long.MIN_VALUE;
    private long startTick = STOPPED;

    public void start(int tick) {
        this.startTick = tick;
    }

    public void startIfStopped(int tick) {
        if (!isStarted()) {
            start(tick);
        }
    }

    public void animateWhen(boolean condition, int tick) {
        if (condition) {
            startIfStopped(tick);
        } else {
            stop();
        }
    }

    public void stop() {
        this.startTick = STOPPED;
    }

    public boolean isStarted() {
        return this.startTick != STOPPED;
    }

    public long timeInMillis(float ageInTicks) {
        return (long) ((ageInTicks - this.startTick) * 50.0F);
    }
}
