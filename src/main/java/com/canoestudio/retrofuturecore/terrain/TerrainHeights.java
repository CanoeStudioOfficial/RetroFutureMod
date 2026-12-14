package com.canoestudio.retrofuturecore.terrain;

import com.canoestudio.retrofuturecore.RetroFutureCore;

import net.minecraft.block.material.Material;
import net.minecraft.world.World;
import net.minecraft.world.WorldServer;
import net.minecraft.world.chunk.ChunkPrimer;
import net.minecraft.world.gen.ChunkGeneratorOverworld;
import net.minecraft.world.gen.IChunkGenerator;

import javax.annotation.Nullable;
import java.lang.reflect.Constructor;
import java.util.HashMap;
import java.util.Map;
import java.util.WeakHashMap;

public final class TerrainHeights {

    private static final Map<World, TerrainHeights> SAMPLERS = new WeakHashMap<World, TerrainHeights>();
    private static final Map<World, Boolean> UNSUPPORTED = new WeakHashMap<World, Boolean>();

    @Nullable
    private final ChunkGeneratorOverworld generator;

    @Nullable
    private final ColumnTerrain external;

    private final Map<Long, int[]> heights = new HashMap<Long, int[]>();

    private final Map<Long, Integer> columns = new HashMap<Long, Integer>();

    private TerrainHeights(@Nullable ChunkGeneratorOverworld generator, @Nullable ColumnTerrain external) {
        this.generator = generator;
        this.external = external;
    }

    @Nullable
    public static synchronized TerrainHeights forWorld(World world) {
        TerrainHeights sampler = SAMPLERS.get(world);
        if (sampler != null) {
            sampler.heights.clear();
            sampler.columns.clear();
            sampler.floors.clear();
            return sampler;
        }
        if (UNSUPPORTED.containsKey(world) || !(world instanceof WorldServer)) {
            return null;
        }

        IChunkGenerator live = ((WorldServer) world).getChunkProvider().chunkGenerator;

        // A generator that answers for itself (Caves & Cliffs Backport's 1.18 terrain) comes first.
        if (live instanceof TerrainSource) {
            ColumnTerrain own = ((TerrainSource) live).columnTerrain(world);
            if (own != null) {
                sampler = new TerrainHeights(null, own);
                SAMPLERS.put(world, sampler);
                return sampler;
            }
        }

        CncTerrain cnc = CncTerrain.of(world);
        if (cnc != null) {
            sampler = new TerrainHeights(null, cnc);
            SAMPLERS.put(world, sampler);
            return sampler;
        }

        if (OtgTerrain.handles(live)) {
            OtgTerrain terrain = OtgTerrain.of(world, live);
            if (terrain != null) {
                sampler = new TerrainHeights(null, terrain);
                SAMPLERS.put(world, sampler);
                return sampler;
            }
            UNSUPPORTED.put(world, Boolean.TRUE);
            return null;
        }

        if (RtgTerrain.handles(live)) {
            RtgTerrain terrain = RtgTerrain.of(world, live);
            if (terrain != null) {
                sampler = new TerrainHeights(null, terrain);
                SAMPLERS.put(world, sampler);
                return sampler;
            }
            UNSUPPORTED.put(world, Boolean.TRUE);
            return null;
        }

        if (BopTerrain.handles(live)) {
            BopTerrain terrain = BopTerrain.of(world, live);
            if (terrain != null) {
                sampler = new TerrainHeights(null, terrain);
                SAMPLERS.put(world, sampler);
                return sampler;
            }
            UNSUPPORTED.put(world, Boolean.TRUE);
            return null;
        }

        if (FlatTerrain.handles(live)) {
            FlatTerrain terrain = FlatTerrain.of(live);
            if (terrain != null) {
                sampler = new TerrainHeights(null, terrain);
                SAMPLERS.put(world, sampler);
                return sampler;
            }
            UNSUPPORTED.put(world, Boolean.TRUE);
            return null;
        }

        if (FfdTerrain.handles(live)) {
            FfdTerrain terrain = new FfdTerrain(live);
            if (terrain.usable()) {
                sampler = new TerrainHeights(null, terrain);
                SAMPLERS.put(world, sampler);
                return sampler;
            }
            UNSUPPORTED.put(world, Boolean.TRUE);
            return null;
        }

        ChunkGeneratorOverworld copy = null;
        if (live instanceof ChunkGeneratorOverworld && reshapesTerrain(live.getClass())) {
            // A subclass that builds its chunks its own way but still answers vanilla's noise would
            // give vanilla's heights for terrain that is not vanilla's: houses buried or floating.
            // 1.12.2's villages, which measure the ground as they build, are the better answer there.
            RetroFutureCore.LOGGER.info("World generator {} builds its own terrain, so 1.14 structures cannot be "
                    + "planned in it. Villages and the like there stay 1.12.2's.", live.getClass().getName());
        } else if (live instanceof ChunkGeneratorOverworld) {
            try {
                Constructor<? extends IChunkGenerator> ctor = live.getClass()
                        .getConstructor(World.class, long.class, boolean.class, String.class);
                copy = (ChunkGeneratorOverworld) ctor.newInstance(world, world.getSeed(), false,
                        world.getWorldInfo().getGeneratorOptions());
            } catch (Exception e) {
                RetroFutureCore.LOGGER.warn("Could not copy the world generator {} to plan 1.14 structures; "
                        + "villages and the like in this world stay 1.12.2's.", live.getClass().getName(), e);
            }
        } else {
            RetroFutureCore.LOGGER.info("World generator {} is not the overworld generator, so 1.14 structures "
                    + "cannot be planned in it. Villages and the like there stay 1.12.2's.", live == null ? "none" : live.getClass().getName());
        }

        if (copy == null) {
            UNSUPPORTED.put(world, Boolean.TRUE);
            return null;
        }
        sampler = new TerrainHeights(copy, null);
        SAMPLERS.put(world, sampler);
        return sampler;
    }

