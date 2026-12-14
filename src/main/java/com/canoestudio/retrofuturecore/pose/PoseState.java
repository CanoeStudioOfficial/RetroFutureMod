package com.canoestudio.retrofuturecore.pose;

final class PoseState {

    Pose pose = Pose.STANDING;
    boolean resized;
    boolean crawlKey;

    float swim;
    float prevSwim;

    void tickSwim() {
        this.prevSwim = this.swim;
        this.swim = this.pose == Pose.SWIMMING ? Math.min(1.0F, this.swim + 0.09F) : Math.max(0.0F, this.swim - 0.09F);
    }

    float swim(float partialTicks) {
        return this.prevSwim + (this.swim - this.prevSwim) * partialTicks;
    }
}
