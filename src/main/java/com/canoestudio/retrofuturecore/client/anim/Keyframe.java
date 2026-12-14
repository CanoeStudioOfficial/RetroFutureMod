package com.canoestudio.retrofuturecore.client.anim;

public final class Keyframe {

    public final float timestamp;
    public final Vec3f preTarget;
    public final Vec3f postTarget;
    public final AnimationChannel.Interpolation interpolation;

    public Keyframe(float timestamp, Vec3f target, AnimationChannel.Interpolation interpolation) {
        this.timestamp = timestamp;
        this.preTarget = target;
        this.postTarget = target;
        this.interpolation = interpolation;
    }
}
