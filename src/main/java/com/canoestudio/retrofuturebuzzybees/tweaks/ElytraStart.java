package com.canoestudio.retrofuturebuzzybees.tweaks;

import com.canoestudio.retrofuturebuzzybees.ModConfig;

import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.init.MobEffects;

/**
 * Called from the patched {@code NetHandlerPlayServer.processEntityAction} (patch P3,
 * {@code asm/ElytraStartTransformer}) in place of its {@code player.motionY} read, the "falling" half of
 * 1.12.2's start-gliding test. 1.15's {@code tryToStartFallFlying} asks only that the player is off the
 * ground, not already gliding, not in water and without Levitation; the rest of the test is vanilla's own.
 * The client half (sending the request while rising) is {@code tweaks.client.ElytraClient}.
 */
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

    /** @return the speed vanilla compares with 0: "falling" for 1.15's rule, the real one when switched off */
    public static double fallSpeed(EntityPlayerMP player) {
        if (on()) {
            return player.isPotionActive(MobEffects.LEVITATION) ? 1.0D : -1.0D;
        }
        return player.motionY;
    }
}
