package com.canoestudio.retrofuturetrickytrials.api;

import net.minecraft.entity.Entity;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.WorldServer;
import net.minecraftforge.fml.common.eventhandler.Cancelable;
import net.minecraftforge.fml.common.eventhandler.Event;

import javax.annotation.Nullable;

@Cancelable
public class TrialSpawnerMobEvent extends Event {

    private final WorldServer world;
    private final BlockPos spawner;
    private final Entity entity;
    private final boolean ominous;
    @Nullable
    private final String config;

    public TrialSpawnerMobEvent(WorldServer world, BlockPos spawner, Entity entity, boolean ominous, @Nullable String config) {
        this.world = world;
        this.spawner = spawner;
        this.entity = entity;
        this.ominous = ominous;
        this.config = config;
    }

    public WorldServer getWorld() {
        return this.world;
    }

    public BlockPos getSpawnerPos() {
        return this.spawner;
    }

    public Entity getEntity() {
        return this.entity;
    }

    public boolean isOminous() {
        return this.ominous;
    }

    @Nullable
    public String getConfig() {
        return this.config;
    }
}
