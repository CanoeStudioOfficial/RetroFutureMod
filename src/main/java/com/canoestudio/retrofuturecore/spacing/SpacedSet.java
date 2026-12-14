package com.canoestudio.retrofuturecore.spacing;

import com.canoestudio.retrofuturecore.structure.ScatteredPlacement;
import net.minecraft.world.World;
import net.minecraft.world.chunk.IChunkProvider;
import net.minecraft.world.gen.IChunkGenerator;
import net.minecraftforge.fml.common.IWorldGenerator;

import javax.annotation.Nullable;
import java.util.Collections;
import java.util.Random;
import java.util.Set;

public final class SpacedSet {

    @FunctionalInterface
    public interface Builder {
        void build(@Nullable IWorldGenerator generator, Random random, int chunkX, int chunkZ, World world,
                   IChunkGenerator chunkGenerator, IChunkProvider chunkProvider);
    }

    public static final Builder RUN = (generator, random, x, z, world, cg, cp) -> {
        if (generator != null) {
            generator.generate(random, x, z, world, cg, cp);
        }
    };

    public static final String ALL = "#structurespacing:all";

    final String id;
    final ScatteredPlacement grid;
    final float frequency;
    final Set<String> biomes;
    final Set<String> biomesExcluded;
    final Set<Integer> dimensions;
    @Nullable
    final String exclusionSet;
    final int exclusionChunks;
    @Nullable
    final String generatorClass;
    final Builder builder;
    final int offsetX, offsetY, offsetZ;
    final String origin;
    boolean inAll = true;
    boolean everyChunk;
    @Nullable
    java.util.function.Predicate<net.minecraft.world.biome.Biome> biomeTest;
    java.util.List<String> features = java.util.Collections.emptyList();

    SpacedSet(String id, ScatteredPlacement grid, float frequency, Set<String> biomes, Set<String> biomesExcluded,
              Set<Integer> dimensions, @Nullable String exclusionSet, int exclusionChunks, @Nullable String generatorClass,
              Builder builder, int offsetX, int offsetY, int offsetZ, String origin) {
        this.id = id;
        this.grid = grid;
        this.frequency = frequency;
        this.biomes = Collections.unmodifiableSet(biomes);
        this.biomesExcluded = Collections.unmodifiableSet(biomesExcluded);
        this.dimensions = Collections.unmodifiableSet(dimensions);
        this.exclusionSet = exclusionSet;
        this.exclusionChunks = exclusionChunks;
        this.generatorClass = generatorClass;
        this.builder = builder;
        this.offsetX = offsetX;
        this.offsetY = offsetY;
        this.offsetZ = offsetZ;
        this.origin = origin;
    }

    public String id() {
        return this.id;
    }

    public ScatteredPlacement grid() {
        return this.grid;
    }

    public float frequency() {
        return this.frequency;
    }

    public Set<Integer> dimensions() {
        return this.dimensions;
    }

    @Nullable
    public boolean inAll() {
        return this.inAll;
    }

    public String generatorClass() {
        return this.generatorClass;
    }

    boolean covers(SpacedSet other) {
        return this.exclusionSet != null && this.exclusionChunks > 0
                && (ALL.equals(this.exclusionSet) ? this.inAll && other.inAll : this.exclusionSet.equals(other.id));
    }

    boolean coversAll() {
        return ALL.equals(this.exclusionSet) && this.exclusionChunks > 0 && this.inAll;
    }

    SpacedSet with(SpacedSet base) {
        this.inAll = base.inAll;
        this.everyChunk = base.everyChunk;
        this.biomeTest = base.biomeTest;
        if (this.features.isEmpty()) {
            this.features = base.features;
        }
        return this;
    }

    @Override
    public String toString() {
        return this.id + " (spacing " + this.grid.spacing() + ", separation " + this.grid.separation() + ", salt "
                + this.grid.salt() + (this.frequency < 1 ? ", frequency " + this.frequency : "")
                + (this.exclusionSet != null ? ", " + this.exclusionChunks + " chunks from " + this.exclusionSet : "") + ")";
    }
}
