package com.canoestudio.retrofuturecore.presentation.client;

import com.canoestudio.retrofuturecore.command.InfiniteEffects;
import com.canoestudio.retrofuturecore.presentation.Presentation;

import net.minecraft.client.resources.I18n;
import net.minecraft.potion.PotionEffect;

public final class EffectDurations {

    private EffectDurations() {
    }

    public static String text(String vanilla, PotionEffect effect) {
        if (!InfiniteEffects.isInfinite(effect)) {
            return vanilla;
        }
        return Presentation.isAtLeast("1.19.4") ? I18n.format("effect.duration.infinite") : "**:**";
    }
}
