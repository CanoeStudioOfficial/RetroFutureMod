package com.canoestudio.retrofuturecore.worldgen;

import com.canoestudio.retrofuturecore.RetroFutureCore;
import com.canoestudio.retrofuturecore.structure.CutTrees;
import com.canoestudio.retrofuturecore.structure.ScatteredPlacement;

import net.minecraft.init.Biomes;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.ChunkPos;
import net.minecraft.world.World;
import net.minecraft.world.biome.Biome;
import net.minecraft.world.gen.structure.MapGenScatteredFeature;
import net.minecraft.world.gen.structure.StructureStart;
import net.minecraftforge.fml.relauncher.ReflectionHelper;

import javax.annotation.Nullable;
import java.lang.reflect.Field;

public final class ModernTemples extends MapGenScatteredFeature {

    static final String[] KINDS = {StructurePlacements.DESERT_PYRAMID, StructurePlacements.IGLOO,
            StructurePlacements.JUNGLE_PYRAMID, StructurePlacements.SWAMP_HUT};
    private static final int[] SALTS = {14357617, 14357618, 14357619, 14357620};

    private static final Field SPACING = ReflectionHelper.findField(MapGenScatteredFeature.class,
            "maxDistanceBetweenScatteredFeatures", "field_82669_g");

    private final ScatteredPlacement[] grids = new ScatteredPlacement[KINDS.length];

    public ModernTemples(MapGenScatteredFeature replaced) {
        int spacing = 32;
        try {
            spacing = SPACING.getInt(replaced);
        } catch (IllegalAccessException e) {
            RetroFutureCore.LOGGER.warn("Temples: could not read the temple spacing; using 32", e);
        }
        for (int i = 0; i < KINDS.length; i++) {
            this.grids[i] = StructurePlacements.placement(KINDS[i], new ScatteredPlacement(spacing, 8, SALTS[i]));
        }
    }

    static int templeOf(@Nullable Biome biome) {
        if (biome == null) {
            return -1;
        }
        if (biome == Biomes.DESERT || biome == Biomes.DESERT_HILLS || StructurePlacements.isExtraBiome(KINDS[0], biome)) {
            return 0;
        }
        if (biome == Biomes.ICE_PLAINS || biome == Biomes.COLD_TAIGA || StructurePlacements.isExtraBiome(KINDS[1], biome)) {
            return 1;
        }
        if (biome == Biomes.JUNGLE || biome == Biomes.JUNGLE_HILLS || StructurePlacements.isExtraBiome(KINDS[2], biome)) {
            return 2;
        }
        if (biome == Biomes.SWAMPLAND || StructurePlacements.isExtraBiome(KINDS[3], biome)) {
            return 3;
        }
        return -1;
    }

    @Override
    public synchronized boolean generateStructure(World world, java.util.Random random, ChunkPos chunk) {
        boolean placed = super.generateStructure(world, random, chunk);
        if (placed) {
            CutTrees.afterBuilding(world, this.structureMap.values(), chunk.x, chunk.z);
        }
        return placed;
    }

    @Override
    protected boolean canSpawnStructureAtCoords(int chunkX, int chunkZ) {
        return kindAt(this.world, chunkX, chunkZ) >= 0;
    }

    public int kindAt(World world, int chunkX, int chunkZ) {
        int biomeKind = -2;
        long seed = world.getSeed();
        for (int i = 0; i < KINDS.length; i++) {
            if (this.grids[i].isCandidate(seed, chunkX, chunkZ)) {
                if (biomeKind == -2) {
                    biomeKind = templeOf(StructurePlacements.biomeAt(world, chunkX, chunkZ));
                }
                if (biomeKind == i) {
                    return i;
                }
            }
        }
        return -1;
    }

    @Override
    protected StructureStart getStructureStart(int chunkX, int chunkZ) {
        Biome biome = StructurePlacements.biomeAt(this.world, chunkX, chunkZ);
        int kind = templeOf(biome);
        Biome as = kind == 0 ? Biomes.DESERT : kind == 1 ? Biomes.ICE_PLAINS : kind == 2 ? Biomes.JUNGLE : kind == 3 ? Biomes.SWAMPLAND : biome;
        return new MapGenScatteredFeature.Start(this.world, this.rand, chunkX, chunkZ, as);
    }

    private static final String[] IDS = {"minecraft:desert_pyramid", "minecraft:igloo", "minecraft:jungle_pyramid",
            "minecraft:swamp_hut"};

    private static final ThreadLocal<ModernTemples[]> PROBE = new ThreadLocal<ModernTemples[]>();

    public static String[] ids() {
        return IDS.clone();
    }

    public ScatteredPlacement grid(int kind) {
        return this.grids[kind];
    }

    @javax.annotation.Nullable
    public static ModernTemples of(World world) {
        ModernTemples[] box = new ModernTemples[1];
        PROBE.set(box);
        try {
            world.findNearestStructure("Temple", BlockPos.ORIGIN, false);
        } finally {
            PROBE.remove();
        }
        return box[0];
    }

    @Override
    public BlockPos getNearestStructurePos(World world, BlockPos pos, boolean findUnexplored) {
        this.world = world;
        ModernTemples[] probe = PROBE.get();
        if (probe != null) {
            probe[0] = this;
            return null;
        }
        BlockPos best = null;
        for (int i = 0; i < KINDS.length; i++) {
            final int kind = i;
            ChunkPos found = this.grids[i].nearest(world.getSeed(), pos, this.grids[i].spacing() * 100,
                    c -> templeOf(StructurePlacements.biomeAt(world, c.x, c.z)) == kind);
            if (found != null) {
                BlockPos p = new BlockPos((found.x << 4) + 8, 64, (found.z << 4) + 8);
                if (best == null || p.distanceSq(pos) < best.distanceSq(pos)) {
                    best = p;
                }
            }
        }
        return best;
    }
}
