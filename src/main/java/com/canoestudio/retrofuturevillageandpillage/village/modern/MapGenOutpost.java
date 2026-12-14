package com.canoestudio.retrofuturevillageandpillage.village.modern;

import com.canoestudio.retrofuturecore.structure.ScatteredPlacement;
import com.canoestudio.retrofuturecore.structure.StartRule;
import com.canoestudio.retrofuturecore.structure.StartRules;
import com.canoestudio.retrofuturecore.structure.Structures;
import com.canoestudio.retrofuturecore.terrain.TerrainHeights;

import com.canoestudio.retrofuturevillageandpillage.ModConfig;
import com.canoestudio.retrofuturevillageandpillage.raid.Raids;

import com.canoestudio.retrofuturecore.worldgen.StructurePlacements;

import net.minecraft.init.Biomes;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import net.minecraft.world.biome.Biome;
import net.minecraft.world.gen.structure.MapGenStructure;
import net.minecraft.world.gen.structure.MapGenVillage;
import net.minecraft.world.gen.structure.StructureBoundingBox;
import net.minecraft.world.gen.structure.StructureStart;
import net.minecraftforge.common.BiomeDictionary;

import javax.annotation.Nullable;
import java.util.Arrays;
import java.util.HashSet;
import java.util.Map;
import java.util.Random;
import java.util.Set;
import java.util.WeakHashMap;

public class MapGenOutpost extends MapGenStructure {

    public static final String NAME = "Pillager_Outpost";

    private static final int SEED = 165745296;

    private static final int SEPARATION = 8;

    private static final int VILLAGE_CLEARANCE = 10;

    private static final Set<Biome> VANILLA_BIOMES = new HashSet<Biome>(Arrays.asList(
            Biomes.PLAINS, Biomes.DESERT, Biomes.SAVANNA, Biomes.TAIGA, Biomes.ICE_PLAINS));

    private static final Map<World, MapGenOutpost> BY_WORLD = new WeakHashMap<World, MapGenOutpost>();
    private static final Map<World, Boolean> NONE = new WeakHashMap<World, Boolean>();

    private int spacing = 32;

    @Nullable
    private MapGenModernVillage villages;

    @Nullable
    public static synchronized MapGenOutpost of(World world) {
        // Asked for every monster spawn attempt, so a world without outposts is remembered as such.
        if (NONE.containsKey(world)) {
            return null;
        }
        if (!allowedIn(world)) {
            NONE.put(world, Boolean.TRUE);
            return null;
        }
        MapGenOutpost outposts = BY_WORLD.get(world);
        if (outposts == null) {
            outposts = new MapGenOutpost();
            outposts.world = world;
            outposts.villages = MapGenModernVillage.of(world);
            if (outposts.villages != null) {
                outposts.spacing = outposts.villages.spacing();
            }
            BY_WORLD.put(world, outposts);
        }
        return outposts;
    }

    private static boolean allowedIn(World world) {
        if (world.isRemote || !ModConfig.raids.outposts || !Raids.usingOwnRaids()
                || world.provider.getDimension() != 0 || !world.getWorldInfo().isMapFeaturesEnabled()) {
            return false;
        }
        if (!com.canoestudio.retrofuturecore.worldgen.FlatWorlds.structure(world, Structures.PILLAGER_OUTPOST)) {
            return false;
        }
        return TerrainHeights.forWorld(world) != null;
    }

    @Override
    public String getStructureName() {
        return NAME;
    }

    @Nullable
    @Override
    public BlockPos getNearestStructurePos(World world, BlockPos pos, boolean findUnexplored) {
        this.world = world;
        StartRule rule = rule();
        if (rule != null) {
            net.minecraft.util.math.ChunkPos c = rule.grid().nearest(world.getSeed(), pos, rule.grid().spacing() * 100,
                    p -> startsAt(world, p.x, p.z) && !(findUnexplored && world.isChunkGeneratedAt(p.x, p.z)));
            return c == null ? null : new BlockPos((c.x << 4) + 8, 64, (c.z << 4) + 8);
        }
        return findNearestStructurePosBySpacing(world, this, pos, this.spacing, SEPARATION, SEED, false, 100, findUnexplored);
    }

    @Nullable
    private StartRule rule() {
        return this.world == null ? null : StartRules.of(this.world, Structures.PILLAGER_OUTPOST);
    }

    public int spacing() {
        StartRule rule = rule();
        return rule != null ? rule.grid().spacing() : this.spacing;
    }

    public ScatteredPlacement placement() {
        StartRule rule = rule();
        return rule != null ? rule.grid() : new ScatteredPlacement(this.spacing, SEPARATION, SEED);
    }

    void startsNear(World world, int chunkX, int chunkZ, java.util.function.Consumer<StructureStart> out) {
        this.world = world;
        ScatteredPlacement grid = placement();
        int s = grid.spacing();
        int x0 = chunkX << 4;
        int z0 = chunkZ << 4;
        for (int gx = Math.floorDiv(chunkX - 8, s); gx <= Math.floorDiv(chunkX + 8, s); gx++) {
            for (int gz = Math.floorDiv(chunkZ - 8, s); gz <= Math.floorDiv(chunkZ + 8, s); gz++) {
                net.minecraft.util.math.ChunkPos c = grid.candidate(world.getSeed(), gx * s, gz * s);
                if (Math.abs(c.x - chunkX) > 8 || Math.abs(c.z - chunkZ) > 8 || !canSpawnStructureAtCoords(c.x, c.z)) {
                    continue;
                }
                long k = net.minecraft.util.math.ChunkPos.asLong(c.x, c.z);
                StructureStart start = this.structureMap.get(k);
                if (start == null) {
                    generate(world, c.x, c.z, null);
                    start = this.structureMap.get(k);
                }
                StructureBoundingBox b = start == null ? null : start.getBoundingBox();
                if (b != null && start.isSizeableStructure() && b.maxX >= x0 && b.minX <= x0 + 15 && b.maxZ >= z0
                        && b.minZ <= z0 + 15) {
                    out.accept(start);
                }
            }
        }
    }

