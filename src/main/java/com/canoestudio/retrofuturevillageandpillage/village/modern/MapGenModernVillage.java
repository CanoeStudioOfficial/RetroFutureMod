package com.canoestudio.retrofuturevillageandpillage.village.modern;

import com.canoestudio.retrofuturecore.structure.ScatteredPlacement;
import com.canoestudio.retrofuturecore.structure.StartRule;
import com.canoestudio.retrofuturecore.structure.StartRules;
import com.canoestudio.retrofuturecore.structure.StructureGenerators;
import com.canoestudio.retrofuturecore.structure.Structures;
import com.canoestudio.retrofuturecore.structure.TerrainAdaptation;
import com.canoestudio.retrofuturecore.terrain.TerrainHeights;
import com.canoestudio.retrofuturecore.terrain.WorldHeights;
import com.canoestudio.retrofuturecore.terrain.OtgTerrain;
import com.canoestudio.retrofuturecore.terrain.FlatTerrain;
import com.canoestudio.retrofuturecore.terrain.BopTerrain;
import com.canoestudio.retrofuturecore.terrain.RtgTerrain;

import com.canoestudio.retrofuturevillageandpillage.ModConfig;
import com.canoestudio.retrofuturevillageandpillage.RetroFutureVillageAndPillage;

import net.minecraft.init.Biomes;
import net.minecraft.world.gen.structure.MapGenStructureIO;
import net.minecraft.world.gen.structure.MapGenVillage;
import net.minecraft.world.gen.structure.StructureStart;
import net.minecraftforge.common.BiomeManager;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.terraingen.InitMapGenEvent;
import net.minecraftforge.fml.common.eventhandler.EventPriority;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.relauncher.ReflectionHelper;

import java.lang.reflect.Field;

/**
 * The overworld's village generator, building 1.14 villages.
 *
 * <h2>How it gets in</h2>
 * Forge's {@link InitMapGenEvent} hands every mod the village generator as the overworld generator
 * is built, and lets it substitute its own. The substitute has to be a {@link MapGenVillage}, which
 * this is - placement, spacing, {@code /locate}, the "is this chunk a village" test the lake
 * generator asks, and the saved structure data all keep working through the parent class, so only
 * what a village <em>is</em> changes. Only vanilla's own generator is replaced; a mod that already
 * substituted its own keeps it.
 *
 * <p>Village spacing is copied from the generator being replaced, so a superflat preset's village
 * settings still apply.
 *
 * <p>A world generator that builds its structure generators without Forge's event offers its village generator
 * through RetroFutureCore's {@code StructureGenerators} instead (Caves &amp; Cliffs Backport's 1.18 terrain), and this
 * takes its place there too. Where that generator rules where villages start ({@code StartRules}: 1.18.2's village
 * set, its biome checks and the type each start is), the start check, the nearest search, {@code /locate} and the
 * village's type follow it, and the 1.18 terrain is shaped around the houses (1.18's beard_thin, through
 * {@code TerrainAdaptation}).
 */
public class MapGenModernVillage extends MapGenVillage implements com.canoestudio.retrofuturecore.structure.StructureSteps.Finisher {

    private static boolean registered;

    /** The generators standing in for a world generator's own (Caves &amp; Cliffs Backport's), by world. */
    private static final java.util.Map<net.minecraft.world.World, MapGenModernVillage> STAND_INS =
            java.util.Collections.synchronizedMap(new java.util.WeakHashMap<net.minecraft.world.World, MapGenModernVillage>());

    /** 1.12.2's village spacing in chunks, as copied from the generator replaced. */
    private int spacing = 32;

    /**
     * Open Terrain Generator's own village generator, when this stands in for it: villages go only
     * where its biome configs allow, of the kind they name, and fall back to it where 1.14 villages
     * cannot be laid out. Null in every other world.
     */
    @javax.annotation.Nullable
    private net.minecraft.world.gen.structure.MapGenStructure otg;
    @javax.annotation.Nullable
    private java.util.List<net.minecraft.world.biome.Biome> otgBiomes;
    private final java.util.Map<net.minecraft.world.biome.Biome, ModernVillageStart.Type> otgTypes =
            new java.util.HashMap<net.minecraft.world.biome.Biome, ModernVillageStart.Type>();

