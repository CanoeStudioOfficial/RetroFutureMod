package com.canoestudio.retrofuturetrickytrials.api;

import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import net.minecraftforge.fml.common.eventhandler.Event;

/**
 * A trial chamber is placing a trial spawner, after the pack's {@code chambers.json} rules and those added through
 * {@link TrialChambersApi} have had their say. Set other config names (any {@code trial_spawner} file: the jar's, a
 * pack's, or one registered with {@link TrialChambersApi#registerSpawnerConfig}) or other block-entity settings.
 * Fired on {@code MinecraftForge.EVENT_BUS} during world generation: read the world only around {@link #getPos()}.
 */
public class ChamberSpawnerEvent extends Event {

    private final World world;
    private final BlockPos pos;
    private final long chamber;
    private final String template;
    private String normalConfig;
    private String ominousConfig;
    private int targetCooldownLength;
    private int requiredPlayerRange;

    public ChamberSpawnerEvent(World world, BlockPos pos, long chamber, String template, String normalConfig, String ominousConfig,
                               int targetCooldownLength, int requiredPlayerRange) {
        this.world = world;
        this.pos = pos;
        this.chamber = chamber;
        this.template = template;
        this.normalConfig = normalConfig;
        this.ominousConfig = ominousConfig;
        this.targetCooldownLength = targetCooldownLength;
        this.requiredPlayerRange = requiredPlayerRange;
    }

    public World getWorld() {
        return this.world;
    }

    public BlockPos getPos() {
        return this.pos;
    }

    /** @return the chamber's start chunk, packed as {@code ChunkPos.asLong}: the same for every spawner of one chamber */
    public long getChamber() {
        return this.chamber;
    }

    /** @return the normal config the chamber's template named, before any rule: {@code minecraft:trial_chamber/melee/zombie/normal} */
    public String getTemplateConfig() {
        return this.template;
    }

    public String getNormalConfig() {
        return this.normalConfig;
    }

    public void setNormalConfig(String normalConfig) {
        this.normalConfig = normalConfig;
    }

    public String getOminousConfig() {
        return this.ominousConfig;
    }

    public void setOminousConfig(String ominousConfig) {
        this.ominousConfig = ominousConfig;
    }

    /** @return ticks the spawner rests after a trial; 36000 (30 minutes) in vanilla */
    public int getTargetCooldownLength() {
        return this.targetCooldownLength;
    }

    public void setTargetCooldownLength(int ticks) {
        this.targetCooldownLength = Math.max(0, ticks);
    }

    /** @return blocks within which the spawner sees players; 14 in vanilla, 1 to 128 */
    public int getRequiredPlayerRange() {
        return this.requiredPlayerRange;
    }

    public void setRequiredPlayerRange(int blocks) {
        this.requiredPlayerRange = Math.max(1, Math.min(128, blocks));
    }
}
