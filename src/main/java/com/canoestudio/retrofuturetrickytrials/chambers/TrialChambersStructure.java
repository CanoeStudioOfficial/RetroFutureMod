package com.canoestudio.retrofuturetrickytrials.chambers;

import com.canoestudio.retrofuturecore.structure.ScatteredStructure;
import com.canoestudio.retrofuturecore.structure.StructureRandoms;
import com.canoestudio.retrofuturecore.terrain.TerrainHeights;
import com.canoestudio.retrofuturecore.terrain.WorldHeights;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.ChunkPos;
import net.minecraft.world.World;
import net.minecraft.world.gen.structure.StructureBoundingBox;
import net.minecraft.world.gen.structure.StructureComponent;
import net.minecraft.world.gen.structure.StructureStart;

import it.unimi.dsi.fastutil.longs.Long2ObjectOpenHashMap;

import java.util.Arrays;
import java.util.Collections;
import java.util.IdentityHashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.Set;
import java.util.WeakHashMap;
import java.util.function.Consumer;

/**
 * 1.21's trial chambers: structure set {@code trial_chambers} (its {@code random_spread} grid, read from vanilla's file
 * by {@link ChamberSettings}), the jigsaw structure of {@link ChamberLayout}, valid where the stub's noise biome is in
 * {@code #has_structure/trial_chambers} ({@link ChamberBiomes}). Built from the populate step by RetroFutureCore's
 * scattered driver, so it works on any terrain.
 *
 * <p>Heights (decided 2026-11-07): in a world that goes down to y -64 (Caves &amp; Cliffs' extended height) the
 * structure is where 1.21 puts it. In a world that starts at y 0 the start height is mapped proportionally,
 * {@code (y + 64) * 256 / 384}: 1.21's y -40 to -20 become y 16 to 29, and the whole layout moves with the start, so
 * it is still vanilla's piece for piece.
 *
 * <p>The mapping squeezes 1.21's depth but not the layout, so a tall layout started high can reach y 60 and more,
 * where 1.21's never come near the surface. Where its top would reach the bare terrain's ground (or a sea bed) less
 * than {@value #COVER} blocks over it, or its {@code encapsulate} rock would rise over the ground or a sea bed, the
 * whole layout goes down until it does not ({@link #bury}): flat land near sea level, as Realistic Terrain Generation
 * makes, otherwise showed its top floor in the grass, and seas its rock as grassy islands (TT 1.1.6). 1.21's
 * chambers, at y -40 to -20, never show from the surface. A layout too tall to go under the ground there at all (a sea
 * bed, or low land over a tall layout) does not start; generation,
 * {@code /locate} and the explorer map all ask {@link #canStartAt}, so they agree.
 *
 * <p>Every world, extended or not (TT 1.3.0): in a world that goes below y 0 (Caves &amp; Cliffs' extended height on its
 * own type, and on Default, Biomes O' Plenty, RTG, OTG and the rest it extends) the start is 1.21's, y -40 to -20, but
 * a tall layout there could still reach a sea bed or low land, where it stood as a bare tuff box in the sea or on the
 * grass. It goes down the same way ({@link #bury}, no lower than 1.21's {@code dimension_padding} over the world's
 * bottom), and does not start where it would still show. In a world that starts at y 0 chambers do not start in an ocean,
 * river or other water biome, and where the terrain cannot be predicted not with any piece under one ({@link #watery}).
 *
 * <p>Where a piece still meets open space (a cave or an aquifer), 1.21's {@code encapsulate} wraps it in rock
 * ({@link ChamberShell}), under the ground only.
 */
public final class TrialChambersStructure extends ScatteredStructure {

    public static final String SAVE_NAME = "TTB_TrialChambers";

    public TrialChambersStructure() {
        super(SAVE_NAME, ChamberSettings.get().grid);
        // A start is laid out by every chunk populated within this many chunks of it. 1.21's pieces stay inside a box
        // 116 blocks out from the start piece's middle, which may be up to nine chunks from the start chunk.
        this.range = 9;
    }

