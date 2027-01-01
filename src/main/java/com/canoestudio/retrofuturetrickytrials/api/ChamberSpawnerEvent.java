package com.canoestudio.retrofuturetrickytrials.api;

import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;

/**
 * @deprecated use {@link com.canoestudio.retrofuturecore.api.trial.ChamberSpawnerEvent}; kept as a subclass so
 * listeners registered for either class receive it.
 */
@Deprecated
public class ChamberSpawnerEvent extends com.canoestudio.retrofuturecore.api.trial.ChamberSpawnerEvent {

    public ChamberSpawnerEvent(World world, BlockPos pos, long chamber, String template, String normalConfig, String ominousConfig,
                               int targetCooldownLength, int requiredPlayerRange) {
        super(world, pos, chamber, template, normalConfig, ominousConfig, targetCooldownLength, requiredPlayerRange);
    }
}
