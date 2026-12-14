package com.canoestudio.retrofuturetrickytrials.tweaks;

import com.canoestudio.retrofuturetrickytrials.ModConfig;

public final class TweaksHooks {

    private TweaksHooks() {
    }

    public static float blockedStrafeSpeed(float full, float strafing) {
        return ModConfig.tweaks.enabled ? strafing : full;
    }
}
