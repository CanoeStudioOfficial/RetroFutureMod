package com.canoestudio.retrofuturethewildupdate.frog;

public final class AnimationClock {

    private static final long STOPPED = Long.MAX_VALUE;

    private long lastTime = STOPPED;
    private long accumulatedTime;

    public void start(int tick) {
        this.lastTime = tick * 1000L / 20L;
        this.accumulatedTime = 0L;
    }

    public void startIfStopped(int tick) {
        if (!isStarted()) {
            start(tick);
        }
    }

    public void stop() {
        this.lastTime = STOPPED;
    }

    public void updateTime(float ageInTicks, float speed) {
        if (isStarted()) {
            long now = (long) Math.floor(ageInTicks * 1000.0F / 20.0F);
            this.accumulatedTime += (long) ((now - this.lastTime) * speed);
            this.lastTime = now;
        }
    }

    public long accumulatedTime() {
        return this.accumulatedTime;
    }

    public boolean isStarted() {
        return this.lastTime != STOPPED;
    }
}
