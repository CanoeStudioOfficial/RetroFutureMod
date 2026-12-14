package com.canoestudio.retrofutureupdateaquatic.swim;

import com.canoestudio.retrofuturecore.pose.PoseRules;
import com.canoestudio.retrofutureupdateaquatic.trident.Riptide;
import com.canoestudio.retrofutureupdateaquatic.trident.TridentContent;

import net.minecraft.entity.player.EntityPlayer;

public final class SwimRules implements PoseRules {

    @Override
    public boolean enabled() {
        return SwimContent.swimmingOn();
    }

    @Override
    public boolean isSpinAttacking(EntityPlayer player) {
        return TridentContent.trident() != null && Riptide.isSpinning(player);
    }
}