    /** @return how far 1.21's heights move in this world: 0 where it goes down to y -64, else the proportional shift */
    public static int shift(World world, int startY121) {
        int min = WorldHeights.minY(world);
        if (min <= ChamberLayout.MIN_Y) {
            return 0;
        }
        int height = WorldHeights.maxYExclusive(world) - min;
        int mapped = min + Math.floorDiv((startY121 - ChamberLayout.MIN_Y) * height, ChamberLayout.MAX_Y + 1 - ChamberLayout.MIN_Y);
        return mapped - startY121;
    }

    /** 1.21's stub for this chunk, from a fresh start random, or null. */
    public static ChamberLayout.Stub stub(World world, int chunkX, int chunkZ) {
        Random random = StructureRandoms.start(world.getSeed(), chunkX, chunkZ);
        return ChamberLayout.stub(world.getSeed(), chunkX, chunkZ, random);
    }

    @Override
    protected boolean canStartAt(World world, int chunkX, int chunkZ) {
        if (!ChambersContent.generates()) {
            return false;
        }
        ChamberLayout.Stub stub = stub(world, chunkX, chunkZ);
        if (stub == null) {
            return false;
        }
        BlockPos p = stub.position;
        return ChamberBiomes.valid(world, new BlockPos(p.getX(), p.getY() + shift(world, stub.startY), p.getZ()))
                && !exposed(world, chunkX, chunkZ) && !watery(world, chunkX, chunkZ);
    }

    /** @return whether 1.21 would place chambers starting in this chunk by its biome alone, before the ground is asked (for the self-tests) */
    public static boolean biomeAllows(World world, int chunkX, int chunkZ) {
        ChamberLayout.Stub stub = stub(world, chunkX, chunkZ);
        if (stub == null) {
            return false;
        }
        BlockPos p = stub.position;
        return ChamberBiomes.valid(world, new BlockPos(p.getX(), p.getY() + shift(world, stub.startY), p.getZ()));
    }

    /**
     * @return whether chambers starting in this chunk are refused for water: in a world that starts at y 0, where they
     *         start in an ocean, river or other water biome (Forge's {@code OCEAN}, {@code RIVER} or {@code WATER}
     *         type, so other mods' seas count too: sea beds there are within a few dozen blocks of the chambers, and
     *         terrain raised over them would show); and wherever the terrain cannot be predicted, where any piece is
     *         in such a biome. Elsewhere {@link #bury} keeps them under every sea bed and lake.
     */
    public static boolean watery(World world, int chunkX, int chunkZ) {
        boolean known = TerrainHeights.forWorld(world) != null;
        boolean extended = extended(world);
        if (extended && known) {
            return false;
        }
        ChamberLayout.Stub stub = stub(world, chunkX, chunkZ);
        if (stub == null) {
            return false;
        }
        if (!extended && waterBiome(world, stub.position.getX(), stub.position.getZ())) {
            return true;
        }
        return !known && overWater(world, layout(world, chunkX, chunkZ), 0);
    }

    /** @return true where the world builds below y 0 (Caves &amp; Cliffs' extended height on any world type, and the like) */
    public static boolean extended(World world) {
        return WorldHeights.minY(world) < 0;
    }

    /** @return whether any piece's middle lies in an ocean, river or other water biome */
    static boolean overWater(World world, List<ChamberPiece> pieces, int dy) {
        for (ChamberPiece piece : pieces) {
            StructureBoundingBox b = piece.getBoundingBox();
            if (waterBiome(world, (b.minX + b.maxX) >> 1, (b.minZ + b.maxZ) >> 1)) {
                return true;
            }
        }
        return false;
    }

    static boolean waterBiome(World world, int x, int z) {
        net.minecraft.world.biome.Biome biome = world.getBiomeProvider().getBiome(new BlockPos(x, 64, z), null);
        return biome != null && (net.minecraftforge.common.BiomeDictionary.hasType(biome, net.minecraftforge.common.BiomeDictionary.Type.OCEAN)
                || net.minecraftforge.common.BiomeDictionary.hasType(biome, net.minecraftforge.common.BiomeDictionary.Type.RIVER)
                || net.minecraftforge.common.BiomeDictionary.hasType(biome, net.minecraftforge.common.BiomeDictionary.Type.WATER));
    }

    /** True while this places starts (iterating its start map), during which a new chunk must not add to the map. */
    private boolean building;

