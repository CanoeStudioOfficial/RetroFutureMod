package com.canoestudio.retrofuturethewildupdate.warden;

public enum WardenPose {
    STANDING, EMERGING, DIGGING, ROARING, SNIFFING;

    static WardenPose byId(int id) {
        WardenPose[] all = values();
        return id >= 0 && id < all.length ? all[id] : STANDING;
    }
}
