package com.canoestudio.retrofuturecore.command;

import net.minecraft.entity.EntityLivingBase;
import net.minecraft.potion.PotionEffect;

public final class InfiniteEffects {

    public static final int INFINITE = Integer.MAX_VALUE;

    private InfiniteEffects() {
    }

    public static boolean isInfinite(PotionEffect effect) {
        return effect.getDuration() == INFINITE;
    }

    public static boolean tick(PotionEffect effect, EntityLivingBase entity) {
        if (effect.getDuration() != INFINITE) {
            return false;
        }
        if (effect.getPotion().isReady(entity.ticksExisted, effect.getAmplifier())) {
            effect.performEffect(entity);
        }
        return true;
    }

    public static int packetDuration(int capped, PotionEffect effect) {
        return effect.getDuration() == INFINITE ? INFINITE : capped;
    }
}
