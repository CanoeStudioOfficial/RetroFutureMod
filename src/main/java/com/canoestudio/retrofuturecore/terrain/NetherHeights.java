package com.canoestudio.retrofuturecore.terrain;

import com.canoestudio.retrofuturecore.RetroFutureCore;

import net.minecraft.block.material.Material;
import net.minecraft.block.state.IBlockState;
import net.minecraft.world.World;
import net.minecraft.world.WorldServer;
import net.minecraft.world.chunk.Chunk;
import net.minecraft.world.chunk.ChunkPrimer;
import net.minecraft.world.gen.ChunkGeneratorHell;
import net.minecraft.world.gen.ChunkGeneratorOverworld;
import net.minecraft.world.gen.IChunkGenerator;

import javax.annotation.Nullable;
import java.lang.reflect.Constructor;
import java.util.HashMap;
import java.util.Map;
import java.util.WeakHashMap;

public final class NetherHeights {

    public static final int NONE = -1;
    public static final int UNKNOWN = Integer.MIN_VALUE;

    private static final byte AIR = 0;
    private static final byte LIQUID = 1;
    private static final byte SOLID = 2;
    private static final byte OTHER = 3;

    private static final Map<World, NetherHeights> GENERATED = new WeakHashMap<World, NetherHeights>();
    private static final Map<World, NetherHeights> BASE = new WeakHashMap<World, NetherHeights>();

    private final World world;
    private final boolean base;
    @Nullable
    private final IChunkGenerator copy;
    private final int height;
    private final Map<Long, byte[]> chunks = new HashMap<Long, byte[]>();
    @Nullable
    private TerrainHeights terrain;

    private NetherHeights(World world, boolean base, @Nullable IChunkGenerator copy) {
        this.world = world;
        this.base = base;
        this.copy = copy;
        this.height = world.getHeight();
    }

    @Nullable
    public static synchronized NetherHeights forWorld(World world) {
        return of(world, false);
    }

    @Nullable
    public static synchronized NetherHeights baseForWorld(World world) {
        return of(world, true);
    }

    @Nullable
    private static NetherHeights of(World world, boolean base) {
        if (!(world instanceof WorldServer)) {
            return null;
        }
        Map<World, NetherHeights> known = base ? BASE : GENERATED;
        NetherHeights heights = known.get(world);
        if (heights == null) {
            heights = new NetherHeights(world, base, copy(world));
            known.put(world, heights);
        }
        heights.chunks.clear();
        heights.terrain = world.provider.getDimension() == 0 ? TerrainHeights.forWorld(world) : null;
        return heights;
    }

    @Nullable
    private static IChunkGenerator copy(World world) {
        IChunkGenerator live = ((WorldServer) world).getChunkProvider().chunkGenerator;
        if (live == null) {
            return null;
        }
        try {
            if (live instanceof ChunkGeneratorHell) {
                Constructor<? extends IChunkGenerator> ctor = live.getClass().getConstructor(World.class, boolean.class, long.class);
                return ctor.newInstance(world, false, world.getSeed());
            }
            if (live.getClass() == ChunkGeneratorOverworld.class) {
                return new ChunkGeneratorOverworld(world, world.getSeed(), false, world.getWorldInfo().getGeneratorOptions());
            }
        } catch (Exception e) {
            RetroFutureCore.LOGGER.warn("Could not copy the world generator {} to read terrain columns ahead of generation; "
                    + "columns are read from loaded chunks only.", live.getClass().getName(), e);
            return null;
        }
        RetroFutureCore.LOGGER.debug("World generator {} cannot be copied; terrain columns are read from loaded chunks only.",
                live.getClass().getName());
        return null;
    }

    public boolean predicts() {
        return this.copy != null;
    }

    public boolean known(int x, int z) {
        return column(x >> 4, z >> 4) != null;
    }

    public int floor(int x, int z, int minY, int maxY) {
        byte[] c = column(x >> 4, z >> 4);
        if (c == null) {
            return UNKNOWN;
        }
        int base = index(x, z);
        for (int y = Math.max(1, minY); y <= maxY && y < this.height; y++) {
            if (open(c[base + y]) && c[base + y - 1] == SOLID) {
                return y;
            }
        }
        return NONE;
    }

    @Nullable
    public int[] floors(int x, int z, int minY, int maxY) {
        byte[] c = column(x >> 4, z >> 4);
        if (c == null) {
            return null;
        }
        int base = index(x, z);
        int[] out = new int[16];
        int n = 0;
        for (int y = Math.max(1, minY); y <= maxY && y < this.height; y++) {
            if (open(c[base + y]) && c[base + y - 1] == SOLID) {
                if (n == out.length) {
                    out = java.util.Arrays.copyOf(out, n * 2);
                }
                out[n++] = y;
            }
        }
        return java.util.Arrays.copyOf(out, n);
    }

