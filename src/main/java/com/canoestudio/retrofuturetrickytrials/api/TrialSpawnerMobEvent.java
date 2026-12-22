package com.canoestudio.retrofuturetrickytrials.api;

import net.minecraft.entity.Entity;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.WorldServer;
import net.minecraftforge.fml.common.eventhandler.Cancelable;
import net.minecraftforge.fml.common.eventhandler.Event;

import javax.annotation.Nullable;

/**
 * A trial spawner is about to add a mob to the world: made from its config, positioned, finalized and wearing its
 * equipment table's gear. Change the mob as you like; cancel to spawn nothing this time (the spawner tries again on its
 * next spawn tick, as when a spot is blocked). Fired on {@code MinecraftForge.EVENT_BUS}, server side.
 */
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

    /** @return the mob, not yet in the world */
    public Entity getEntity() {
        return this.entity;
    }

    /** @return true when the spawner is ominous (its ominous config is the one spawning) */
    public boolean isOminous() {
        return this.ominous;
    }

    /** @return the name of the config spawning, such as {@code minecraft:trial_chamber/melee/zombie/normal}; null for an inline one */
    @Nullable
    public String getConfig() {
        return this.config;
    }
}
