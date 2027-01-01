package com.canoestudio.retrofuturetrickytrials.api;

import net.minecraft.entity.Entity;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.WorldServer;

import javax.annotation.Nullable;

/**
 * @deprecated use {@link com.canoestudio.retrofuturecore.api.trial.TrialSpawnerMobEvent}; kept as a subclass so
 * listeners registered for either class receive it.
 */
@Deprecated
public class TrialSpawnerMobEvent extends com.canoestudio.retrofuturecore.api.trial.TrialSpawnerMobEvent {

    public TrialSpawnerMobEvent(WorldServer world, BlockPos spawner, Entity entity, boolean ominous, @Nullable String config) {
        super(world, spawner, entity, ominous, config);
    }
}