    static final String OTG_VILLAGES = "com.pg85.otg.forge.generator.structure.OTGVillageGen";

    private MapGenModernVillage() {
    }

    /**
     * Stands in for Open Terrain Generator's village generator, keeping its spacing, its biomes and
     * the village kind each biome config names.
     */
    @SuppressWarnings("unchecked")
    static MapGenModernVillage forOtg(net.minecraft.world.gen.structure.MapGenStructure otg) throws ReflectiveOperationException {
        MapGenModernVillage village = new MapGenModernVillage();
        Class<?> type = otg.getClass();
        Field distance = type.getDeclaredField("distance");
        distance.setAccessible(true);
        int spacing = distance.getInt(otg);
        Field mine = ReflectionHelper.findField(MapGenVillage.class, "distance", "field_82665_g");
        mine.setAccessible(true);
        mine.setInt(village, spacing);
        village.spacing = Math.max(9, spacing);
        village.otg = otg;
        village.otgBiomes = (java.util.List<net.minecraft.world.biome.Biome>) type.getField("villageSpawnBiomes").get(otg);

        Field worldField = type.getSuperclass().getDeclaredField("forgeWorld");
        worldField.setAccessible(true);
        Object forgeWorld = worldField.get(otg);
        Object configs = forgeWorld.getClass().getMethod("getConfigs").invoke(forgeWorld);
        Object[] biomes = (Object[]) configs.getClass().getMethod("getBiomeArrayByOTGId").invoke(configs);
        for (Object biome : biomes) {
            if (biome == null) {
                continue;
            }
            Object config = biome.getClass().getMethod("getBiomeConfig").invoke(biome);
            Object kind = config.getClass().getField("villageType").get(config);
            net.minecraft.world.biome.Biome handle =
                    (net.minecraft.world.biome.Biome) biome.getClass().getMethod("getHandle").invoke(biome);
            ModernVillageStart.Type mapped = ModernVillageStart.Type.ofOtg(String.valueOf(kind), handle);
            if (mapped != null && handle != null) {
                village.otgTypes.put(handle, mapped);
            }
        }
        RetroFutureVillageAndPillage.LOGGER.info("Standing in for Open Terrain Generator's villages: every {} chunks, {} village "
                + "biomes.", village.spacing, village.otgTypes.size());
        return village;
    }

    /** @return the 1.14 village kind for a village starting in this biome */
    ModernVillageStart.Type typeAt(net.minecraft.world.biome.Biome biome) {
        ModernVillageStart.Type type = this.otgTypes.get(biome);
        return type != null ? type : ModernVillageStart.Type.of(biome);
    }

    /**
     * 1.14's {@code VillageFeature.isFeatureChunk}: the region's candidate chunk on 1.12.2's grid (which is
     * 1.14's: spacing 32, separation 8, salt 10387312), whose biome at the newest installed version's point
     * (RetroFutureCore's placement table: the block biome at (9, 9) to 1.15, the 1:4 cell at (4x + 2, 4z + 2) from
     * 1.16) is a village biome. 1.12.2 reads the 1:4 cell at (8, 8) instead, which moves villages near biome
     * edges off the seed maps. With OTG, its own biome list and 1.12.2's point.
     */
    @Override
    protected boolean canSpawnStructureAtCoords(int chunkX, int chunkZ) {
        StartRule rule = rule();
        if (rule != null) {
            return rule.startAt(chunkX, chunkZ) != null;
        }
        if (this.otgBiomes == null) {
            return startsAtModern(this.world, this.spacing, chunkX, chunkZ);
        }
        int cellX = Math.floorDiv(chunkX, this.spacing);
        int cellZ = Math.floorDiv(chunkZ, this.spacing);
        java.util.Random random = this.world.setRandomSeed(cellX, cellZ, 10387312);
        int x = cellX * this.spacing + random.nextInt(this.spacing - 8);
        int z = cellZ * this.spacing + random.nextInt(this.spacing - 8);
        return chunkX == x && chunkZ == z
                && this.world.getBiomeProvider().areBiomesViable(chunkX * 16 + 8, chunkZ * 16 + 8, 0, this.otgBiomes);
    }

