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

public final class TrialChambersStructure extends ScatteredStructure {

    public static final String SAVE_NAME = "TTB_TrialChambers";

    public TrialChambersStructure() {
        super(SAVE_NAME, ChamberSettings.get().grid);
        // A start is laid out by every chunk populated within this many chunks of it. 1.21's pieces stay inside a box
        // 116 blocks out from the start piece's middle, which may be up to nine chunks from the start chunk.
        this.range = 9;
    }

    public static int shift(World world, int startY121) {
        int min = WorldHeights.minY(world);
        if (min <= ChamberLayout.MIN_Y) {
            return 0;
        }
        int height = WorldHeights.maxYExclusive(world) - min;
        int mapped = min + Math.floorDiv((startY121 - ChamberLayout.MIN_Y) * height, ChamberLayout.MAX_Y + 1 - ChamberLayout.MIN_Y);
        return mapped - startY121;
    }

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

    public static boolean biomeAllows(World world, int chunkX, int chunkZ) {
        ChamberLayout.Stub stub = stub(world, chunkX, chunkZ);
        if (stub == null) {
            return false;
        }
        BlockPos p = stub.position;
        return ChamberBiomes.valid(world, new BlockPos(p.getX(), p.getY() + shift(world, stub.startY), p.getZ()));
    }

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

    public static boolean extended(World world) {
        return WorldHeights.minY(world) < 0;
    }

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

    private static final int REACH_CHUNKS = 10;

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

    public static int moved(World world, int chunkX, int chunkZ) {
        Random random = StructureRandoms.start(world.getSeed(), chunkX, chunkZ);
        ChamberLayout.Stub stub = ChamberLayout.stub(world.getSeed(), chunkX, chunkZ, random);
        if (stub == null) {
            return 0;
        }
        int dy = shift(world, stub.startY);
        return dy + fit(world, chunkX, chunkZ, ChamberLayout.assemble(stub, random), dy)[0];
    }

    public static boolean exposed(World world, int chunkX, int chunkZ) {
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

    private static int[] fit(World world, int chunkX, int chunkZ, List<ChamberPiece> pieces, int dy) {
        int[] fit = FITS.cached(world, chunkX, chunkZ);
        if (fit == null) {
            fit = bury(world, pieces, dy);
            FITS.put(world, chunkX, chunkZ, fit);
        }
        return fit;
    }

    public static final int COVER = 6;

    static final int COARSE = 8;
    static final int COARSE_MARGIN = 16;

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

    static final int UNKNOWN_GROUND_BELOW_SEA = 8;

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
        public Start() {
        }

        Start(World world, int chunkX, int chunkZ) {
            super(chunkX, chunkZ);
            this.components.addAll(layout(world, chunkX, chunkZ));
            updateBoundingBox();
        }

        @Override
        public void generateStructure(World world, Random random, StructureBoundingBox box) {
            // 1.12.2's MapGenStructure clips each chunk to y 1-255; a world that goes down to -64 builds the whole height.
            StructureBoundingBox chunk = new StructureBoundingBox(box.minX, Math.min(box.minY, WorldHeights.minY(world)), box.minZ,
                    box.maxX, Math.max(box.maxY, WorldHeights.maxYExclusive(world) - 1), box.maxZ);
            try (AutoCloseable full = WorldHeights.enterFullHeight()) {
                QuietGen.run(world, () -> {
                    // 1.12.2's terrain got the shell in its primer (ChamberShell.PrimerShell); a 1.18 terrain that
                    // does not encapsulate gets it here, before the pieces.
                    if (ChamberShell.modern(world) && !ChamberShell.terrainEncapsulates(world)) {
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

        public List<StructureComponent> pieces() {
            return this.components;
        }
    }
}