    @Override
    public synchronized boolean generateStructure(World world, Random random, ChunkPos chunk) {
        this.building = true;
        try {
            return super.generateStructure(world, random, chunk);
        } finally {
            this.building = false;
        }
    }

    /** How far, in chunks, a start's pieces and the terrain's 12-block reach around them go from its start chunk. */
    private static final int REACH_CHUNKS = 10;

    /**
     * RetroFutureCore's terrain adaptation planner: every start whose box, grown by 12 blocks, reaches chunk (cx, cz),
     * laid out (and kept) as the populate step will lay it out. Loads no chunks.
     */
    public void startsNear(World world, int cx, int cz, Consumer<StructureStart> out) {
        this.world = world;
        if (!ChambersContent.generates()) {
            return;
        }
        int s = placement().spacing();
        for (int gx = Math.floorDiv(cx - REACH_CHUNKS, s); gx <= Math.floorDiv(cx + REACH_CHUNKS, s); gx++) {
            for (int gz = Math.floorDiv(cz - REACH_CHUNKS, s); gz <= Math.floorDiv(cz + REACH_CHUNKS, s); gz++) {
                ChunkPos c = placement().candidate(world.getSeed(), gx * s, gz * s);
                if (Math.abs(c.x - cx) > REACH_CHUNKS || Math.abs(c.z - cz) > REACH_CHUNKS) {
                    continue;
                }
                long key = ChunkPos.asLong(c.x, c.z);
                StructureStart start = this.structureMap.get(key);
                if (start == null) {
                    if (!canSpawnStructureAtCoords(c.x, c.z)) {
                        continue;
                    }
                    if (this.building) {
                        start = getStructureStart(c.x, c.z);
                    } else {
                        generate(world, c.x, c.z, null);
                        start = this.structureMap.get(key);
                    }
                }
                if (start != null && start.isSizeableStructure() && reaches(start.getBoundingBox(), cx, cz)) {
                    out.accept(start);
                }
            }
        }
    }

    static boolean reaches(StructureBoundingBox b, int cx, int cz) {
        int x = cx << 4;
        int z = cz << 4;
        return b != null && b.maxX + 12 >= x && b.minX - 12 <= x + 15 && b.maxZ + 12 >= z && b.minZ - 12 <= z + 15;
    }

    @Override
    protected StructureStart getStructureStart(int chunkX, int chunkZ) {
        return new Start(this.world, chunkX, chunkZ);
    }

    /**
     * The starts whose box reaches each chunk, for {@link #isInsideStructure}. 1.12.2's walks every start this world
     * has loaded, for every mob spawn attempt ({@link ChambersContent.Events#potentialSpawns}), which was 3.6% of the
     * server thread while flying into new chunks (2026-12-01 Spark profile). 1.12.2 never takes a start out of the
     * map or changes its box once it is in, so new ones are added when the map grows.
     */
    private final Long2ObjectOpenHashMap<StructureStart[]> startsByChunk = new Long2ObjectOpenHashMap<StructureStart[]>();
    private final Set<StructureStart> indexed = Collections.newSetFromMap(new IdentityHashMap<StructureStart, Boolean>());

    private void index() {
        if (this.indexed.size() == this.structureMap.size()) {
            return;
        }
        for (StructureStart start : this.structureMap.values()) {
            if (!this.indexed.add(start)) {
                continue;
            }
            StructureBoundingBox b = start.getBoundingBox();
            if (b == null) {
                continue;
            }
            for (int cx = b.minX >> 4; cx <= b.maxX >> 4; cx++) {
                for (int cz = b.minZ >> 4; cz <= b.maxZ >> 4; cz++) {
                    long key = ChunkPos.asLong(cx, cz);
                    StructureStart[] here = this.startsByChunk.get(key);
                    StructureStart[] grown = here == null ? new StructureStart[1] : Arrays.copyOf(here, here.length + 1);
                    grown[grown.length - 1] = start;
                    this.startsByChunk.put(key, grown);
                }
            }
        }
    }

