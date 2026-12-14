package com.canoestudio.retrofuturetrickytrials.api;

import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import net.minecraftforge.fml.common.eventhandler.Event;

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

    public long getChamber() {
        return this.chamber;
    }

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

    public int getTargetCooldownLength() {
        return this.targetCooldownLength;
    }

    public void setTargetCooldownLength(int ticks) {
        this.targetCooldownLength = Math.max(0, ticks);
    }

    public int getRequiredPlayerRange() {
        return this.requiredPlayerRange;
    }

    public void setRequiredPlayerRange(int blocks) {
        this.requiredPlayerRange = Math.max(1, Math.min(128, blocks));
    }
}