    /**
     * The village start rule of 1.14 and later, on the vanilla village biomes (Forge's list, with this mod's
     * snowy tundra): the grid candidate, and the biome at the newest installed version's point.
     */
    static boolean startsAtModern(net.minecraft.world.World world, int spacing, int chunkX, int chunkZ) {
        if (!isGridCandidate(world, spacing, chunkX, chunkZ)) {
            return false;
        }
        net.minecraft.world.biome.Biome biome = com.canoestudio.retrofuturecore.worldgen.StructurePlacements.biomeAt(
                world.getBiomeProvider(), chunkX, chunkZ);
        return biome != null && MapGenVillage.VILLAGE_SPAWN_BIOMES.contains(biome);
    }

    /** @return true if the chunk is its region's candidate on the village grid (spacing, 8 apart, salt 10387312) */
    static boolean isGridCandidate(net.minecraft.world.World world, int spacing, int chunkX, int chunkZ) {
        int cellX = Math.floorDiv(chunkX, spacing);
        int cellZ = Math.floorDiv(chunkZ, spacing);
        java.util.Random random = world.setRandomSeed(cellX, cellZ, 10387312);
        return chunkX == cellX * spacing + random.nextInt(spacing - 8) && chunkZ == cellZ * spacing + random.nextInt(spacing - 8);
    }

    /**
     * @return true if a village starts in this chunk - what 1.14's outposts ask of every chunk within
     *         ten of their own, to stay out of villages
     */
    public boolean startsAt(net.minecraft.world.World world, int chunkX, int chunkZ) {
        if (this.world == null) {
            this.world = world;
        }
        return canSpawnStructureAtCoords(chunkX, chunkZ);
    }

    /** @return the village grid spacing, in chunks (the world generator's, where it rules villages) */
    public int spacing() {
        StartRule rule = rule();
        return rule != null ? rule.grid().spacing() : this.spacing;
    }

    /** @return the grid villages start on in this world: 1.14's (this generator's spacing), or the world generator's */
    public ScatteredPlacement placement() {
        StartRule rule = rule();
        return rule != null ? rule.grid() : new ScatteredPlacement(this.spacing, 8, 10387312);
    }

    /** @return {@link #placement()} in this world */
    public ScatteredPlacement placement(net.minecraft.world.World world) {
        if (this.world == null) {
            this.world = world;
        }
        return placement();
    }

    /**
     * The world generator's rule for where villages start, where it has one (Caves &amp; Cliffs Backport's 1.18
     * terrain, through RetroFutureCore's {@code StartRules}: 1.18.2's villages), or null for 1.14's.
     */
    @javax.annotation.Nullable
    private StartRule rule() {
        return this.world == null || this.otg != null ? null : StartRules.of(this.world, Structures.VILLAGE);
    }

    /** @return the type the world generator's rule names for a start ("village_desert"), or null for none */
    @javax.annotation.Nullable
    private static ModernVillageStart.Type ruledType(StartRule rule, int chunkX, int chunkZ) {
        String id = rule.startAt(chunkX, chunkZ);
        if (id == null || !id.startsWith("village_")) {
            return null;
        }
        try {
            return ModernVillageStart.Type.valueOf(id.substring("village_".length()).toUpperCase(java.util.Locale.ROOT));
        } catch (IllegalArgumentException e) {
            return ModernVillageStart.Type.PLAINS;
        }
    }