    public static int salt() {
        return SEED;
    }

    public boolean startsAt(World world, int chunkX, int chunkZ) {
        if (this.world == null) {
            this.world = world;
        }
        if (!canSpawnStructureAtCoords(chunkX, chunkZ)) {
            return false;
        }
        StructureStart existing = this.structureMap.get(net.minecraft.util.math.ChunkPos.asLong(chunkX, chunkZ));
        return existing == null || existing.isSizeableStructure();
    }

    @Override
    protected boolean canSpawnStructureAtCoords(int chunkX, int chunkZ) {
        StartRule rule = rule();
        if (rule != null) {
            return rule.startAt(chunkX, chunkZ) != null;
        }
        int cellX = Math.floorDiv(chunkX, this.spacing);
        int cellZ = Math.floorDiv(chunkZ, this.spacing);
        Random grid = this.world.setRandomSeed(cellX, cellZ, SEED);
        if (chunkX != cellX * this.spacing + grid.nextInt(this.spacing - SEPARATION)
                || chunkZ != cellZ * this.spacing + grid.nextInt(this.spacing - SEPARATION)) {
            return false;
        }

        // 1.14's own roll on top of the grid, seeded as it seeds it.
        int i = chunkX >> 4;
        int j = chunkZ >> 4;
        Random roll = new Random((long) (i ^ j << 4) ^ this.world.getSeed());
        roll.nextInt();
        if (roll.nextInt(5) != 0) {
            return false;
        }

        // The newest installed version's biome point (Backport Core's table): block (9, 9) in 1.14 and 1.15,
        // the 1:4 cell at (4x + 2, 4z + 2) from 1.16.
        Biome biome = StructurePlacements.biomeAt(this.world.getBiomeProvider(), chunkX, chunkZ);
        if (biome == null || !isOutpostBiome(biome)) {
            return false;
        }

        for (int x = chunkX - VILLAGE_CLEARANCE; x <= chunkX + VILLAGE_CLEARANCE; x++) {
            for (int z = chunkZ - VILLAGE_CLEARANCE; z <= chunkZ + VILLAGE_CLEARANCE; z++) {
                if (villageStartsAt(x, z)) {
                    return false;
                }
            }
        }
        return true;
    }

    static boolean isOutpostBiome(Biome biome) {
        if (VANILLA_BIOMES.contains(biome)) {
            return true;
        }
        ResourceLocation name = biome.getRegistryName();
        if (!ModConfig.raids.outpostsInModdedBiomes || name == null || "minecraft".equals(name.getNamespace())) {
            return false;
        }
        for (BiomeDictionary.Type not : new BiomeDictionary.Type[]{BiomeDictionary.Type.HILLS, BiomeDictionary.Type.MOUNTAIN,
                BiomeDictionary.Type.WATER, BiomeDictionary.Type.BEACH, BiomeDictionary.Type.RIVER, BiomeDictionary.Type.OCEAN}) {
            if (BiomeDictionary.hasType(biome, not)) {
                return false;
            }
        }
        for (BiomeDictionary.Type like : new BiomeDictionary.Type[]{BiomeDictionary.Type.PLAINS, BiomeDictionary.Type.SANDY,
                BiomeDictionary.Type.SAVANNA, BiomeDictionary.Type.CONIFEROUS, BiomeDictionary.Type.SNOWY}) {
            if (BiomeDictionary.hasType(biome, like)) {
                return true;
            }
        }
        return false;
    }

    private boolean villageStartsAt(int chunkX, int chunkZ) {
        // 1.16's PillagerOutpostStructure.isNearVillage asks only the village grid (StructureFeature.VILLAGE's
        // getPotentialFeatureChunk), not the village's biome; 1.14 and 1.15 ask the whole village rule.
        if (StructurePlacements.isAtLeast("1.16")) {
            return MapGenModernVillage.isGridCandidate(this.world, this.villages != null ? this.villages.spacing() : 32, chunkX, chunkZ);
        }
        if (this.villages != null) {
            return this.villages.startsAt(this.world, chunkX, chunkZ);
        }
        // Worlds whose villages this mod does not generate: the village rule of 1.14 and later on 1.12.2's grid.
        return MapGenModernVillage.startsAtModern(this.world, 32, chunkX, chunkZ);
    }

    @Override
    protected StructureStart getStructureStart(int chunkX, int chunkZ) {
        // Where the world generator rules starts, its version's layout random: see MapGenModernVillage.getStructureStart.
        boolean ruled = rule() != null;
        Random random = ruled ? ModernVillageStart.largeFeatureRandom(this.world.getSeed(), chunkX, chunkZ) : this.rand;
        return new OutpostStart(random, chunkX, chunkZ, TerrainHeights.forWorld(this.world), ruled);
    }
}
