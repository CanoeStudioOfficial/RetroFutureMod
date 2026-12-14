package com.canoestudio.retrofuturebuzzybees.tweaks;

import com.canoestudio.retrofuturebuzzybees.ModConfig;

import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.init.MobEffects;

public final class ElytraStart {

    private ElytraStart() {
    }

    public static boolean on() {
        return Tweaks.on() && ModConfig.tweaks.elytraJump;
    }

    /**
     * The patched read: {@code motionY} is what was read (or what another mod's redirect of that read gave).
     * @return the speed vanilla compares with 0: "falling" for 1.15's rule, the value read when switched off
     */
    public static double fallSpeed(double motionY, EntityPlayerMP player) {
        if (on()) {
            return player.isPotionActive(MobEffects.LEVITATION) ? 1.0D : -1.0D;
        }
        return motionY;
    }

    public static double fallSpeed(EntityPlayerMP player) {
        if (on()) {
            return player.isPotionActive(MobEffects.LEVITATION) ? 1.0D : -1.0D;
        }
        return player.motionY;
    }
}