    public int floor(int x, int z) {
        if (this.terrain != null) {
            return this.terrain.floor(x, z);
        }
        byte[] c = column(x >> 4, z >> 4);
        if (c == null) {
            return UNKNOWN;
        }
        int base = index(x, z);
        for (int y = this.height - 1; y >= 0; y--) {
            if (c[base + y] == SOLID) {
                return y + 1;
            }
        }
        return 0;
    }

    public int height(int x, int z) {
        if (this.terrain != null) {
            return this.terrain.height(x, z);
        }
        byte[] c = column(x >> 4, z >> 4);
        if (c == null) {
            return UNKNOWN;
        }
        int base = index(x, z);
        for (int y = this.height - 1; y >= 0; y--) {
            if (c[base + y] != AIR) {
                return y + 1;
            }
        }
        return 0;
    }

    public boolean isSolid(int x, int y, int z) {
        return kind(x, y, z) == SOLID;
    }

    public boolean isLiquid(int x, int y, int z) {
        return kind(x, y, z) == LIQUID;
    }

    public boolean isAir(int x, int y, int z) {
        return kind(x, y, z) == AIR;
    }

    private byte kind(int x, int y, int z) {
        if (y >= this.height) {
            return AIR;
        }
        if (y < 0) {
            // A world with terrain below 0 (Caves & Cliffs Backport's extended height): columns hold y 0 up only, so
            // what is below is not known. Elsewhere there is nothing there.
            return WorldHeights.minY(this.world) < 0 ? (byte) -1 : AIR;
        }
        byte[] c = column(x >> 4, z >> 4);
        return c == null ? -1 : c[index(x, z) + y];
    }

    private int index(int x, int z) {
        return ((z & 15) << 4 | (x & 15)) * this.height;
    }

    private static boolean open(byte kind) {
        return kind == AIR || kind == OTHER;
    }

    private static byte kindOf(IBlockState state) {
        Material m = state.getMaterial();
        if (m == Material.AIR) {
            return AIR;
        }
        if (m.isLiquid()) {
            return LIQUID;
        }
        return m.blocksMovement() ? SOLID : OTHER;
    }

    @Nullable
    private byte[] column(int chunkX, int chunkZ) {
        long key = ((long) chunkX << 32) ^ (chunkZ & 0xFFFFFFFFL);
        byte[] known = this.chunks.get(key);
        if (known != null) {
            return known;
        }
        byte[] out = null;
        Chunk loaded = this.copy == null ? this.world.getChunkProvider().getLoadedChunk(chunkX, chunkZ) : null;
        if (this.copy != null) {
            out = sample(chunkX, chunkZ);
        } else if (loaded != null) {
            out = new byte[256 * this.height];
            for (int x = 0; x < 16; x++) {
                for (int z = 0; z < 16; z++) {
                    int base = (z << 4 | x) * this.height;
                    for (int y = 0; y < this.height; y++) {
                        out[base + y] = kindOf(loaded.getBlockState(x, y, z));
                    }
                }
            }
        }
        if (out != null) {
            this.chunks.put(key, out);
        }
        return out;
    }

    private byte[] sample(int chunkX, int chunkZ) {
        byte[] out = new byte[256 * this.height];
        if (this.base) {
            ChunkPrimer primer = new ChunkPrimer();
            if (this.copy instanceof ChunkGeneratorHell) {
                ((ChunkGeneratorHell) this.copy).prepareHeights(chunkX, chunkZ, primer);
            } else {
                ((ChunkGeneratorOverworld) this.copy).setBlocksInChunk(chunkX, chunkZ, primer);
            }
            for (int x = 0; x < 16; x++) {
                for (int z = 0; z < 16; z++) {
                    int base = (z << 4 | x) * this.height;
                    for (int y = 0; y < this.height && y < 256; y++) {
                        out[base + y] = kindOf(primer.getBlockState(x, y, z));
                    }
                }
            }
            return out;
        }
        // The copy builds the chunk exactly as the world's generator will (it never touches the world:
        // structures are off and the chunk is never added), and is then dropped.
        Chunk chunk = this.copy.generateChunk(chunkX, chunkZ);
        for (int x = 0; x < 16; x++) {
            for (int z = 0; z < 16; z++) {
                int base = (z << 4 | x) * this.height;
                for (int y = 0; y < this.height; y++) {
                    out[base + y] = kindOf(chunk.getBlockState(x, y, z));
                }
            }
        }
        return out;
    }
}