    /** 1.12.2's {@code MapGenStructure.isInsideStructure}, from the starts whose box reaches the position's chunk. */
    @Override
    public synchronized boolean isInsideStructure(BlockPos pos) {
        if (this.world == null) {
            return false;
        }
        initializeStructureData(this.world);
        index();
        StructureStart[] here = this.startsByChunk.get(ChunkPos.asLong(pos.getX() >> 4, pos.getZ() >> 4));
        if (here == null) {
            return false;
        }
        for (StructureStart start : here) {
            if (start.isSizeableStructure() && start.getBoundingBox().isVecInside(pos)) {
                for (StructureComponent c : start.getComponents()) {
                    if (c.getBoundingBox().isVecInside(pos)) {
                        return true;
                    }
                }
            }
        }
        return false;
    }

    /** The pieces of the chambers starting in this chunk, at this world's heights. Loads nothing. */
    public static List<ChamberPiece> layout(World world, int chunkX, int chunkZ) {
        Random random = StructureRandoms.start(world.getSeed(), chunkX, chunkZ);
        ChamberLayout.Stub stub = ChamberLayout.stub(world.getSeed(), chunkX, chunkZ, random);
        if (stub == null) {
            return new java.util.ArrayList<ChamberPiece>();
        }
        List<ChamberPiece> pieces = ChamberLayout.assemble(stub, random);
        int dy = shift(world, stub.startY);
        dy += fit(world, chunkX, chunkZ, pieces, dy)[0];
        if (dy != 0) {
            for (ChamberPiece p : pieces) {
                p.offset(0, dy, 0);
            }
        }
        return pieces;
    }

    /**
     * @return how far the layout starting in this chunk is moved up from 1.21's heights: {@link #shift}, then down
     *         under the ground ({@link #bury}); 0 without a start
     */
    public static int moved(World world, int chunkX, int chunkZ) {
        Random random = StructureRandoms.start(world.getSeed(), chunkX, chunkZ);
        ChamberLayout.Stub stub = ChamberLayout.stub(world.getSeed(), chunkX, chunkZ, random);
        if (stub == null) {
            return 0;
        }
        int dy = shift(world, stub.startY);
        return dy + fit(world, chunkX, chunkZ, ChamberLayout.assemble(stub, random), dy)[0];
    }

    /** @return whether the layout starting in this chunk would break through the ground even moved down ({@link #bury}) */
    public static boolean exposed(World world, int chunkX, int chunkZ) {
        if (todaysTerrain(world)) {
            return false;
        }
        Random random = StructureRandoms.start(world.getSeed(), chunkX, chunkZ);
        ChamberLayout.Stub stub = ChamberLayout.stub(world.getSeed(), chunkX, chunkZ, random);
        if (stub == null) {
            return false;
        }
        int dy = shift(world, stub.startY);
        int[] fit = FITS.cached(world, chunkX, chunkZ);
        if (fit == null) {
            fit = fit(world, chunkX, chunkZ, ChamberLayout.assemble(stub, random), dy);
        }
        return fit[1] != 0;
    }

    /** The last layouts' fits per world, as {@link #bury} gives them: a start is asked about, then laid out. */
    private static final Fits FITS = new Fits();

    private static final class Fits {
        private final Map<World, Map<Long, int[]>> byWorld = new WeakHashMap<World, Map<Long, int[]>>();

        synchronized int[] cached(World world, int chunkX, int chunkZ) {
            Map<Long, int[]> fits = this.byWorld.get(world);
            return fits == null ? null : fits.get(ChunkPos.asLong(chunkX, chunkZ));
        }

        synchronized void put(World world, int chunkX, int chunkZ, int[] fit) {
            Map<Long, int[]> fits = this.byWorld.get(world);
            if (fits == null) {
                fits = new LinkedHashMap<Long, int[]>(64, 0.75F, true) {
                    @Override
                    protected boolean removeEldestEntry(Map.Entry<Long, int[]> eldest) {
                        return size() > 256;
                    }
                };
                this.byWorld.put(world, fits);
            }
            fits.put(ChunkPos.asLong(chunkX, chunkZ), fit);
        }
    }

    /**
     * @return true where the ground is today's and wraps the chambers itself (a data pack's world, or Caves &amp;
     *         Cliffs' 1.18 terrain with its whole depth): they lie where today's do, and nothing is moved or refused, as
     *         1.21 asks the ground nothing. Asking it there took up to 0.7 s a layout on the server thread.
     */
    static boolean todaysTerrain(World world) {
        return extended(world) && (com.canoestudio.retrofuturecore.worldgen.pack.host.PackWorlds.makes(world)
                || ChamberShell.terrainEncapsulates(world));
    }

