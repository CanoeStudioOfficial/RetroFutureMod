package com.canoestudio.retrofuturebuzzybees.tweaks;

import com.canoestudio.retrofuturebuzzybees.ModConfig;

import net.minecraft.entity.player.EntityPlayer;

public final class ShoulderParrots {

    private ShoulderParrots() {
    }

    public static boolean ridingDrops(EntityPlayer player) {
        if (Tweaks.on() && ModConfig.tweaks.parrotsWhileRiding) {
            return false;
        }
        return player.isRiding();
    }
}