    @Override
    public net.minecraft.util.math.BlockPos getNearestStructurePos(net.minecraft.world.World world,
                                                                   net.minecraft.util.math.BlockPos pos, boolean findUnexplored) {
        this.world = world;
        StartRule rule = rule();
        if (rule != null) {
            net.minecraft.util.math.ChunkPos c = rule.grid().nearest(world.getSeed(), pos, rule.grid().spacing() * 100,
                    p -> startTypeAt(world, p.x, p.z) != null && !(findUnexplored && world.isChunkGeneratedAt(p.x, p.z)));
            return c == null ? null : new net.minecraft.util.math.BlockPos((c.x << 4) + 8, 64, (c.z << 4) + 8);
        }
        return super.getNearestStructurePos(world, pos, findUnexplored);
    }

    /**
     * Every village whose box (grown by 12 blocks, 1.18's adapt_noise box) reaches a chunk, laid out first if it was
     * not, for RetroFutureCore's {@code TerrainAdaptation}: a 1.18 generator shapes its terrain around the houses
     * before the chunk exists. The layout reads only {@code TerrainHeights}, so laying it out early changes nothing.
     * Loads and generates nothing.
     */
    void startsNear(net.minecraft.world.World world, int chunkX, int chunkZ,
                    java.util.function.Consumer<StructureStart> out) {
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
                net.minecraft.world.gen.structure.StructureBoundingBox b = start == null ? null : start.getBoundingBox();
                if (b != null && start.isSizeableStructure() && b.maxX + 12 >= x0 && b.minX - 12 <= x0 + 15
                        && b.maxZ + 12 >= z0 && b.minZ - 12 <= z0 + 15) {
                    out.accept(start);
                }
            }
        }
    }

    /** OTG saves its villages as "OTGVillage"; keeping the name keeps the villages already there. */
    @Override
    public String getStructureName() {
        return this.otg != null ? this.otg.getStructureName() : super.getStructureName();
    }

    public MapGenModernVillage(MapGenVillage replaced) {
        copy(replaced, "size", "field_75054_f");
        copy(replaced, "distance", "field_82665_g");
        copy(replaced, "minTownSeparation", "field_82666_h");
        try {
            Field field = ReflectionHelper.findField(MapGenVillage.class, "distance", "field_82665_g");
            field.setAccessible(true);
            this.spacing = Math.max(9, field.getInt(this));
        } catch (Exception e) {
            this.spacing = 32;
        }
    }

    /**
     * The 1.14 village type that starts in a chunk, for RetroFutureCore's {@code /locate structure}: the start rule
     * ({@link #canSpawnStructureAtCoords}) and the type {@link #getStructureStart} gives it, from the biome at
     * block (9, 9). Villages not yet generated are found too, since the seed and the biome decide both. A village
     * already generated the 1.12.2 way, before 1.14 villages were switched on, is not one of today's types and is
     * skipped, as is a start laid out with nothing in it. Loads and generates nothing.
     *
     * @return the type, or null where no 1.14 village starts
     */
    @javax.annotation.Nullable
    public ModernVillageStart.Type startTypeAt(net.minecraft.world.World world, int chunkX, int chunkZ) {
        if (this.world == null) {
            this.world = world;
        }
        if (!canSpawnStructureAtCoords(chunkX, chunkZ)) {
            return null;
        }
        StructureStart existing = this.structureMap.get(net.minecraft.util.math.ChunkPos.asLong(chunkX, chunkZ));
        if (existing != null && (!(existing instanceof ModernVillageStart) || !existing.isSizeableStructure())) {
            return null;
        }
        StartRule rule = rule();
        if (rule != null) {
            return ruledType(rule, chunkX, chunkZ);
        }
        return typeAt(world.getBiomeProvider().getBiome(new net.minecraft.util.math.BlockPos((chunkX << 4) + 9, 0, (chunkZ << 4) + 9)));
    }

    /** @return the id of the village with a piece at this position, "" for none, or null in a 1.12.2 one */
    @javax.annotation.Nullable
    public String idInside(net.minecraft.world.World world, net.minecraft.util.math.BlockPos pos) {
        if (this.world == null) {
            this.world = world;
        }
        initializeStructureData(world);
        StructureStart start = getStructureAt(pos);
        if (start == null) {
            return "";
        }
        ModernVillageStart.Type type = startTypeAt(world, start.getChunkPosX(), start.getChunkPosZ());
        return type == null ? null : VillageLocate.id(type);
    }

    /** @return the overworld's village generator if it is this one and builds 1.14 villages, else null */
    @javax.annotation.Nullable
    public static MapGenModernVillage of(net.minecraft.world.World world) {
        if (ModConfig.villages.style != Style.MODERN || !(world instanceof net.minecraft.world.WorldServer)) {
            return null;
        }
        synchronized (STAND_INS) {
            MapGenModernVillage standIn = STAND_INS.get(world);
            if (standIn != null) {
                return standIn;
            }
        }
        if (TerrainHeights.forWorld(world) == null) {
            return null;
        }
        net.minecraft.world.gen.IChunkGenerator generator =
                ((net.minecraft.world.WorldServer) world).getChunkProvider().chunkGenerator;
        if (OtgTerrain.handles(generator)) {
            return unwrap(otgVillageGenerator(generator));
        }
        if (FlatTerrain.handles(generator)) {
            return unwrap(FlatTerrain.villageGenerator(generator));
        }
        if (BopTerrain.handles(generator)) {
            // BOP keeps its village generator in a field of its own too, built through the event.
            try {
                Field field = generator.getClass().getDeclaredField("villageGenerator");
                field.setAccessible(true);
                return unwrap(field.get(generator));
            } catch (Exception e) {
                return null;
            }
        }
        if (RtgTerrain.handles(generator)) {
            // RTG keeps its village generator in a field of its own, built through Forge's event.
            try {
                Field field = generator.getClass().getDeclaredField("villageGenerator");
                field.setAccessible(true);
                return unwrap(field.get(generator));
            } catch (Exception e) {
                return null;
            }
        }
        if (!(generator instanceof net.minecraft.world.gen.ChunkGeneratorOverworld)) {
            // Caves Not Cliffs builds the terrain itself and keeps a vanilla overworld generator
            // inside only for its structures, villages among them.
            generator = innerStructureGenerator(generator);
            if (generator == null) {
                return null;
            }
        }
        try {
            Field field = ReflectionHelper.findField(net.minecraft.world.gen.ChunkGeneratorOverworld.class,
                    "villageGenerator", "field_186005_x");
            field.setAccessible(true);
            return unwrap(field.get(generator));
        } catch (Exception e) {
            return null;
        }
    }

    @javax.annotation.Nullable
    private static MapGenModernVillage unwrap(@javax.annotation.Nullable Object village) {
        if (!(village instanceof MapGenModernVillage) && village != null) {
            Wrapped wrapped = Wrapped.in(village);
            village = wrapped == null ? null : wrapped.generator();
        }
        return village instanceof MapGenModernVillage ? (MapGenModernVillage) village : null;
    }

    /** @return the village generator OTG keeps on its world object, or null */
    @javax.annotation.Nullable
    private static Object otgVillageGenerator(net.minecraft.world.gen.IChunkGenerator generator) {
        try {
            Field field = generator.getClass().getDeclaredField("world");
            field.setAccessible(true);
            Object forgeWorld = field.get(generator);
            return forgeWorld.getClass().getField("villageGen").get(forgeWorld);
        } catch (Exception e) {
            return null;
        }
    }

    /** @return the vanilla overworld generator a terrain mod keeps for its structures, or null */
    @javax.annotation.Nullable
    private static net.minecraft.world.gen.IChunkGenerator innerStructureGenerator(
            @javax.annotation.Nullable net.minecraft.world.gen.IChunkGenerator outer) {
        if (outer == null) {
            return null;
        }
        try {
            Field field = outer.getClass().getDeclaredField("structureGenerator");
            field.setAccessible(true);
            Object inner = field.get(outer);
            return inner instanceof net.minecraft.world.gen.ChunkGeneratorOverworld
                    ? (net.minecraft.world.gen.IChunkGenerator) inner : null;
        } catch (Exception e) {
            return null;
        }
    }

    /** 1.12.2's village size setting, which other mods' pieces scale their limits by. */
    private int villageSize() {
        try {
            Field field = ReflectionHelper.findField(MapGenVillage.class, "size", "field_75054_f");
            field.setAccessible(true);
            return field.getInt(this);
        } catch (Exception e) {
            return 0;
        }
    }

    private void copy(MapGenVillage from, String... names) {
        try {
            Field field = ReflectionHelper.findField(MapGenVillage.class, names);
            field.setAccessible(true);
            field.set(this, field.get(from));
        } catch (Exception e) {
            RetroFutureVillageAndPillage.LOGGER.debug("Could not copy village setting {}; using the default.", names[0]);
        }
    }

    @Override
    protected StructureStart getStructureStart(int chunkX, int chunkZ) {
        if (ModConfig.villages.style == Style.MODERN) {
            TerrainHeights heights = TerrainHeights.forWorld(this.world);
            if (heights != null) {
                StartRule rule = rule();
                ModernVillageStart.Type type = rule != null ? ruledType(rule, chunkX, chunkZ) : null;
                if (type == null) {
                    net.minecraft.world.biome.Biome biome = this.world.getBiomeProvider()
                            .getBiome(new net.minecraft.util.math.BlockPos((chunkX << 4) + 9, 0, (chunkZ << 4) + 9));
                    type = typeAt(biome);
                }
                // Where the world generator rules starts, the layout is today's (26.3's): its random is the
                // chunk's large-feature seed, untouched. 1.12.2's MapGenStructure draws one nextInt from this.rand
                // before asking for the start, which shifts every pick of the layout away from vanilla's.
                java.util.Random random = rule != null
                        ? ModernVillageStart.largeFeatureRandom(this.world.getSeed(), chunkX, chunkZ) : this.rand;
                return new ModernVillageStart(this.world, random, chunkX, chunkZ, heights, type, villageSize(),
                        rule != null ? Layout.V26_3 : Layout.V1_14);
            }
        }
        if (this.otg != null) {
            return otgStart(chunkX, chunkZ);
        }
        return super.getStructureStart(chunkX, chunkZ);
    }

    /**
     * Places the chunk's village pieces, then - for villages built 1.12.2's way - the workstations
     * 1.12.2's houses lack. See {@link com.canoestudio.retrofuturevillageandpillage.village.LegacyHouseWorkstations}.
     * Then snow over the pieces (1.14's freeze_top_layer, RetroFutureCore's {@code FreezeTopLayer}): 1.12.2's own
     * snow pass comes later in a Default world but skips every column a lamp lights, and Caves &amp; Cliffs' 1.18
     * terrain snowed before the village was built.
     */
    @Override
    public synchronized boolean generateStructure(net.minecraft.world.World world, java.util.Random random,
                                                  net.minecraft.util.math.ChunkPos chunk) {
        boolean placed = super.generateStructure(world, random, chunk);
        if (placed) {
            com.canoestudio.retrofuturecore.structure.FreezeTopLayer.afterBuilding(world, this, chunk.x, chunk.z);
        }
        if (placed && ModConfig.villages.legacyHouseWorkstations) {
            int x = (chunk.x << 4) + 8;
            int z = (chunk.z << 4) + 8;
            try (AutoCloseable scope = WorldHeights.enterFullHeight()) {
                // Inside the scope, so the range asked for is the full one.
                net.minecraft.world.gen.structure.StructureBoundingBox area =
                        new net.minecraft.world.gen.structure.StructureBoundingBox(x, WorldHeights.minY(world), z,
                                x + 15, WorldHeights.maxYExclusive(world) - 1, z + 15);
                for (StructureStart start : this.structureMap.values()) {
                    if (!(start instanceof ModernVillageStart) && start.isSizeableStructure()
                            && start.getBoundingBox().intersectsWith(area)) {
                        com.canoestudio.retrofuturevillageandpillage.village.LegacyHouseWorkstations.furnish(world, start, area);
                    }
                }
            } catch (Exception e) {
                RetroFutureVillageAndPillage.LOGGER.warn("Could not furnish a 1.12.2 village with workstations.", e);
            }
        }
        return placed;
    }

    /** A data pack's world: the workstations of a village built 1.12.2's way, as {@link #generateStructure} adds them. */
    @Override
    public void built(net.minecraft.world.World region, StructureStart start, net.minecraft.world.gen.structure.StructureBoundingBox box) {
        if (ModConfig.villages.legacyHouseWorkstations && !(start instanceof ModernVillageStart)) {
            com.canoestudio.retrofuturevillageandpillage.village.LegacyHouseWorkstations.furnish(region, start, box);
        }
    }

    /** OTG's own village, for where 1.14's cannot be laid out: its generator, with this one's world and random. */
    private StructureStart otgStart(int chunkX, int chunkZ) {
        try {
            Field world = ReflectionHelper.findField(net.minecraft.world.gen.MapGenBase.class, "world", "field_75039_c");
            Field rand = ReflectionHelper.findField(net.minecraft.world.gen.MapGenBase.class, "rand", "field_75038_b");
            world.set(this.otg, this.world);
            rand.set(this.otg, this.rand);
            java.lang.reflect.Method start = ReflectionHelper.findMethod(net.minecraft.world.gen.structure.MapGenStructure.class,
                    "getStructureStart", "func_75049_b", int.class, int.class);
            return (StructureStart) start.invoke(this.otg, chunkX, chunkZ);
        } catch (Exception e) {
            RetroFutureVillageAndPillage.LOGGER.warn("Could not ask Open Terrain Generator for its village; using 1.12.2's.", e);
            return super.getStructureStart(chunkX, chunkZ);
        }
    }

    public enum Style {
        /** 1.14's villages, from 1.14's own structure files. */
        MODERN,
        /** 1.12.2's villages. */
        LEGACY
    }

    /** Registers the saved-data names and the generator swap. Called once, during init. */
    public static void register() {
        if (registered) {
            return;
        }
        registered = true;

        // Registered whatever the setting, so villages already saved load after switching back.
        MapGenStructureIO.registerStructure(ModernVillageStart.class, "VBP_ModernVillage");
        MapGenStructureIO.registerStructureComponent(ModernVillagePiece.class, "VBP_ModernPiece");

        if (ModConfig.villages.style == Style.MODERN) {
            // 1.14 builds snowy villages on snowy tundra, which 1.12.2 never had villages on.
            BiomeManager.addVillageBiome(Biomes.ICE_PLAINS, true);
        }
        MinecraftForge.TERRAIN_GEN_BUS.register(new MapGenModernVillage.Swap());
        if (ModConfig.villages.style == Style.MODERN) {
            // A world generator that builds its own village generator (Caves & Cliffs Backport's 1.18 terrain)
            // offers it through RetroFutureCore; 1.14's villages take its place, and its terrain adapts to them.
            StructureGenerators.register(Structures.VILLAGE, (world, standIn) -> {
                if (!(standIn instanceof MapGenVillage) || ModConfig.villages.style != Style.MODERN) {
                    return null;
                }
                MapGenModernVillage villages = new MapGenModernVillage((MapGenVillage) standIn);
                synchronized (STAND_INS) {
                    STAND_INS.put(world, villages);
                }
                return villages;
            });
            TerrainAdaptation.register(Structures.VILLAGE, TerrainAdaptation.Kind.BEARD_THIN, (world, chunkX, chunkZ, out) -> {
                MapGenModernVillage villages = of(world);
                if (villages != null && StartRules.ruled(world, Structures.VILLAGE)) {
                    villages.startsNear(world, chunkX, chunkZ, out);
                }
            });
        }
        // Superflat builds its village generator without Forge's event; see FlatVillageSwap.
        MinecraftForge.EVENT_BUS.register(new FlatVillageSwap());
    }

    public static final class Swap {
        @SubscribeEvent(priority = EventPriority.LOW)
        public void onInitMapGen(InitMapGenEvent event) {
            if (event.getType() != InitMapGenEvent.EventType.VILLAGE || event.getNewGen() == null) {
                return;
            }
            if (event.getNewGen().getClass() == MapGenVillage.class) {
                event.setNewGen(new MapGenModernVillage((MapGenVillage) event.getNewGen()));
                return;
            }
            // Recurrent Complex (with its decorationHacks on, as RLCraft has it) wraps the vanilla
            // generator in a hook that can put its own structures in a village's place, and keeps the
            // generator it wrapped. Swapping that one keeps the hook and makes the villages 1.14's.
            if (event.getNewGen().getClass().getName().equals(OTG_VILLAGES)) {
                MapGenModernVillage otg = otgSwap(event.getNewGen());
                if (otg != null) {
                    event.setNewGen(otg);
                }
                return;
            }
            Wrapped wrapped = Wrapped.in(event.getNewGen());
            if (wrapped != null && wrapped.generator() != null
                    && wrapped.generator().getClass().getName().equals(OTG_VILLAGES)) {
                MapGenModernVillage otg = otgSwap(wrapped.generator());
                if (otg != null) {
                    wrapped.replace(otg);
                    RetroFutureVillageAndPillage.LOGGER.info("Building 1.14 villages for Open Terrain Generator inside {}'s village "
                            + "generator.", event.getNewGen().getClass().getName());
                }
                return;
            }
            if (wrapped != null && wrapped.generator().getClass() == MapGenVillage.class) {
                wrapped.replace(new MapGenModernVillage((MapGenVillage) wrapped.generator()));
                RetroFutureVillageAndPillage.LOGGER.info("Building 1.14 villages inside {}'s village generator.",
                        event.getNewGen().getClass().getName());
            }
        }
    }

    /** Only with 1.14 villages switched on: in 1.12.2 style OTG's own villages are the right ones. */
    @javax.annotation.Nullable
    private static MapGenModernVillage otgSwap(Object otg) {
        if (ModConfig.villages.style != Style.MODERN) {
            return null;
        }
        try {
            return forOtg((net.minecraft.world.gen.structure.MapGenStructure) otg);
        } catch (Exception e) {
            RetroFutureVillageAndPillage.LOGGER.warn("Could not stand in for Open Terrain Generator's village generator; villages "
                    + "there stay its own.", e);
            return null;
        }
    }

    /**
     * A generator another mod has wrapped: the wrapper holds a hook object with a public
     * {@code base} field naming the generator it stands in front of.
     */
    private static final class Wrapped {
        private final Object hook;
        private final Field base;

        private Wrapped(Object hook, Field base) {
            this.hook = hook;
            this.base = base;
        }

        @javax.annotation.Nullable
        static Wrapped in(Object wrapper) {
            for (Class<?> c = wrapper.getClass(); c != null && c != MapGenVillage.class; c = c.getSuperclass()) {
                for (Field field : c.getDeclaredFields()) {
                    if (java.lang.reflect.Modifier.isStatic(field.getModifiers()) || field.getType().isPrimitive()) {
                        continue;
                    }
                    try {
                        field.setAccessible(true);
                        Object hook = field.get(wrapper);
                        if (hook == null) {
                            continue;
                        }
                        Field base = hook.getClass().getField("base");
                        if (net.minecraft.world.gen.structure.MapGenStructure.class.isAssignableFrom(base.getType())
                                && base.get(hook) != null) {
                            return new Wrapped(hook, base);
                        }
                    } catch (NoSuchFieldException | IllegalAccessException | RuntimeException ignored) {
                        // Not a hook.
                    }
                }
            }
            return null;
        }

        Object generator() {
            try {
                return this.base.get(this.hook);
            } catch (IllegalAccessException e) {
                return null;
            }
        }

        void replace(MapGenVillage generator) {
            try {
                this.base.set(this.hook, generator);
            } catch (IllegalAccessException e) {
                RetroFutureVillageAndPillage.LOGGER.warn("Could not put 1.14 villages inside a wrapped village generator.", e);
            }
        }
    }
}