    private static int[] fit(World world, int chunkX, int chunkZ, List<ChamberPiece> pieces, int dy) {
        if (todaysTerrain(world)) {
            return new int[] {0, 0};
        }
        int[] fit = FITS.cached(world, chunkX, chunkZ);
        if (fit == null) {
            fit = bury(world, pieces, dy);
            FITS.put(world, chunkX, chunkZ, fit);
        }
        return fit;
    }

    /** Blocks of ground kept over every piece of a layout moved to this world's heights. */
    public static final int COVER = 6;

    /** {@link #bury}'s coarse grid in a world that goes below y 0, and how far under its lowest corner a column is surely covered. */
    static final int COARSE = 8;
    static final int COARSE_MARGIN = 16;

    /**
     * @return the lowest floor at the corners of the {@link #COARSE} grid cell holding (x, z), less the corners' spread
     *         (highest less lowest): on steep ground a column inside the cell can dip well under every corner
     */
    private static int coarseFloor(TerrainHeights terrain, Map<Long, Integer> cache, int x, int z) {
        int gx = Math.floorDiv(x, COARSE) * COARSE;
        int gz = Math.floorDiv(z, COARSE) * COARSE;
        int low = Integer.MAX_VALUE;
        int high = Integer.MIN_VALUE;
        for (int i = 0; i <= COARSE; i += COARSE) {
            for (int j = 0; j <= COARSE; j += COARSE) {
                long key = ((long) (gx + i) << 32) ^ ((gz + j) & 0xFFFFFFFFL);
                Integer f = cache.get(key);
                if (f == null) {
                    f = terrain.floor(gx + i, gz + j);
                    cache.put(key, f);
                }
                low = Math.min(low, f);
                high = Math.max(high, f);
            }
        }
        return low - (high - low);
    }

    /** Where the terrain cannot be predicted, how far under the sea's surface the ground is assumed to be. */
    static final int UNKNOWN_GROUND_BELOW_SEA = 8;

    /**
     * @return how much further down (zero or less) a layout moved by {@code dy} must go for every piece to have
     *         {@link #COVER} blocks of the bare terrain over it and its whole {@link ChamberShell} under the ground
     *         (the shell reaches about five blocks past every piece, sideways too: over a sea bed or a slope it built
     *         a mound, and over a shallow sea an island), never below a block over the world's bottom; then 1 if a
     *         piece still reaches the ground there or the shell rises over it, else 0. {0, 0} where the terrain cannot
     *         be predicted in a world that starts at y 0
     */
    static int[] bury(World world, List<ChamberPiece> pieces, int dy) {
        final TerrainHeights terrain = TerrainHeights.forWorld(world);
        final boolean extended = extended(world);
        if (terrain == null && !extended) {
            // An unknown 0-255 terrain: the layout stays where it is, as before burying.
            return new int[] {0, 0};
        }
        // Where an extended world's terrain cannot be predicted, assume the ground is a little under the sea's surface.
        final int unknownGround = world.getSeaLevel() - UNKNOWN_GROUND_BELOW_SEA;
        int lowest = Integer.MAX_VALUE;
        for (ChamberPiece p : pieces) {
            lowest = Math.min(lowest, p.getBoundingBox().minY + dy);
        }
        // down: how far to go for COVER over every piece and the whole shell under the ground; open: how far a piece
        // (at or above the ground) or the shell (above it) still reaches out of it.
        final int[] need = {0, Integer.MIN_VALUE};
        // In a world that goes below y 0 the chambers are mostly far under the ground, and a 1.18 terrain's every
        // column is costly to sample: a column well under the lowest of its 8-block grid cell's corners is skipped
        // unsampled, the rest are sampled one by one.
        final Map<Long, Integer> coarse = new java.util.HashMap<Long, Integer>();
        ChamberShell.columns(pieces, (x, z, bound) -> {
            if (terrain == null) {
                return bound + dy + COVER <= unknownGround;
            }
            if (extended && bound + dy + COVER <= coarseFloor(terrain, coarse, x, z) - 1 - COARSE_MARGIN) {
                return true;
            }
            return bound + dy + COVER <= terrain.floor(x, z) - 1;
        }, (x, z, pieceTop, shellTop) -> {
            int ground = terrain == null ? unknownGround : terrain.floor(x, z) - 1;
            if (pieceTop != Integer.MIN_VALUE) {
                need[0] = Math.max(need[0], pieceTop + dy + COVER - ground);
                need[1] = Math.max(need[1], pieceTop + dy + 1 - ground);
            }
            if (shellTop != Integer.MIN_VALUE) {
                // Shell rock at or under the ground replaces nothing; over it, it is a mound in the sea or on the land.
                need[0] = Math.max(need[0], shellTop + dy - ground);
                need[1] = Math.max(need[1], shellTop + dy - ground);
            }
        });
        // Never under the world's bottom: a block over it in a world that starts at y 0 (as before), and 1.21's
        // dimension_padding over it in one that goes deeper.
        int bottom = WorldHeights.minY(world) + (extended ? Math.max(1, ChamberSettings.get().paddingBottom) : 1);
        int extra = -Math.max(0, Math.min(need[0], lowest - bottom));
        return new int[] {extra, need[1] + extra > 0 ? 1 : 0};
    }

