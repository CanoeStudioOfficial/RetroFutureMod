package com.canoestudio.retrofuturecore.structure;

import net.minecraft.util.Mirror;
import net.minecraft.util.Rotation;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.gen.structure.StructureBoundingBox;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.function.IntBinaryOperator;

public final class TemplatePlacement {

    Rotation rotation = Rotation.NONE;
    Mirror mirror = Mirror.NONE;
    BlockPos pivot = BlockPos.ORIGIN;
    float integrity = 1.0F;
    long seed;
    @Nullable
    StructureBoundingBox clip;
    boolean ignoreAir;
    boolean keepWater = true;
    boolean entities = true;
    boolean finalizeEntities;
    boolean keepJigsaws;
    @Nullable
    IntBinaryOperator surface;
    int surfaceOffset;
    int palette = -1;
    int flags = 2;
    final List<TemplateProcessor> processors = new ArrayList<TemplateProcessor>();

    public static TemplatePlacement of(Rotation rotation, Mirror mirror) {
        return new TemplatePlacement().rotation(rotation).mirror(mirror);
    }

    public TemplatePlacement rotation(Rotation rotation) {
        this.rotation = rotation;
        return this;
    }

    public TemplatePlacement mirror(Mirror mirror) {
        this.mirror = mirror;
        return this;
    }

    public TemplatePlacement pivot(BlockPos pivot) {
        this.pivot = pivot;
        return this;
    }

    public TemplatePlacement integrity(float integrity) {
        this.integrity = integrity;
        return this;
    }

    public TemplatePlacement seed(long seed) {
        this.seed = seed;
        return this;
    }

    public TemplatePlacement clip(@Nullable StructureBoundingBox clip) {
        this.clip = clip;
        return this;
    }

    public TemplatePlacement ignoreAir(boolean ignoreAir) {
        this.ignoreAir = ignoreAir;
        return this;
    }

    public TemplatePlacement keepWater(boolean keepWater) {
        this.keepWater = keepWater;
        return this;
    }

    public TemplatePlacement entities(boolean entities) {
        this.entities = entities;
        return this;
    }

    public TemplatePlacement finalizeEntities(boolean finalizeEntities) {
        this.finalizeEntities = finalizeEntities;
        return this;
    }

    public TemplatePlacement keepJigsaws(boolean keepJigsaws) {
        this.keepJigsaws = keepJigsaws;
        return this;
    }

    public TemplatePlacement followTerrain(@Nullable IntBinaryOperator surface, int offset) {
        this.surface = surface;
        this.surfaceOffset = offset;
        return this;
    }

    public TemplatePlacement palette(int palette) {
        this.palette = palette;
        return this;
    }

    public TemplatePlacement flags(int flags) {
        this.flags = flags;
        return this;
    }

    public TemplatePlacement processor(TemplateProcessor processor) {
        this.processors.add(processor);
        return this;
    }

    public Rotation rotation() {
        return this.rotation;
    }

    public Mirror mirror() {
        return this.mirror;
    }

    public BlockPos pivot() {
        return this.pivot;
    }

    public float integrity() {
        return this.integrity;
    }

    public long seed() {
        return this.seed;
    }

    @Nullable
    public StructureBoundingBox clip() {
        return this.clip;
    }

    public List<TemplateProcessor> processors() {
        return Collections.unmodifiableList(this.processors);
    }

    public TemplatePlacement copy() {
        TemplatePlacement out = new TemplatePlacement();
        out.rotation = this.rotation;
        out.mirror = this.mirror;
        out.pivot = this.pivot;
        out.integrity = this.integrity;
        out.seed = this.seed;
        out.clip = this.clip;
        out.ignoreAir = this.ignoreAir;
        out.keepWater = this.keepWater;
        out.entities = this.entities;
        out.finalizeEntities = this.finalizeEntities;
        out.keepJigsaws = this.keepJigsaws;
        out.surface = this.surface;
        out.surfaceOffset = this.surfaceOffset;
        out.palette = this.palette;
        out.flags = this.flags;
        out.processors.addAll(this.processors);
        return out;
    }
}
