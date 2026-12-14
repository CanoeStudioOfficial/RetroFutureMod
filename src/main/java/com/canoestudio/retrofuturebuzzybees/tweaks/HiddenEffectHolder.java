package com.canoestudio.retrofuturebuzzybees.tweaks;

import net.minecraft.potion.PotionEffect;

import javax.annotation.Nullable;

public interface HiddenEffectHolder {

    @Nullable
    PotionEffect retrofuturebuzzybees$hidden();

    void retrofuturebuzzybees$setHidden(@Nullable PotionEffect hidden);

    void retrofuturebuzzybees$set(int duration, int amplifier, boolean ambient, boolean particles);

    void retrofuturebuzzybees$setDuration(int duration);
}