    public static final class Start extends StructureStart {
        /** For loading. */
        public Start() {
        }

        Start(World world, int chunkX, int chunkZ) {
            super(chunkX, chunkZ);
            // A data pack's world decides itself where they start; one that begins at y 0 may have no room for them there.
            if (extended(world) || !com.canoestudio.retrofuturecore.worldgen.pack.host.PackWorlds.makes(world) || !exposed(world, chunkX, chunkZ)) {
                this.components.addAll(layout(world, chunkX, chunkZ));
            }
            updateBoundingBox();
        }

        @Override
        public void generateStructure(World world, Random random, StructureBoundingBox box) {
            // 1.12.2's MapGenStructure clips each chunk to y 1-255; a world that goes down to -64 builds the whole height.
            StructureBoundingBox chunk = new StructureBoundingBox(box.minX, Math.min(box.minY, WorldHeights.minY(world)), box.minZ,
                    box.maxX, Math.max(box.maxY, WorldHeights.maxYExclusive(world) - 1), box.maxZ);
            try (AutoCloseable full = WorldHeights.enterFullHeight()) {
                QuietGen.run(world, () -> {
                    // A data pack's terrain has the rock around them already.
                    boolean wrapped = com.canoestudio.retrofuturecore.worldgen.pack.host.PackWorlds.makes(world);
                    // 1.12.2's terrain got the shell in its primer (ChamberShell.PrimerShell); a 1.18 terrain that
                    // does not encapsulate gets it here, before the pieces.
                    if (wrapped) {
                        // nothing to add
                    } else if (ChamberShell.modern(world) && !ChamberShell.terrainEncapsulates(world)) {
                        // Under the ground only: the chambers are buried (bury), and where the terrain differs a
                        // little from its prediction the rock would stand in the sea as a bare island.
                        ChamberShell.wrap(world, this.components, chunk, true);
                    } else if (ChamberShell.wrapsUnderGround(world)) {
                        // A 1.12 terrain taken below y 0 (Biomes O' Plenty, RTG, Default and the like in an extended
                        // world): its primer never got the shell, so caves and aquifers round the chambers close here.
                        ChamberShell.wrap(world, this.components, chunk, true);
                    } else if (!ChamberShell.modern(world)) {
                        // A 0-255 1.12 terrain: the primer's shell went in before the carvers, and a ravine cut
                        // through it to the sky left the roof bare on its floor; that much is closed again.
                        ChamberShell.reclose(world, this.components, chunk);
                    }
                    com.canoestudio.retrofuturetrickytrials.trial.ChamberRules.inChamber(
                            net.minecraft.util.math.ChunkPos.asLong(getChunkPosX(), getChunkPosZ()),
                            () -> super.generateStructure(world, random, chunk));
                });
            } catch (RuntimeException e) {
                throw e;
            } catch (Exception e) {
                throw new IllegalStateException(e);
            }
        }

        /** @return the pieces, start piece first */
        public List<StructureComponent> pieces() {
            return this.components;
        }
    }
}
