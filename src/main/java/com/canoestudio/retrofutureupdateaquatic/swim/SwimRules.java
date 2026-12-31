package com.canoestudio.retrofutureupdateaquatic.swim;

import com.canoestudio.retrofuturecore.pose.PoseRules;
import com.canoestudio.retrofutureupdateaquatic.trident.Riptide;
import com.canoestudio.retrofutureupdateaquatic.trident.TridentContent;

import net.minecraft.entity.player.EntityPlayer;

/**
 * This mod's own pose rule for RetroFutureCore's pose engine: Riptide's spin. Swimming itself (1.13's swimming state,
 * the movement in water and the sprint rules) is RetroFutureCore's rule since its 1.6.0 ({@code PoseRules.enableSwimming},
 * {@code pose.Swimming}), and crawling is Core's too ({@code PoseRules.enableCrawling}); {@link SwimContent} switches
 * both on with this mod's settings.
 */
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