    public int height(int x, int z) {
        if (this.external != null) {
            return externalHeight(x, z);
        }
        return column(x, z) & HEIGHT_MASK;
    }

    private final Map<Long, Integer> floors = new HashMap<Long, Integer>();

    public boolean isWater(int x, int z) {
        if (this.external != null) {
            return this.external.wet(x, z);
        }
        return (column(x, z) & WET) != 0;
    }

    public int floor(int x, int z) {
        if (this.external != null) {
            long key = ((long) x << 32) ^ (z & 0xFFFFFFFFL);
            Integer known = this.floors.get(key);
            if (known == null) {
                known = this.external.floor(x, z);
                this.floors.put(key, known);
            }
            return known;
        }
        return (column(x, z) >> FLOOR_SHIFT) & HEIGHT_MASK;
    }

    static int pack(int height, int floor, boolean wet) {
        return height | (wet ? WET : 0) | floor << FLOOR_SHIFT;
    }

    static int packColumn(ChunkPrimer primer, int x, int z) {
        int y = 255;
        while (y > 0 && primer.getBlockState(x, y, z).getMaterial() == Material.AIR) {
            y--;
        }
        boolean wet = primer.getBlockState(x, y, z).getMaterial().isLiquid();
        int floor = y;
        while (floor > 0 && (primer.getBlockState(x, floor, z).getMaterial().isLiquid()
                || primer.getBlockState(x, floor, z).getMaterial() == Material.AIR)) {
            floor--;
        }
        return pack(y + 1, floor + 1, wet);
    }

    static final int WET = 1 << 16;
    static final int HEIGHT_MASK = WET - 1;
    static final int FLOOR_SHIFT = 17;

    private int externalHeight(int x, int z) {
        // Their surface scans cost far more than vanilla's, and a layout asks about only a few
        // columns per chunk, so columns are cached one at a time rather than a chunk at a time.
        long key = ((long) x << 32) ^ (z & 0xFFFFFFFFL);
        Integer known = this.columns.get(key);
        if (known == null) {
            known = this.external.height(x, z);
            this.columns.put(key, known);
        }
        return known;
    }

    private int column(int x, int z) {
        int chunkX = x >> 4;
        int chunkZ = z >> 4;
        long key = ((long) chunkX << 32) ^ (chunkZ & 0xFFFFFFFFL);
        int[] column = this.heights.get(key);
        if (column == null) {
            column = sample(chunkX, chunkZ);
            this.heights.put(key, column);
        }
        return column[(z & 15) << 4 | (x & 15)];
    }

    private static boolean reshapesTerrain(Class<?> type) {
        boolean makesChunks = false;
        boolean shapesNoise = false;
        for (Class<?> c = type; c != null && c != ChunkGeneratorOverworld.class; c = c.getSuperclass()) {
            for (java.lang.reflect.Method m : c.getDeclaredMethods()) {
                String name = m.getName();
                if (("generateChunk".equals(name) || "func_185932_a".equals(name)) && m.getParameterTypes().length == 2) {
                    makesChunks = true;
                }
                if (("setBlocksInChunk".equals(name) || "func_185976_a".equals(name)) && m.getParameterTypes().length == 3) {
                    shapesNoise = true;
                }
            }
        }
        return makesChunks && !shapesNoise;
    }

    private int[] sample(int chunkX, int chunkZ) {
        ChunkPrimer primer = new ChunkPrimer();
        this.generator.setBlocksInChunk(chunkX, chunkZ, primer);
        int[] out = new int[256];
        for (int x = 0; x < 16; x++) {
            for (int z = 0; z < 16; z++) {
                out[z << 4 | x] = packColumn(primer, x, z);
            }
        }
        return out;
    }
}
