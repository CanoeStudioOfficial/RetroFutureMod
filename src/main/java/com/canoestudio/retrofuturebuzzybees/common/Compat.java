package com.canoestudio.retrofuturebuzzybees.common;

import com.canoestudio.retrofuturecore.ownership.BlockOwnership;
import com.canoestudio.retrofuturebuzzybees.RetroFutureBuzzyBees;
import com.canoestudio.retrofuturebuzzybees.ModConfig;

public final class Compat {

    private Compat() {
    }

    public static void preInit() {
        // Rule 1: these blocks first shipped in 1.15, so this mod owns them. They stay ours even when
        // their stream is switched off (nobody else registers them then).
        BlockOwnership.declare(RetroFutureBuzzyBees.MOD_ID, "bee_nest", "beehive", "honey_block", "honeycomb_block");
        BlockOwnership.provides(RetroFutureBuzzyBees.MOD_ID, () -> ModConfig.honey.enabled || ModConfig.bees.enabled);
    }
}
