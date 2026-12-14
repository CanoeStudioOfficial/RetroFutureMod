package com.canoestudio.retrofuturecore.pose;

public enum Pose {
    STANDING(0.6F, 1.8F, 1.62F),
    FALL_FLYING(0.6F, 0.6F, 0.4F),
    SLEEPING(0.2F, 0.2F, 0.2F),
    SWIMMING(0.6F, 0.6F, 0.4F),
    SPIN_ATTACK(0.6F, 0.6F, 0.4F),
    SNEAKING(0.6F, 1.65F, 1.54F);

    public final float width;
    public final float height;
    public final float eyeHeight;

    Pose(float width, float height, float eyeHeight) {
        this.width = width;
        this.height = height;
        this.eyeHeight = eyeHeight;
    }

    public boolean resized() {
        return this == SWIMMING || this == SPIN_ATTACK;
    }

    static Pose byId(int id) {
        Pose[] all = values();
        return id >= 0 && id < all.length ? all[id] : STANDING;
    }
}
